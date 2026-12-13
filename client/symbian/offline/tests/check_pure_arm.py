"""Run the complete Qt-free game on the disposable emulator, never the user install."""
import argparse, shutil, subprocess, time
from pathlib import Path

def main():
    p=argparse.ArgumentParser();p.add_argument('--workspace',type=Path,required=True);p.add_argument('--device',choices=['e6','e72'],required=True);p.add_argument('--audit',action='store_true');a=p.parse_args()
    root=a.workspace.resolve();emu=root/'work/eka-debug/emulator';e72=a.device=='e72';drive=emu/('data/drives/rm-632/e' if e72 else 'data/drives/e')
    sdk=root/('sdk112/Symbian/SDKs/Symbian1Qt463' if e72 else 'sdk/Symbian/SDKs/Symbian3Qt474');target='GunnyE72' if e72 else 'GunnyOffline';data='data/'+('GunnyOfflineE72' if e72 else 'GunnyOffline')
    for source,dest in [(sdk/('epoc32/release/armv5/urel/'+target+'.exe'),drive/('sys/bin/'+target+'.exe'))]+[(sdk/('epoc32/data/z/'+part),drive/part) for part in ['resource/apps/'+target+'.rsc','resource/apps/'+target+'.mif','private/10003a3f/import/apps/'+target+'_reg.rsc']]:
        dest.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(source,dest)
    (emu/'eka2l1.log').unlink(missing_ok=True)
    name='pure-'+time.strftime('%Y%m%d-%H%M%S');profile=drive/data/name;profile.mkdir(parents=True)
    command='probe --pak E:/'+data+'/game.pak --profile E:/'+data+'/'+name+' --smoke E:/'+data+'/'+name+'/screens'+(' --audit' if a.audit else '')
    log=(root/('tmp/'+name+'-'+a.device+'.log')).open('w')
    proc=subprocess.Popen([str(emu/'eka2l1_qt.exe'),'--device','RM-632' if e72 else 'RM-609','--run','E:\\sys\\bin\\'+target+'.exe',command],cwd=emu,stdout=log,stderr=subprocess.STDOUT,creationflags=subprocess.CREATE_NO_WINDOW)
    print('ARM smoke evidence:',profile,flush=True)
    try:
        deadline=time.monotonic()+(600 if a.audit else 240)
        while time.monotonic()<deadline:
            result=profile/'smoke.result'
            if result.exists():
                text=result.read_text().strip()
                if text!='PASS' or len(list((profile/'screens').glob('*.png')))!=31:raise RuntimeError('Incomplete smoke '+text)
                shutdown=profile/'shutdown.result'
                if not shutdown.exists():time.sleep(.1);continue
                time.sleep(.5)
                if shutdown.read_text().strip()!='0' or 'Access violation' in (emu/'eka2l1.log').read_text(errors='replace'):raise RuntimeError('Native process did not exit cleanly')
                print('PASS '+a.device+': 31 full game screens, saved profile, battle/cache/pixel checks, clean kernel exit',flush=True);return
            if proc.poll() is not None:break
            if (emu/'eka2l1.log').exists() and 'Access violation' in (emu/'eka2l1.log').read_text(errors='replace'):break
            time.sleep(.2)
        text=(profile/'native.log').read_text(errors='replace') if (profile/'native.log').exists() else '<no native log>'
        raise RuntimeError('ARM smoke failed: '+text[-5000:])
    finally:
        if proc.poll() is None:proc.terminate();proc.wait(timeout=15)
        log.close();shutil.copyfile(emu/'eka2l1.log',root/('tmp/'+name+'-'+a.device+'-eka.log'))

if __name__=='__main__':main()
