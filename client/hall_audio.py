"""Resolve the exact Gunny 065 soundtrack; do not guess from renamed seed MP3s."""
from pathlib import Path
import os
import shutil
import subprocess
import tempfile


def find_065(root, tools, explicit=None):
    return find_track(root, tools, "065", "GUNNY_HALL_AUDIO", explicit)


def find_track(root, tools, number, env, explicit=None):
    explicit = explicit or os.environ.get(env)
    if explicit:
        p = Path(explicit).expanduser()
        if not p.is_file():
            raise ValueError('Missing configured '+number+' soundtrack: '+str(p))
        return p
    for name in (number+'.flv',number+'.mp3'):
        path = root/'assets-audio'/name
        if path.is_file():
            return path
    roots = [root.parent/'Resource', root.parent.parent/'Resource',
             tools.parent/'src', tools.parent/'Resource', tools.parent.parent/'Resource',
             Path('D:/gunny/Resource')]
    seen = set()
    for base in roots:
        if not base.is_dir() or base.resolve() in seen:
            continue
        seen.add(base.resolve())
        found = sorted(p for p in base.rglob('*') if p.is_file() and p.name.lower() in (number+'.flv',number+'.mp3'))
        if len(found) == 1:
            return found[0]
        if len(found) > 1:
            raise ValueError('Multiple '+number+' soundtracks under '+str(base)+'; set '+env+' to the correct file.')
    return None


def mp3_frames_from_flv(data):
    if len(data) < 13 or data[:3] != b'FLV':
        raise ValueError('Invalid FLV header')
    pos = int.from_bytes(data[5:9], 'big') + 4
    chunks = []
    while pos + 11 <= len(data):
        kind = data[pos] & 31
        n = int.from_bytes(data[pos+1:pos+4], 'big')
        end = pos+11+n
        if end+4 > len(data):
            raise ValueError('Truncated FLV tag')
        if kind == 8 and n > 1:
            if data[pos+11] >> 4 not in (2,14):
                return None  # non-MP3 codec, convert with ffmpeg instead
            chunks.append(data[pos+12:end])
        pos = end+4
    return b''.join(chunks) if chunks else None


def mp3_valid(data):
    # ID3 or an MPEG audio frame sync; full decoding is delegated to the handset.
    return len(data)>128 and (data.startswith(b'ID3') or data[0]==255 and data[1]&224==224)


def hall_mp3(source):
    data = source.read_bytes()
    if source.suffix.lower() == '.flv':
        data = mp3_frames_from_flv(data)
    elif source.suffix.lower() != '.mp3':
        data = None
    if data is not None and mp3_valid(data):
        return data
    ffmpeg = shutil.which('ffmpeg')
    if ffmpeg is None:
        raise ValueError('Audio is not MP3; install ffmpeg or place a converted MP3 in client/assets-audio.')
    with tempfile.TemporaryDirectory() as temp:
        output = Path(temp)/'065.mp3'
        subprocess.run([ffmpeg,'-v','error','-y','-i',str(source),'-vn','-ac','1','-ar','22050','-b:a','32k','-codec:a','libmp3lame',str(output)],check=True)
        data = output.read_bytes()
        if not mp3_valid(data):
            raise ValueError('Invalid converted MP3')
        return data
