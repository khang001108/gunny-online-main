"""Disposable E6-host/E72-guest Online match against the unchanged backend.

No live account, database, public server or existing save is accessed.
"""
import argparse,json,os,subprocess,time,shutil
from pathlib import Path

HERE=Path(__file__).resolve().parent
REPO=HERE.parents[2]

def main():
    p=argparse.ArgumentParser();p.add_argument('--workspace',type=Path,required=True);p.add_argument('--arm-device',choices=['e6','e72']);a=p.parse_args();root=a.workspace.resolve()
    work=root/'work'/('online-check-'+time.strftime('%Y%m%d-%H%M%S'));work.mkdir(parents=True);classes=work/'classes';classes.mkdir()
    sources=list((REPO/'backend/src').glob('*.java'))+[HERE/'tests/NativeServerFixture.java']
    args=work/'javac.args';args.write_text('\n'.join('"'+x.as_posix()+'"' for x in sources))
    subprocess.run(['javac','--release','17','-encoding','UTF-8','-d',str(classes),'@'+str(args)],check=True)
    env=os.environ.copy();qt=root/'sdk/Desktop/Qt/4.8.1/mingw';env.update(QT_PLUGIN_PATH=str(qt/'plugins'),TEMP=str(root/'tmp'),TMP=str(root/'tmp'))
    env['PATH']=str(qt/'bin')+os.pathsep+str(root/'sdk/mingw/bin')+os.pathsep+env['PATH']
    serverlog=(work/'server.log').open('w');clients=[]
    server=subprocess.Popen(['java','-cp',str(classes),'NativeServerFixture',str(work),str(REPO/'backend/assets')],stdout=serverlog,stderr=subprocess.STDOUT,env=env)
    try:
        until=time.monotonic()+60
        while not (work/'port.txt').exists():
            if server.poll() is not None or time.monotonic()>until:raise RuntimeError('Local fixture did not start')
            time.sleep(.05)
        endpoint='socket://127.0.0.1:'+(work/'port.txt').read_text()
        for device,role,binary in [('offline','host','GunnyOffline.exe'),('offline-e72','guest','GunnyE72.exe')]:
            folder=root/'work'/device;log=(work/(role+'.log')).open('w')
            arm=a.arm_device==('e72' if device=='offline-e72' else 'e6');result=None
            if arm:
                e72=a.arm_device=='e72';emulator=root/'work/eka-debug/emulator';drive=emulator/('data/drives/rm-632/e' if e72 else 'data/drives/e')
                sdk=root/('sdk112/Symbian/SDKs/Symbian1Qt463' if e72 else 'sdk/Symbian/SDKs/Symbian3Qt474')
                shutil.copyfile(sdk/('epoc32/release/armv5/urel/'+binary),drive/('sys/bin/'+binary))
                data='GunnyOfflineE72' if e72 else 'GunnyOffline';profile='data/'+data+'/'+work.name+'-'+role
                result=drive/profile/'online-check.result';result.parent.mkdir(parents=True,exist_ok=True);result.unlink(missing_ok=True)
                command='probe --pak E:/data/'+data+'/game.pak --profile E:/'+profile+' --online-check '+endpoint+' --check-role '+role
                proc=subprocess.Popen([str(emulator/'eka2l1_qt.exe'),'--device','RM-632' if e72 else 'RM-609','--run','E:\\sys\\bin\\'+binary,command],cwd=emulator,stdout=log,stderr=subprocess.STDOUT,env=env,creationflags=subprocess.CREATE_NO_WINDOW)
            else:
                proc=subprocess.Popen([str(folder/binary),'--pak',str(folder/'game.pak'),'--profile',str(work/(role+'-profile')),'--online-check',endpoint,'--check-role',role,'--test-seconds','110'],stdout=log,stderr=subprocess.STDOUT,env=env)
            clients.append((proc,log,role,result))
        for proc,log,role,result in clients:
            if result is not None:
                deadline=time.monotonic()+125
                while not result.exists() and proc.poll() is None and time.monotonic()<deadline:time.sleep(.2)
                if not result.exists() or result.read_text().strip()!='PASS':raise RuntimeError('ARM native Online failed: '+role+'; '+str(result))
                print('PASS: ARM '+a.arm_device+' Online result:',result,flush=True);continue
            code=proc.wait(timeout=125);log.flush();text=(work/(role+'.log')).read_text(errors='replace')
            if code or 'NATIVE_ONLINE_FAILURE' in text or 'NATIVE_ONLINE_PASS '+role+' offline profile preserved' not in text:raise RuntimeError('Native Online check failed: '+role)
        # The disposable fixture updates this file every 200 ms. Read can
        # overlap truncate/write; retry rather than report a game failure.
        deadline=time.monotonic()+3;status={}
        while time.monotonic()<deadline:
            try:status=json.loads((work/'status.json').read_text())
            except (OSError,ValueError):time.sleep(.02);continue
            if status.get('shotSeen'):break
            time.sleep(.02)
        if not status.get('shotSeen'):raise RuntimeError('Backend did not confirm a shot')
        print('PASS: E6/E72 login, room, ready, match, authoritative shot, leave, logout; Offline profiles preserved.')
        print('Evidence:',work)
    finally:
        for proc,log,_,result in clients:
            if proc.poll() is None:proc.terminate();proc.wait(timeout=10)
            log.close()
            if result is not None:shutil.copyfile(root/'work/eka-debug/emulator/eka2l1.log',work/'arm-eka.log')
        (work/'stop').write_text('stop')
        try:server.wait(timeout=5)
        except subprocess.TimeoutExpired:server.terminate();server.wait(timeout=5)
        serverlog.close()

if __name__=='__main__':main()
