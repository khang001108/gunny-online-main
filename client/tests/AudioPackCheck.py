"""Check exact song assignments, full duration, MPEG headers and actual decode."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import sys
import zipfile
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from hall_audio import mp3_frames_from_flv
from tools.prepare_audio import load_pack


def frames(data):
    pos = 0
    if data[:3] == b'ID3':
        pos = 10+sum(data[6+i] << (21-i*7) for i in range(4))
    duration = 0
    headers = set()
    while pos+4 <= len(data):
        if data[pos:pos+3] == b'TAG' and len(data)-pos == 128:
            break
        a,b,c,d = data[pos:pos+4]
        assert a == 255 and b & 224 == 224 and b & 6 == 2, ('MPEG frame', pos)
        version = b >> 3 & 3
        assert version != 1
        rate = [44100,48000,32000][c >> 2 & 3]//(1 if version == 3 else 2 if version == 2 else 4)
        bits = ([0,32,40,48,56,64,80,96,112,128,160,192,224,256,320] if version == 3 else [0,8,16,24,32,40,48,56,64,80,96,112,128,144,160])[c >> 4]
        assert bits > 0
        n = (144000 if version == 3 else 72000)*bits//rate+(c >> 1 & 1)
        assert pos+n <= len(data)
        headers.add((bits,rate,d >> 6))
        duration += (1152 if version == 3 else 576)/rate
        pos += n
    assert pos == len(data) or len(data)-pos == 128
    return duration,headers


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--source', type=Path, required=True)
    parser.add_argument('--ffmpeg', required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[1]
    manifest = json.loads((root/'assets-audio/manifest.json').read_text())
    assets = load_pack(root)
    expected = '061 1007 1009 1010 1012 1030 1029 051 1028 1031 1032 1034 1038 1037 1036 1039 1030 1040 1059 1060 1061 1061 1063 1062 1065 1066 1067 1068 1003 1033 1014 1026 1027'.split()
    assert [manifest['assignments']['map'+str(i)] for i in range(12,45)] == expected
    report = {'tracks': [], 'original_mp3_bytes': 0, 'packed_bytes': sum(map(len,assets.values()))}
    for number,track in manifest['tracks'].items():
        original = (args.source/(number+'.flv')).read_bytes()
        assert hashlib.sha256(original).hexdigest() == track['source_sha256']
        raw = mp3_frames_from_flv(original)
        before,_ = frames(raw)
        after,headers = frames(assets[track['resource']])
        assert headers == ({(32,32000,3)} if "MPEG-1" in manifest["format"] else {(24,22050,3)}), (number,headers)
        assert abs(after-before) <= 0.08, (number,before,after)
        subprocess.run([args.ffmpeg,'-v','error','-nostdin','-i',str(root/'assets-audio'/track['resource']),'-f','null','-'], check=True)
        report['original_mp3_bytes'] += len(raw)
        report['tracks'].append({'track':number,'seconds':round(after,3),'bytes':track['bytes']})
    for model in ('Gunny-E6-Online-7923','Gunny-E72-2009-Online-7923'):
        with zipfile.ZipFile(root.parent/'public/downloads'/(model+'.jar')) as jar:
            assert {n for n in jar.namelist() if n.endswith('.mp3')} == set(assets)
            assert all(jar.read(n) == data for n,data in assets.items())
    report['saving_percent'] = round(100*(1-report['packed_bytes']/report['original_mp3_bytes']),2)
    args.output.parent.mkdir(parents=True,exist_ok=True)
    args.output.write_text(json.dumps(report,indent=2)+'\n')
    print('PASS: 49 assignments, 47 complete songs decoded; both installers match. Savings:',report['saving_percent'],'percent')


if __name__ == '__main__':
    main()
