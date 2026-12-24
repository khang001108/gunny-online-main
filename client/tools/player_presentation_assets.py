"""Retain original Flash UI sounds and burn-eye cells; no installer build."""
import argparse, hashlib, json, struct, subprocess, sys, zlib
from pathlib import Path
from PIL import Image
from swf_bitmap import library, tags

ROOT=Path(__file__).resolve().parents[1]

def prepare(source, ffmpeg):
    retained=ROOT/'source-assets/player-presentation';retained.mkdir(parents=True,exist_ok=True)
    audio=source/'audio.swf';packed=audio.read_bytes()
    data=zlib.decompress(packed[8:]) if packed[:3]==b'CWS' else packed[8:]
    offset=(5+4*(data[0]>>3)+7)//8+4
    sounds={struct.unpack_from('<H',body)[0]:body for kind,body in tags(data[offset:]) if kind==14}
    _, symbols=library(audio);manifest={'audio_source':str(audio),'audio_sha256':hashlib.sha256(packed).hexdigest(),'sounds':[]}
    for number in (3,14,43,47):
        name='Sound%03d'%number;body=sounds[symbols[name]]
        assert body[2]>>4==6, 'Expected the original Nellymoser stream'
        payload=bytes([body[2]])+body[7:]
        tag=bytes([8])+len(payload).to_bytes(3,'big')+bytes(7)+payload
        flv=b'FLV\x01\x04\x00\x00\x00\x09'+bytes(4)+tag+len(tag).to_bytes(4,'big')
        origin=retained/(name+'.flv');origin.write_bytes(flv)
        for codec,extension,options in [('wav','.dat',['-c:a','pcm_u8']),('mp3','-mp.dat',['-c:a','libmp3lame','-b:a','32k'])]:
            output=retained/('ui-sfx-%03d'%number+extension)
            subprocess.run([str(ffmpeg),'-hide_banner','-loglevel','error','-y','-i',str(origin),'-vn','-ar','22050','-ac','1',*options,'-f',codec,str(output)],check=True)
            for scale in (1,2):(ROOT/('assets'+str(scale))/output.name).write_bytes(output.read_bytes())
        manifest['sounds'].append({'symbol':name,'character':symbols[name],'source_bytes':len(body),'sha256':hashlib.sha256(body).hexdigest()})
    # The extracted original MovieClip frames are retained alongside the source
    # audit. They contain the eyes and flying soot together.
    strip=Image.open(retained/'burn-eyes-original.png').convert('RGBA')
    for scale in (1,2):
        eyes=Image.new('RGBA',(32*10*scale,29*scale))
        for frame in range(10):
            cell=strip.crop((frame*63,0,(frame+1)*63,58)).resize((32*scale,29*scale),Image.Resampling.LANCZOS)
            eyes.alpha_composite(cell,(frame*32*scale,0))
        eyes.save(ROOT/('assets'+str(scale))/'player-hit-burn-eyes.png',optimize=True)
    eye_source=source/'ui/vietnam/swf/core.swf'
    manifest['burn_eyes']={'source':str(eye_source),'symbol':'asset.game.bombedAsset1','sprite':239,'source_frames':30,'retained_frames':list(range(1,31,3)),'sha256':hashlib.sha256(eye_source.read_bytes()).hexdigest()}
    manifest['burn']='GameCharacter.as drawBlack: preserve alpha, set RGB to zero; rendered from each equipped avatar during loading.'
    (retained/'manifest.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2),encoding='utf-8')

if __name__=='__main__':
    parser=argparse.ArgumentParser();parser.add_argument('--source',type=Path,required=True);parser.add_argument('--ffmpeg',type=Path,required=True)
    args=parser.parse_args();prepare(args.source,args.ffmpeg)
