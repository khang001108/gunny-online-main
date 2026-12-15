"""Build only Java 640x360 and publish the verified official download."""
import hashlib
import io
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import zipfile

CLIENT = Path(__file__).resolve().parent
STEM = 'Gunny-640x360-Online-7923'
NAMES = (STEM+'.jar', STEM+'.jad', '640x360.zip')


def sha(path):
    h = hashlib.sha256()
    with path.open('rb') as f:
        for block in iter(lambda: f.read(1048576), b''):
            h.update(block)
    return h.hexdigest()


def parse_sums(text):
    out = {}
    for line in text.splitlines():
        if not line.strip():
            continue
        digest, name = line.split(None, 1)
        if not re.fullmatch('[0-9a-fA-F]{64}', digest) or name in out:
            raise ValueError('Invalid checksum line: '+line)
        out[name] = digest.lower()
    return out


def sums_text(sums):
    return ''.join(digest+'  '+name+'\n' for name, digest in sums.items())


def publish(client):
    release = client/'build/releases/640x360'
    dest = client.parent/'public/downloads'
    receipt = json.loads((release/'release-parity.json').read_text(encoding='utf-8'))
    result = receipt.get('640x360-jar', {})
    if not (result.get('sources_match') and result.get('collected_match')):
        raise ValueError('Missing verified 640x360 release receipt')
    hashes = {name: sha(release/name) for name in NAMES}
    checksums = parse_sums((release/'SHA256SUMS.txt').read_text(encoding='ascii'))
    if any(checksums.get(name) != value for name, value in hashes.items()):
        raise ValueError('Release checksum mismatch')
    with zipfile.ZipFile(release/NAMES[0]) as jar:
        if jar.read('screen.dat') != b'\x03':
            raise ValueError('Not Java 640x360')
        sources = {p.name: sha(p) for p in (client/'src').glob('*.java')}
        if json.loads(jar.read('META-INF/gunny-build.json')).get('sources') != sources:
            raise ValueError('JAR does not match current Java source')
        for cls in ('HomeScreen.class', 'Home360Art.class', 'Native360Layout.class'):
            if not jar.read(cls).startswith(b'\xca\xfe\xba\xbe'):
                raise ValueError('Missing or invalid class '+cls)
        if b'L360-V2' in jar.read('Home360Art.class'):
            raise ValueError('Lobby test marker still present; apply production source overlay')
    with zipfile.ZipFile(release/NAMES[2]) as z:
        if z.testzip():
            raise ValueError('Invalid release ZIP CRC')
        embedded = parse_sums(z.read('SHA256SUMS.txt').decode('ascii'))
        for name in NAMES[:2]:
            if hashlib.sha256(z.read(name)).hexdigest() != hashes[name] or embedded.get(name) != hashes[name]:
                raise ValueError('ZIP contains stale '+name)
    # Preserve unrelated profiles, including their existing manifest entries.
    manifest = dest/'SHA256SUMS.txt'
    public_sums = parse_sums(manifest.read_text(encoding='ascii')) if manifest.exists() else {}
    for profile in ('e6.zip','e72.zip'):
        if profile not in public_sums:
            if not zipfile.is_zipfile(dest/profile):
                raise ValueError('Missing checksum and real archive for '+profile)
            public_sums[profile] = sha(dest/profile)
    public_sums['640x360.zip'] = hashes['640x360.zip']
    raw_manifest = dest/'Gunny-7923-SHA256.txt'
    raw_sums = None
    if raw_manifest.exists():
        raw_sums = parse_sums(raw_manifest.read_text(encoding='ascii'))
        raw_sums.update({name: hashes[name] for name in NAMES[:2]})
    # Prepare all files on the destination filesystem before replacing any.
    # Back up originals so an ordinary publish failure can be rolled back.
    with tempfile.TemporaryDirectory(prefix='.gunny360-', dir=str(dest)) as work:
        stage = Path(work)/'new'; backup = Path(work)/'old'
        stage.mkdir(); backup.mkdir()
        for name in NAMES:
            shutil.copyfile(release/name, stage/name)
            if sha(stage/name) != hashes[name]:
                raise ValueError('Publish copy checksum mismatch: '+name)
        (stage/manifest.name).write_text(sums_text(public_sums), encoding='ascii')
        files = list(NAMES)+[manifest.name]
        if raw_sums is not None:
            (stage/raw_manifest.name).write_text(sums_text(raw_sums), encoding='ascii')
            files.append(raw_manifest.name)
        for name in files:
            if (dest/name).exists():
                shutil.copyfile(dest/name, backup/name)
        replaced = []
        try:
            for name in files:
                os.replace(stage/name, dest/name)
                replaced.append(name)
        except OSError:
            for name in reversed(replaced):
                if (backup/name).exists():
                    os.replace(backup/name, dest/name)
                else:
                    (dest/name).unlink(missing_ok=True)
            raise
    print('\n[OK] Official Java 640x360 output: '+str(dest/'640x360.zip'))
    print('JAR: '+str(dest/NAMES[0]))
    print('No SISX or emulator test release was generated.')


def main(argv):
    subprocess.run([sys.executable, str(CLIENT/'build_all.py'), *argv,
                    '--device', '640x360', '--target', 'jar'], cwd=CLIENT.parent, check=True)
    if '--check' not in argv and not any(a in ('--help','-h') for a in argv):
        publish(CLIENT)


if __name__ == '__main__':
    try:
        main(sys.argv[1:])
    except (OSError, ValueError, KeyError, zipfile.BadZipFile, subprocess.CalledProcessError) as error:
        raise SystemExit('[ERROR] '+str(error))
