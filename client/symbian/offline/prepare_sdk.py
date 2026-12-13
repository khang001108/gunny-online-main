"""Restore the pinned Qt SDK locally by extracting data, without running its installer."""
import argparse
import hashlib
import json
from pathlib import Path, PurePosixPath
import shutil
import subprocess
import urllib.request

HERE = Path(__file__).resolve().parent


def digest(path):
    value = hashlib.sha256()
    with path.open('rb') as stream:
        for block in iter(lambda: stream.read(4194304), b''):
            value.update(block)
    return value.hexdigest()


def download(url, target, size):
    if target.is_file() and target.stat().st_size == size:
        return
    temporary = target.with_suffix(target.suffix + '.part')
    offset = temporary.stat().st_size if temporary.exists() else 0
    if offset > size:
        raise ValueError('Oversized partial download: ' + str(temporary))
    request = urllib.request.Request(url, headers={'Range': 'bytes=' + str(offset) + '-'})
    print('Downloading SDK: ' + target.name + ' (resuming at ' + str(offset) + ')', flush=True)
    with urllib.request.urlopen(request, timeout=60) as response:
        if offset and response.status != 206:
            raise ValueError('Server does not support resuming; retain/remove the partial download manually: ' + str(temporary))
        with temporary.open('ab' if offset else 'wb') as out:
            shutil.copyfileobj(response, out, 1048576)
    if temporary.stat().st_size != size:
        raise ValueError('Incomplete SDK download; rerun to resume: ' + str(temporary))
    temporary.replace(target)


def extract(tool, archive, destination):
    # Validate paths before using the original archive; never execute scripts in it.
    listing = subprocess.check_output([str(tool), 'l', '-slt', str(archive)], text=True)
    for line in listing.splitlines():
        if not line.startswith('Path = '):
            continue
        name = line[7:].replace('\\', '/')
        if name == archive.as_posix():
            continue
        path = PurePosixPath(name)
        if path.is_absolute() or '..' in path.parts or ':' in name:
            raise ValueError('Unsafe SDK archive path: ' + name)
    destination.mkdir(parents=True, exist_ok=True)
    subprocess.run([str(tool), 'x', str(archive), '-o' + str(destination), '-y', '-bsp0', '-bso0'], check=True)


def prepare(workspace, archives=None, sevenzip=None):
    root = workspace.resolve()
    sdk = root / 'sdk/Symbian/SDKs/Symbian3Qt474'
    if all((root / name).is_file() for name in (
        'sdk/Symbian/SDKs/Symbian3Qt474/bin/qmake.exe', 'sdk/Symbian/tools/sbs/bin/sbs.bat',
        'sdk/mingw/bin/mingw32-make.exe', 'sdk/Desktop/Qt/4.8.1/mingw/bin/qmake.exe')):
        print('Existing Qt SDK retained: ' + str(root / 'sdk'), flush=True)
        return sdk
    tool = sevenzip or next((x for x in (root / 'tools/7zip/x64/7za.exe', Path('C:/Program Files/7-Zip/7z.exe')) if x.is_file()), None)
    if not tool:
        executable = shutil.which('7z') or shutil.which('7za')
        tool = Path(executable) if executable else None
    if not tool or not tool.is_file():
        raise SystemExit('7-Zip is required to extract the SDK; install it or pass --sevenzip <7z.exe>.')
    # E72's original SDK restoration also uses this stable workspace-local path.
    localtool = root / 'tools/7zip/x64/7za.exe'
    if tool.resolve() != localtool.resolve():
        localtool.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(tool, localtool)
        companion = tool.with_name('7z.dll')
        if companion.is_file():
            shutil.copy2(companion, localtool.with_name('7z.dll'))
    tool = localtool
    downloads = root / 'downloads'
    downloads.mkdir(parents=True, exist_ok=True)
    source = (archives or downloads).resolve()
    lock = json.loads((HERE / 'sdk.lock.json').read_text())
    parts = []
    for name, info in lock['parts'].items():
        path = source / name
        if archives is None:
            download(lock['url'] + name, path, info['bytes'])
        if not path.is_file() or path.stat().st_size != info['bytes'] or digest(path) != info['sha256']:
            raise ValueError('SDK checksum mismatch or missing archive: ' + str(path))
        parts.append(path)
    lengths = [p.stat().st_size for p in parts]

    def read_range(offset, size, out):
        for path, length in zip(parts, lengths):
            if offset >= length:
                offset -= length
                continue
            count = min(size, length - offset)
            with path.open('rb') as stream:
                stream.seek(offset)
                remaining = count
                while remaining:
                    data = stream.read(min(remaining, 1048576))
                    if not data:
                        raise ValueError('Truncated SDK archive')
                    out.write(data)
                    remaining -= len(data)
            size -= count
            offset = 0
            if not size:
                return
        raise ValueError('SDK archive range overflow')

    for component in lock['components']:
        for entry in component['archives']:
            filename = entry['name']
            if Path(filename).name != filename:
                raise ValueError('Unsafe component name')
            archive = downloads / 'packages' / component['name'] / filename
            archive.parent.mkdir(parents=True, exist_ok=True)
            # Always restore from the verified archive, never trust a stale cached component.
            with archive.open('wb') as out:
                read_range(entry['offset'], entry['length'], out)
            print('Extracting ' + filename, flush=True)
            extract(tool, archive, root / 'sdk')
    for name in lock['nested']:
        extract(tool, root / 'sdk/Symbian/cache' / name, sdk)
    for template, target in [('TEMPLATE.qmake.cache', '.qmake.cache'), ('bin/TEMPLATE.qt.conf', 'bin/qt.conf'),
                             ('mkspecs/default/TEMPLATE.qmake.conf', 'mkspecs/default/qmake.conf')]:
        content = (sdk / template).read_text().replace('$(EPOCROOT)', sdk.as_posix() + '/')
        (sdk / target).write_text(content)
    desktop = root / 'sdk/Desktop/Qt/4.8.1/mingw'
    (desktop / 'bin/qt.conf').write_text('[Paths]\nPrefix=..\n')
    (root / 'sdk/gunny-sdk-source.json').write_text(json.dumps(lock, indent=2))
    print('Qt SDK ready: ' + str(sdk), flush=True)
    return sdk


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--workspace', type=Path, required=True)
    parser.add_argument('--archives', type=Path, help='Use already downloaded, checksum-verified ZIP parts instead of network')
    parser.add_argument('--sevenzip', type=Path)
    args = parser.parse_args()
    prepare(args.workspace, args.archives, args.sevenzip)
