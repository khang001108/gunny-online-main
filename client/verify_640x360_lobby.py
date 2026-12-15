"""Verify the isolated 360 JAR and copy it under a unique emulator test name."""
from pathlib import Path
import hashlib
import json
import shutil
import sys
import zipfile

CLIENT = Path(__file__).resolve().parent
STEM = 'Gunny-640x360-Online-7923'
TAG = b'L360-V2'

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

def verified_test_jar(client):
    client = Path(client)
    release = client / 'build/releases/640x360'
    jar = release / (STEM + '.jar')
    digest = sha(jar)
    sums = {name: value for value, name in (line.split() for line in (release/'SHA256SUMS.txt').read_text(encoding='ascii').splitlines())}
    if sums.get(jar.name) != digest:
        raise ValueError('Release SHA256 mismatch: '+str(jar))
    with zipfile.ZipFile(jar) as z:
        if z.read('screen.dat') != b'\x03':
            raise ValueError('Not a 640x360 Java profile (screen.dat must be 03)')
        receipt = json.loads(z.read('META-INF/gunny-build.json'))
        sources = {p.name: sha(p) for p in (client/'src').glob('*.java')}
        if receipt.get('sources') != sources:
            raise ValueError('JAR does not match current Java sources; rebuild')
        for name in ('Home360Art','HomeScreen','Native360Layout'):
            if name+'.java' not in sources or not z.read(name+'.class').startswith(b'\xca\xfe\xba\xbe'):
                raise ValueError('Missing source/class: '+name)
        if TAG not in z.read('Home360Art.class') or b'drawBuildTag' not in z.read('HomeScreen.class'):
            raise ValueError('Lobby V2 fix not present in compiled classes')
    output = client/'build/test-640x360'
    output.mkdir(parents=True, exist_ok=True)
    target = output/('Gunny-640x360-Lobby-V2-'+digest[:12]+'.jar')
    temp = target.with_suffix('.jar.tmp')
    shutil.copyfile(jar,temp)
    if sha(temp) != digest:
        temp.unlink(missing_ok=True)
        raise ValueError('Test copy checksum mismatch')
    temp.replace(target)
    return target

if __name__ == '__main__':
    try:
        target = verified_test_jar(CLIENT)
        print('\n[OK] Profile 03, source hashes and lobby V2 classes verified.')
        print('CLOSE KEmulator completely, then open THIS JAR:')
        print(target)
        print('Expected visible label at top of lobby: L360-V2')
    except (OSError, ValueError, KeyError, zipfile.BadZipFile) as error:
        print('[ERROR] '+str(error), file=sys.stderr)
        sys.exit(1)
