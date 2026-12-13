"""Temporarily hide Qt ARM DLLs in the disposable test clone, with guaranteed restore."""
import argparse, shutil, subprocess, sys, time
from pathlib import Path

def main():
    p=argparse.ArgumentParser();p.add_argument('--workspace',type=Path,required=True);p.add_argument('--device',choices=['e6','e72'],required=True);a=p.parse_args()
    root=a.workspace.resolve();clone=root/'work/eka-debug/emulator';drives=clone/('data/drives/rm-632' if a.device=='e72' else 'data/drives');hidden=root/'work'/('hidden-qt-'+a.device+'-'+time.strftime('%Y%m%d-%H%M%S'));moved=[]
    try:
        for drive in ('c','e'):
            folder=drives/drive/'sys/bin'
            for source in folder.glob('*.dll'):
                name=source.name.lower()
                if not (name.startswith(('qtcore','qtgui','qtnetwork','qtopengl','qts60','phonon'))):continue
                if not source.resolve().is_relative_to(clone.resolve()):raise ValueError('Outside disposable clone')
                dest=hidden/drive/source.name;dest.parent.mkdir(parents=True,exist_ok=True);shutil.move(source,dest);moved.append((source,dest))
        print('Temporarily hidden original Qt DLLs:',len(moved),flush=True)
        subprocess.run([sys.executable,str(Path(__file__).with_name('check_pure_arm.py')),'--workspace',str(root),'--device',a.device],check=True)
        text=(clone/'eka2l1.log').read_text(errors='replace').lower()
        if any('loaded library: '+name in text for name in ('qtcore','qtgui','qtnetwork','qtopengl','qts60','phonon')):raise ValueError('Unexpected Qt ARM module loaded')
        print('PASS: complete game ran without loading Qt ARM modules',flush=True)
    finally:
        for source,dest in reversed(moved):shutil.move(dest,source)
        print('Restored original emulator runtime files:',len(moved),flush=True)

if __name__=='__main__':main()
