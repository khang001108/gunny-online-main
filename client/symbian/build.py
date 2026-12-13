"""Prepare original E6 art; check C++/Java wire parity; build with a real Qt4 SDK.

No Java releases, server files or PAK outputs are replaced by this tool.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import zipfile
import math
from tools.prepare_battle import build_assets
from tools.check_battle import run as check_battle

HERE = Path(__file__).resolve().parent
CLIENT = HERE.parent
ROOT = CLIENT.parent
BUILD = CLIENT / 'build' / 'symbian'
ASSETS = ('lobby780.png', 'lobby780-online.png', 'lobby780-forge.png',
          'roomlist-background.png', 'roomlist-card-free.png',
          'army-small-white.png', 'army-font.dat')


def release():
    source = (CLIENT / 'src' / 'GameRelease.java').read_text(encoding='utf-8-sig')
    version = re.search(r'VERSION\s*=\s*"([\d.]+)"', source).group(1)
    epoch = int(re.search(r'EPOCH\s*=\s*(\d+)', source).group(1))
    wire = int(re.search(r'WIRE_MAGIC\s*=\s*(0x[\da-fA-F]+)', source).group(1), 16)
    legacy = int(re.search(r'LEGACY_MAGIC\s*=\s*(0x[\da-fA-F]+)', source).group(1), 16)
    BUILD.mkdir(parents=True, exist_ok=True)
    (BUILD / 'release.h').write_text(
        '#ifndef GUNNY_NATIVE_RELEASE_H\n#define GUNNY_NATIVE_RELEASE_H\n'
        f'#define GUNNY_VERSION "{version}"\n#define GUNNY_EPOCH {epoch}\n'
        f'#define GUNNY_WIRE_MAGIC 0x{wire:08x}u\n'
        f'#define GUNNY_LEGACY_MAGIC 0x{legacy:08x}u\n#endif\n', encoding='ascii')
    battle=(CLIENT/'src/Battle.java').read_text(encoding='utf-8-sig')
    speeds=re.search(r'PC_SPEED\s*=\s*\{([^}]+)\}',battle).group(1)
    values=[int(v) for v in re.findall(r'\d+',speeds)]
    if len(values)!=101:raise ValueError('Unexpected Java power table')
    sine=[int(math.sin(i*math.pi/180)*1024) for i in range(91)]
    (BUILD/'battle_tables.h').write_text('#ifndef GUNNY_BATTLE_TABLES_H\n#define GUNNY_BATTLE_TABLES_H\n'
        'namespace gunny {\nstatic const int PC_SPEED[]={'+','.join(map(str,values))+'};\n'
        'static const int SIN[]={'+','.join(map(str,sine))+'};\n}\n#endif\n')
    return version


def prepare(seed):
    version = release()
    out = BUILD / 'assets'
    out.mkdir(parents=True, exist_ok=True)
    manifest = {'format': 1, 'profile': 'e6-native-preview', 'width': 640,
                'height': 480, 'version': version, 'files': {}}
    with zipfile.ZipFile(seed) as jar:
        for name in ASSETS:
            data = jar.read(name)
            entry = {'bytes': len(data), 'sha256': hashlib.sha256(data).hexdigest()}
            if name.endswith('.png'):
                if data[:8] != b'\x89PNG\r\n\x1a\n':
                    raise ValueError('Invalid PNG: ' + name)
                entry['width'] = int.from_bytes(data[16:20], 'big')
                entry['height'] = int.from_bytes(data[20:24], 'big')
                if name in ('lobby780.png', 'roomlist-background.png'):
                    if (entry['width'], entry['height']) != (640, 480):
                        raise ValueError('Wrong E6 resolution in seed: ' + name)
            (out / name).write_bytes(data)
            # Re-read output, rather than trusting the bytes held by the writer.
            if hashlib.sha256((out / name).read_bytes()).hexdigest() != entry['sha256']:
                raise ValueError('Asset copy failed: ' + name)
            manifest['files'][name] = entry
        build_assets(jar,out,manifest)
    (out / 'manifest.json').write_text(json.dumps(manifest, indent=2)+'\n', encoding='utf-8')
    print(f'Prepared {len(manifest["files"])} E6 resources: {out}')
    print('Original pixels preserved, including lossless map strips/weapon pages. No PAK dependency.')


def find_msvc():
    locator = Path(os.environ.get('ProgramFiles(x86)', 'C:/Program Files (x86)')) / 'Microsoft Visual Studio/Installer/vswhere.exe'
    if not locator.is_file():
        raise SystemExit('Host checks need Visual Studio C++ Build Tools or --compiler <g++/clang++>.')
    install = subprocess.check_output([str(locator), '-latest', '-products', '*',
                                      '-requires', 'Microsoft.VisualStudio.Component.VC.Tools.x86.x64',
                                      '-property', 'installationPath'], text=True).strip()
    vcvars = Path(install) / 'VC/Auxiliary/Build/vcvars64.bat'
    if not vcvars.is_file():
        raise SystemExit('Visual Studio C++ compiler environment not found.')
    return vcvars


def check(compiler):
    release()
    javac, java = shutil.which('javac'), shutil.which('java')
    if not javac or not java:
        raise SystemExit('Host parity check needs javac and java.')
    subprocess.run([javac, '-encoding', 'UTF-8', '-d', str(BUILD),
                    str(CLIENT/'src/GameRelease.java'), str(HERE/'tests/WireVector.java')], check=True)
    vector = BUILD/'java-wire.bin'
    subprocess.run([java, '-cp', str(BUILD), 'WireVector', str(vector)], check=True)
    executable = BUILD/('core-check.exe' if os.name == 'nt' else 'core-check')
    if compiler:
        # Legacy MinGW's Windows C runtime headers require the GNU C++98
        # dialect to expose swprintf; game code still uses no C++11 features.
        standard = '-std=gnu++98' if os.name == 'nt' else '-std=c++98'
        subprocess.run([compiler, standard, '-Wall', '-Wextra', '-pedantic',
                        '-I'+str(HERE/'core'), '-I'+str(BUILD),
                        str(HERE/'tests/core_check.cpp'), '-o', str(executable)], check=True)
    else:
        vcvars = find_msvc()
        # Fixed local build paths, no user-supplied shell fragments.
        paths = (str(vcvars), str(HERE), str(BUILD))
        if any(any(ch in p for ch in '\r\n%&!^"') for p in paths):
            raise SystemExit('Unsupported shell characters in the build path; use --compiler.')
        script = BUILD/'host-check.cmd'
        script.write_text(
            '@echo off\ncall "'+str(vcvars)+'" >nul\nif errorlevel 1 exit /b %errorlevel%\n'
            'cl /nologo /EHsc /W4 /WX /O2 /I"'+str(HERE/'core')+'" /I"'+str(BUILD)+'" '
            '"'+str(HERE/'tests/core_check.cpp')+'" /Fe:"'+str(executable)+'" '
            '/Fo:"'+str(BUILD/'core-check.obj')+'"\nexit /b %errorlevel%\n', encoding='utf-8')
        subprocess.run(['cmd.exe', '/d', '/c', str(script)], cwd=BUILD, check=True)
    subprocess.run([str(executable), str(vector)], check=True)


def build(qmake, make, platform):
    release()
    if not qmake or not make:
        raise SystemExit('Native build requires --qmake and --make from Qt SDK 1.2.x (Qt 4.7.4). No SIS was generated.')
    qt_version = subprocess.check_output([qmake, '-query', 'QT_VERSION'], text=True).strip()
    if not qt_version.startswith(('4.7.', '4.8.')):
        raise SystemExit('Use Qt 4.7/4.8; Qt 5/6 cannot build this Symbian application.')
    work = BUILD/platform
    work.mkdir(parents=True, exist_ok=True)
    # Qt 4.7's Symbian generator does not reliably support a shadow build whose
    # project is outside its working tree. Stage sources locally, not symlinks.
    for source in [HERE/'GunnyE6.pro'] + list((HERE/'src').glob('*')) + list((HERE/'core').glob('*')):
        if source.is_file():
            target = work/source.relative_to(HERE)
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(source, target)
    command = [qmake, str(work/'GunnyE6.pro'), 'GUNNY_GENERATED_DIR='+BUILD.as_posix()]
    if platform == 'symbian':
        command += ['-spec', 'symbian-sbsv2']
    elif os.name == 'nt':
        command += ['-spec', 'win32-g++']
    subprocess.run(command, cwd=work, check=True)
    subprocess.run([make]+(['release-gcce'] if platform == 'symbian' else []), cwd=work, check=True)
    print('Native compilation complete. SIS signing/installation and E6 hardware measurements remain required.')


def main():
    global BUILD
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--prepare', action='store_true')
    parser.add_argument('--check', action='store_true')
    parser.add_argument('--check-battle', action='store_true')
    parser.add_argument('--build', action='store_true')
    parser.add_argument('--seed', type=Path, default=ROOT/'public/downloads/Gunny-E6-Online-7923.jar')
    parser.add_argument('--compiler', help='Optional host g++/clang++ path')
    parser.add_argument('--qmake')
    parser.add_argument('--make')
    parser.add_argument('--platform', choices=('symbian', 'desktop'), default='symbian')
    parser.add_argument('--work-dir', type=Path, default=BUILD,
                        help='Keep all generated headers, assets and builds in this folder')
    args = parser.parse_args()
    BUILD = args.work_dir.resolve()
    if not (args.prepare or args.check or args.check_battle or args.build):
        parser.error('Choose --prepare, --check, or --build.')
    if args.prepare:
        prepare(args.seed)
    if args.check:
        check(args.compiler)
    if args.check_battle:
        if not args.compiler:parser.error('--check-battle requires --compiler for host g++')
        release();check_battle(CLIENT,HERE,BUILD,args.seed,args.compiler)
    if args.build:
        build(args.qmake, args.make, args.platform)


if __name__ == '__main__':
    main()
