"""Reproduce the PC settings slider skins from setting.swf, with provenance."""
import argparse,hashlib,json,sys
from pathlib import Path
from PIL import Image
from swf_bitmap import library,bitmap
ROOT=Path(__file__).resolve().parents[1]

def main():
    p=argparse.ArgumentParser();p.add_argument('--source',type=Path);p.add_argument('--core',type=Path);a=p.parse_args()
    folder=ROOT/'source-assets/settings-pc';originals=folder/'originals';originals.mkdir(parents=True,exist_ok=True)
    specs=[('rail','sliderBg',(164,22)),('fill','progressBarAsset',(124,12)),('empty','grayBarAsset',(124,12)),('thumb','warhead',(22,14)),('section','title',(164,13)),('paper','bg',(164,174))]
    if a.source:
        defs,symbols=library(a.source);entries=[]
        for name,symbol,size in specs:
            im=bitmap(defs[symbols['asset.setting.'+symbol]]);path=originals/(name+'.png');im.save(path)
            entries.append({'name':name,'symbol':'asset.setting.'+symbol,'size':size,'sha256':hashlib.sha256(path.read_bytes()).hexdigest()})
        core=a.core or a.source.with_name('core.swf');coredefs,coresymbols=library(core)
        for name,symbol,size in [('check-on','core.selectedCheckBtn',(17,17)),('check-off','core.checkBtn',(14,14))]:
            path=originals/(name+'.png');bitmap(coredefs[coresymbols[symbol]]).save(path)
            entries.append({'name':name,'symbol':symbol,'size':size,'sha256':hashlib.sha256(path.read_bytes()).hexdigest()})
        (folder/'manifest.json').write_text(json.dumps({'source':'Gunny PC setting.swf','source_sha256':hashlib.sha256(a.source.read_bytes()).hexdigest(),'core_source_sha256':hashlib.sha256(core.read_bytes()).hexdigest(),'assets':entries},indent=2),encoding='utf-8')
    m=json.loads((folder/'manifest.json').read_text())
    for e in m['assets']:
        path=originals/(e['name']+'.png')
        if hashlib.sha256(path.read_bytes()).hexdigest()!=e['sha256']:raise ValueError('Settings source bitmap changed')
        for s in (1,2):
            im=Image.open(path).convert('RGBA').resize(tuple(v*s for v in e['size']),Image.Resampling.LANCZOS)
            im.save(ROOT/('assets'+str(s))/('settingspc-'+e['name']+'.png'))

if __name__=='__main__':main()
