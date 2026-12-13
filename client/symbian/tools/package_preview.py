"""Package the local native physics lab; never replace a Java release."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import zipfile
import shutil

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--workspace',type=Path,required=True)
    parser.add_argument('--openssl',type=Path)
    args=parser.parse_args();root=args.workspace.resolve()
    tools=root/'sdk/Symbian/SDKs/Symbian3Qt474/epoc32/tools'
    unsigned=root/'work/symbian/GunnyE6Native_unsigned.sis'
    if not unsigned.is_file():raise SystemExit('Build the Symbian preview first.')
    keys=root/'keys';keys.mkdir(exist_ok=True)
    key=keys/'native-preview.key';cert=keys/'native-preview.cer'
    if key.is_file() and key.stat().st_size==0 and not cert.exists():key.unlink()
    if not cert.exists():
        # The SDK's 2007 makekeys uses a Windows key container. Generate a local
        # PEM/DER pair instead, so no key-container files are created outside D:.
        candidates=[args.openssl,Path(shutil.which('openssl') or ''),Path('C:/Program Files/Git/usr/bin/openssl.exe')]
        openssl=next((p for p in candidates if p and p.is_file()),None)
        if not openssl:raise SystemExit('Use --openssl <openssl.exe> to create the local test certificate.')
        config=keys/'preview.cnf'
        config.write_text('[req]\ndistinguished_name=dn\nprompt=no\n[dn]\nCN=Gunny Native Preview\nOU=Local Testing\n[extensions]\nbasicConstraints=critical,CA:FALSE\nkeyUsage=digitalSignature\n')
        if not key.exists():subprocess.run([str(openssl),'genrsa','-traditional','-out',str(key),'2048'],check=True)
        subprocess.run([str(openssl),'req','-new','-x509','-sha1','-days','3650','-key',str(key),
                        '-out',str(cert),'-outform','DER','-config',str(config),'-extensions','extensions'],check=True)
    if not key.is_file() or not cert.is_file():raise SystemExit('Preview signing key/certificate pair incomplete.')
    output=root/'output';output.mkdir(exist_ok=True)
    signed=output/'GunnyE6NativePreview.sis'
    subprocess.run([str(tools/'signsis.exe'),'-s',str(unsigned),str(signed),str(cert),str(key)],check=True)
    subprocess.run([str(tools/'signsis.exe'),'-o',str(signed)],check=True)
    instructions='''Gunny E6 Native - PHYSICS LAB ONLY

This is not the full game. No login/bots/damage/items/progression/audio yet.
Character idle poses only; full body/hand/wing animations are still being ported.
Weapon projectile/impact art is from the original E6 resources. Minotaure extra
launch/cutin effects and full trails are not implemented in this lab.

1. Extract the ZIP first.
2. Copy folder GunnyE6Native to E:/data/GunnyE6Native on the E6.
3. Install GunnyE6NativePreview.sis (local self-signed test application).
   Requires Symbian Anna/Belle, native 640x480 and Qt 4.7.4 or newer.
   If the default folder is missing, choose the copied asset folder in the UI.
4. Enter changes lobby -> room art -> physics lab. Esc returns to the lobby.

Controls in the lab:
Up/Down: angle. Left/Right: power. Space/Enter/touch: fire.
W: next weapon. P: normal/POW art. M: map 0/1/40.
G: wind. H: switch shooter. R: reset terrain.
FPS is displayed at the top right. No E6 hardware FPS has been verified yet.
The view uses original pixel dimensions; no display stretching.
The lab has no persistent account/save data and does not modify online state.
'''
    (output/'READ-ME.txt').write_text(instructions,encoding='utf-8')
    manifest=json.loads((root/'work/assets/manifest.json').read_text())
    archive=output/'e6-native-preview.zip'
    with zipfile.ZipFile(archive,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=6) as package:
        package.write(signed,signed.name);package.write(output/'READ-ME.txt','READ-ME.txt')
        for name in sorted(manifest['files']):package.write(root/'work/assets'/name,'GunnyE6Native/'+name)
        package.write(root/'work/assets/manifest.json','GunnyE6Native/manifest.json')
    report={p.name:{'bytes':p.stat().st_size,'sha256':hashlib.sha256(p.read_bytes()).hexdigest()} for p in (signed,archive)}
    (output/'SHA256.json').write_text(json.dumps(report,indent=2)+'\n')
    print('Local signed physics preview: '+str(archive))
    print('Not a full game release; not published on the download site.')

if __name__=='__main__':main()
