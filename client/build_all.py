"""Build the Java releases and both native SISX installers from this checkout."""
import argparse
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import sys
import zipfile
from package_downloads import PROFILES

CLIENT = Path(__file__).resolve().parent
REPO = CLIENT.parent
NATIVE = CLIENT / 'symbian/offline'
JAVA_TOOLS = ('ecj.jar', 'proguard.jar', 'cldcapi11.jar', 'midpapi20.jar')


def workspace_default():
    configured = os.environ.get('GUNNY_NATIVE_WORKSPACE')
    if configured:
        return Path(configured)
    existing = Path('D:/gunny/e6-native')
    return existing if existing.is_dir() else CLIENT / 'build/native'


def tools_default():
    if os.environ.get('GUNNY_JAVA_TOOLS'):
        return Path(os.environ['GUNNY_JAVA_TOOLS'])
    for candidate in (CLIENT / 'tools', REPO.parent / 'GunnyNokia/tools', Path('D:/gunny/GunnyNokia/tools')):
        if all((candidate / name).is_file() for name in JAVA_TOOLS):
            return candidate
    return CLIENT / 'tools'


def run(command):
    subprocess.run([str(x) for x in command], cwd=REPO, check=True)


def preflight(args, devices):
    errors = []
    for executable in ('java', 'javac'):
        if not shutil.which(executable):
            errors.append('Install JDK 17+ and add ' + executable + ' to PATH.')
    # Even an all build consumes the canonical ZIPs as its original asset seed.
    for device in ((('640x360',) if args.device == '640x360' else ('e6', 'e72', '640x360')) if args.target != 'sisx' else devices):
        seed = REPO / 'public/downloads' / (device + '.zip')
        if not seed.is_file() or not zipfile.is_zipfile(seed):
            errors.append('Missing original asset ZIP: ' + str(seed) + ' (run git lfs pull after cloning).')
    if args.target != 'sisx':
        for name in JAVA_TOOLS:
            if not (args.tools / name).is_file():
                errors.append('Missing Java tool: ' + str(args.tools / name))
    if args.target != 'jar':
        if os.name != 'nt':
            errors.append('SISX requires Windows and the original Qt/Symbian SDK.')
        if not shutil.which('powershell.exe'):
            errors.append('Windows PowerShell is missing.')
        try:
            from PIL import Image
        except ImportError:
            errors.append('Install native Python dependencies: python -m pip install -r client/symbian/offline/requirements.txt')
        for relative in ('sdk/Symbian/SDKs/Symbian3Qt474/bin/qmake.exe',
                         'sdk/Symbian/tools/sbs/bin/sbs.bat', 'sdk/mingw/bin/mingw32-make.exe',
                         'tools/aot/JCGO-master/jcgo.jar', 'tools/aot/tinygc-master/tinygc.c',
                         'keys/native-preview.key', 'keys/native-preview.cer'):
            if not (args.workspace / relative).is_file():
                errors.append('Missing native prerequisite: ' + str(args.workspace / relative))
        if 'e72' in devices and not (args.workspace / 'sdk112/Symbian/SDKs/Symbian1Qt463/bin/qmake.exe').is_file():
            errors.append('Missing E72 Qt 4.6.3 SDK; prepare the workspace first.')
    if errors:
        raise SystemExit('\n'.join(errors) + '\nSee client/BUILD.md. Use --prepare for the native toolchain setup.')


