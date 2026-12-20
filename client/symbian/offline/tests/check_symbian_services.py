"""Run Qt-free ARM service probes on the disposable EKA2L1 workspace clone."""
import argparse
from pathlib import Path
import shutil
import socket
import subprocess
import threading
import time


def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('--workspace',type=Path,required=True)
    parser.add_argument('--device',choices=['e6','e72'],required=True)
    args=parser.parse_args();root=args.workspace.resolve();e72=args.device=='e72'
    emulator=root/'work/eka-debug/emulator';drive=emulator/('data/drives/rm-632/e' if e72 else 'data/drives/e')
    sdk=root/('sdk112/Symbian/SDKs/Symbian1Qt463' if e72 else 'sdk/Symbian/SDKs/Symbian3Qt474')
    target=drive/'sys/bin/GunnyPlatformProbe.exe';target.parent.mkdir(parents=True,exist_ok=True)
    shutil.copyfile(sdk/'epoc32/release/armv5/urel/GunnyPlatformProbe.exe',target)
    folder=drive/'data/GunnyPlatformProbe';folder.mkdir(parents=True,exist_ok=True)
    assets=root/('work/offline-e72/assets' if e72 else 'work/offline/assets')
    shutil.copyfile(assets/'music-051.mp3',folder/'music.mp3')
    shutil.copyfile(assets/'sfx-016.dat',folder/'effects.wav')
    report=folder/'report.txt';report.unlink(missing_ok=True)
    stop=threading.Event();errors=[]
    server=socket.socket();server.bind(('127.0.0.1',0));server.listen(1);server.settimeout(.25)
    (folder/'port.txt').write_text(str(server.getsockname()[1]),encoding='ascii')
    def echo():
        try:
            while not stop.is_set():
                try:connection,_=server.accept();break
                except socket.timeout:continue
            else:return
            with connection:
                connection.settimeout(.25)
                while not stop.is_set():
                    try:data=connection.recv(4096)
                    except socket.timeout:continue
                    if not data:return
                    for start in range(0,len(data),17):connection.sendall(data[start:start+17])
        except OSError as failure:
            if not stop.is_set():errors.append(str(failure))
    worker=threading.Thread(target=echo,daemon=True);worker.start()
    process=subprocess.Popen([str(emulator/'eka2l1_qt.exe'),'--device','RM-632' if e72 else 'RM-609','--run','E:\\sys\\bin\\GunnyPlatformProbe.exe','probe'],cwd=emulator,
        creationflags=subprocess.CREATE_NO_WINDOW)
    try:
        until=time.monotonic()+65
        while time.monotonic()<until:
            text=report.read_text(errors='replace') if report.exists() else ''
            if 'PASS ALL NATIVE SERVICES (NO QT)' in text:print(text);return
            if process.poll() is not None:break
            time.sleep(.2)
        raise RuntimeError('ARM native service probe failed or timed out: '+text+'; echo errors: '+repr(errors))
    finally:
        stop.set();server.close();worker.join(timeout=1)
        if process.poll() is None:process.terminate();process.wait(timeout=10)
        shutil.copyfile(emulator/'eka2l1.log',root/('tmp/native-services-'+args.device+'-eka.log'))


if __name__=='__main__':main()
