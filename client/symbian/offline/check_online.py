"""Disposable E6-host/E72-guest Online match against the unchanged backend.

No live account, database, public server or existing save is accessed.
"""
import argparse,json,os,subprocess,time
from pathlib import Path

HERE=Path(__file__).resolve().parent
REPO=HERE.parents[2]

def main():
    p=argparse.ArgumentParser();p.add_argument('--workspace',type=Path,required=True);a=p.parse_args();root=a.workspace.resolve()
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
            proc=subprocess.Popen([str(folder/binary),'--pak',str(folder/'game.pak'),'--profile',str(work/(role+'-profile')),'--online-check',endpoint,'--check-role',role,'--test-seconds','110'],stdout=log,stderr=subprocess.STDOUT,env=env)
            clients.append((proc,log,role))
        for proc,log,role in clients:
            code=proc.wait(timeout=125);log.flush();text=(work/(role+'.log')).read_text(errors='replace')
            if code or 'NATIVE_ONLINE_FAILURE' in text or 'NATIVE_ONLINE_PASS '+role+' offline profile preserved' not in text:raise RuntimeError('Native Online check failed: '+role)
        status=json.loads((work/'status.json').read_text())
        if not status['shotSeen']:raise RuntimeError('Backend did not confirm a shot')
        print('PASS: E6/E72 login, room, ready, match, authoritative shot, leave, logout; Offline profiles preserved.')
        print('Evidence:',work)
    finally:
        for proc,log,_ in clients:
            if proc.poll() is None:proc.terminate();proc.wait(timeout=10)
            log.close()
        (work/'stop').write_text('stop')
        try:server.wait(timeout=5)
        except subprocess.TimeoutExpired:server.terminate();server.wait(timeout=5)
        serverlog.close()

if __name__=='__main__':main()