def collect(args, devices):
    destination = CLIENT / 'build/releases' / ('640x360' if args.device == '640x360' else '')
    destination.mkdir(parents=True, exist_ok=True)
    files = []
    if args.target != 'sisx':
        downloads = CLIENT/'build/640x360-java' if args.device == '640x360' else REPO/'public/downloads'
        profiles = {'640x360':PROFILES['640x360']} if args.device == '640x360' else PROFILES
        files += [downloads / (device + '.zip') for device in profiles]
        files += [downloads / (stem + suffix) for stem in profiles.values() for suffix in ('.jar', '.jad')]
    if args.target != 'jar':
        output = args.workspace / 'output'
        for device in devices:
            names = ('GunnyE6Offline.sisx', 'e6-native-offline.zip') if device == 'e6' else ('GunnyE72.sisx', 'e72-native.zip')
            files += [output / name for name in names]
    hashes = {}
    for source in files:
        target = destination / source.name
        source_hash = digest(source)
        if not (target.is_file() and target.stat().st_size == source.stat().st_size and digest(target) == source_hash):
            temporary = target.with_suffix(target.suffix + '.tmp')
            shutil.copyfile(source, temporary)
            if digest(temporary) != source_hash:
                raise ValueError('Release copy changed during collection: ' + str(source))
            temporary.replace(target)
        hashes[target.name] = source_hash
        # Both N8 output locations must contain the same freshly built release.
        if args.target != 'sisx' and source.name in ('640x360.zip', PROFILES['640x360']+'.jar', PROFILES['640x360']+'.jad'):
            mirror = CLIENT/'build/releases' if args.device=='640x360' else CLIENT/'build/releases/640x360'
            mirror.mkdir(parents=True,exist_ok=True)
            other=mirror/source.name
            if not other.is_file() or digest(other)!=source_hash:
                temporary=other.with_suffix(other.suffix+'.tmp')
                shutil.copyfile(source,temporary)
                if digest(temporary)!=source_hash: raise ValueError('N8 mirror checksum mismatch')
                temporary.replace(other)
            (mirror/'release-parity.json').unlink(missing_ok=True)
            (mirror/'SHA256SUMS.txt').unlink(missing_ok=True)
    # Include previous outputs when building one target separately.
    for target in destination.iterdir():
        if args.device == '640x360':
            continue  # Do not advertise stale SISX outputs in the Java-only receipt.
        if target.suffix in ('.jar', '.jad', '.zip', '.sisx') and target.name not in hashes:
            hashes[target.name] = digest(target)
    (destination / 'SHA256SUMS.txt').write_text(''.join(hashes[name] + '  ' + name + '\n' for name in sorted(hashes)), encoding='ascii')
    print('\nCollected releases: ' + str(destination), flush=True)


def digest(path):
    value = hashlib.sha256()
    with path.open('rb') as stream:
        for block in iter(lambda: stream.read(1048576), b''):
            value.update(block)
    return value.hexdigest()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--target', choices=('all', 'jar', 'sisx'), default='all')
    parser.add_argument('--device', choices=('both', 'e6', 'e72', '640x360'), default='both', help='Native targets; 640x360 selects isolated Java-only release')
    parser.add_argument('--tools', type=Path, default=tools_default())
    parser.add_argument('--workspace', type=Path, default=workspace_default())
    parser.add_argument('--prepare', action='store_true', help='Restore missing native SDK/AOT tools and create a local test certificate')
    parser.add_argument('--check', action='store_true', help='Check prerequisites without building or downloading')
    parser.add_argument('--no-cache', action='store_true', help='Regenerate native assets and AOT code instead of reusing cache')
    parser.add_argument('--verbose', action='store_true', help='Show full native compiler output')
    args = parser.parse_args()
    if args.device == '640x360':
        if args.target == 'sisx':
            parser.error('640x360 currently supports Java JAR only')
        args.target = 'jar'
    args.tools = args.tools.resolve()
    args.workspace = args.workspace.resolve()
    devices = () if args.device == '640x360' else ('e6', 'e72') if args.device == 'both' else (args.device,)
    if args.check and args.prepare:
        parser.error('--check does not download or prepare tools; use it separately from --prepare')
    if args.prepare and args.target != 'jar':
        run([sys.executable, NATIVE / 'prepare_build.py', '--workspace', args.workspace, '--device', args.device])
    preflight(args, devices)
    print('Target: ' + args.target + '; native: ' + (', '.join(devices) if args.target != 'jar' else 'none'), flush=True)
    print('Java tools: ' + str(args.tools) + '\nNative workspace: ' + str(args.workspace), flush=True)
    if args.check:
        print('Prerequisites OK; no files built or downloaded.')
        return
    (CLIENT/'build/releases'/('640x360' if args.device == '640x360' else '')/'release-parity.json').unlink(missing_ok=True)
    if args.target != 'sisx':
        run([sys.executable, CLIENT / 'build.py', '--tools', args.tools] + (['--profile','640x360'] if args.device == '640x360' else []))
    if args.target != 'jar':
        for device in devices:
            run(['powershell.exe', '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', NATIVE / 'Build-Offline.ps1',
                 '-Platform', 'symbian', '-Device', device, '-Workspace', args.workspace, '-Python', sys.executable]
                 + (['-NoCache'] if args.no_cache else []) + (['-VerboseBuild'] if args.verbose else []))
    run([sys.executable, REPO / 'deploy/check_repository.py'])
    collect(args, devices)
    run([sys.executable, CLIENT / 'check_release_parity.py', '--target', args.target,
         '--device', args.device, '--workspace', args.workspace])
    print('BUILD OK: all requested releases match this source tree.', flush=True)


if __name__ == '__main__':
    try:
        main()
    except subprocess.CalledProcessError as error:
        raise SystemExit('BUILD FAILED (exit ' + str(error.returncode) + '). Fix the reported step and rerun; the complete release set has not been verified.')
