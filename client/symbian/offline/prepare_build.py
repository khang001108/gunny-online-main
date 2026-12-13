"""Prepare native build prerequisites; preserve existing SDKs and signing keys."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess
import sys
from prepare_sdk import prepare

HERE = Path(__file__).resolve().parent


def create_signing_pair(keys):
    key, cert = keys / 'native-preview.key', keys / 'native-preview.cer'
    if key.exists() != cert.exists():
        raise SystemExit('Incomplete signing pair; restore the matching certificate/key. Existing keys are never overwritten.')
    if key.exists():
        return
    git = shutil.which('git')
    gitroot = Path(git).resolve().parents[1] if git else Path('__missing_git__')
    candidates = [os.environ.get('GUNNY_OPENSSL'), shutil.which('openssl'),
                  gitroot / 'usr/bin/openssl.exe', gitroot / 'mingw64/bin/openssl.exe']
    openssl = next((str(x) for x in candidates if x and Path(x).is_file()), None)
    if not openssl:
        raise SystemExit('OpenSSL is required for a new test certificate. Use Git for Windows bundled OpenSSL or set GUNNY_OPENSSL.')
    keytmp, certtmp = keys / 'native-preview.key.tmp', keys / 'native-preview.cer.tmp'
    version = subprocess.check_output([openssl, 'version'], text=True)
    subprocess.run([openssl, 'genrsa'] + (['-traditional'] if version.startswith('OpenSSL 3.') else []) +
                   ['-out', str(keytmp), '2048'], check=True)
    subprocess.run([openssl, 'req', '-new', '-x509', '-sha256', '-days', '3650', '-key', str(keytmp),
                    '-out', str(certtmp), '-subj', '/CN=Gunny Native Preview/OU=Development'], check=True)
    keytmp.replace(key)
    certtmp.replace(cert)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--workspace', type=Path, required=True)
    parser.add_argument('--device', choices=('both', 'e6', 'e72'), default='both')
    parser.add_argument('--archives', type=Path)
    parser.add_argument('--sevenzip', type=Path)
    args = parser.parse_args()
    root = args.workspace.resolve()
    sdk = prepare(root, args.archives, args.sevenzip)
    if not (root / 'tools/aot/JCGO-master/jcgo.jar').is_file() or not (root / 'tools/aot/tinygc-master/tinygc.c').is_file():
        subprocess.run([sys.executable, str(HERE / 'bootstrap_tools.py'), '--workspace', str(root)], check=True)
    if args.device in ('both', 'e72'):
        subprocess.run([sys.executable, str(HERE / 'prepare_e72_sdk.py'), '--workspace', str(root)], check=True)
    keys = root / 'keys'
    keys.mkdir(exist_ok=True)
    key, cert = keys / 'native-preview.key', keys / 'native-preview.cer'
    create_signing_pair(keys)
    if not key.is_file() or not cert.is_file():
        raise SystemExit('Signing pair was not created.')
    print('Native prerequisites ready. Existing local signing keys retained; no keys are copied into the repository.')


if __name__ == '__main__':
    main()
