"""Package the Asha302 Lite profile from the freshly rebuilt E72 installer."""
from pathlib import Path
import re
import zipfile
import os
import hashlib


def manifest_attributes(data):
    lines = []
    for line in data.decode('utf-8').splitlines():
        if not line:
            continue
        if line.startswith(' '):
            if not lines:
                raise ValueError('Invalid manifest continuation')
            lines[-1] += line[1:]
        else:
            lines.append(line)
    attrs = dict(line.split(': ', 1) for line in lines)
    if len(attrs) != len(lines):
        raise ValueError('Duplicate manifest attribute')
    return attrs


def asha_manifest(data):
    attrs = manifest_attributes(data)
    attrs['MIDlet-Name'] = 'Gunny Java Asha302 Lite'
    attrs['MIDlet-1'] = 'Gunny Java Asha302 Lite,' + attrs['MIDlet-1'].split(',', 1)[1]
    attrs['Gunny-Device-Profile'] = 'asha302'
    physical = []
    for k, v in attrs.items():
        line = (k + ': ' + v).encode('utf-8')
        physical.append(line[:70])
        rest = line[70:]
        while rest:
            physical.append(b' ' + rest[:69])
            rest = rest[69:]
    return b'\r\n'.join(physical) + b'\r\n\r\n'


def omitted(name):
    # Original map artwork is losslessly split into 10 strips per map in Asha only.
    return name.startswith(('wingv4-', 'wing796-show-')) or bool(re.fullmatch(r'land(?:[0-9]|1[01])\.png',name))


def build_asha(downloads, version):
    downloads = Path(downloads)
    suffix = version.replace('.', '')
    seed = downloads / ('Gunny-E72-2009-Online-' + suffix + '.jar')
    stem = 'Gunny-Asha302-Lite-Online-' + suffix
    jar, jad = downloads/(stem+'.jar'), downloads/(stem+'.jad')
    temp, temp_jad = downloads/(stem+'.jar.tmp'), downloads/(stem+'.jad.tmp')
    hashes = downloads/(stem+'-SHA256.txt')
    hashes.unlink(missing_ok=True)
    art_dir = Path(__file__).resolve().parent / 'assets-asha'
    static = {p.name:p.read_bytes() for p in art_dir.iterdir() if p.is_file() and p.suffix in ('.png','.dat')}
    required = {f'asha-wing-{w}-{l}.png' for w in range(6) for l in range(2)} | {f'weapon-combat-{w}.dat' for w in (0,1,2,3,4,5,7,8,9)} | {f'asha-land{m}-{i}.png' for m in range(12) for i in range(10)} | {f'{kind}{w}.png' for w in (0,1,2,3,4,5,7,8,9) for kind in ('bullet','trail','impact','back')} | {'hero0.png','hero1.png','hud-pow-aura.png','flight-projectile.png'}
    if not required <= static.keys():
        raise ValueError('Missing Asha static artwork: '+str(required-static.keys()))
    try:
        with zipfile.ZipFile(seed) as source, zipfile.ZipFile(temp, 'w', zipfile.ZIP_DEFLATED, allowZip64=False, compresslevel=6) as out:
            if source.read('screen.dat') != b'\x01':
                raise ValueError('Asha requires E72 native 320x240 assets')
            manifest = asha_manifest(source.read('META-INF/MANIFEST.MF'))
            for entry in source.infolist():
                name = entry.filename
                if omitted(name):
                    continue
                data = manifest if name == 'META-INF/MANIFEST.MF' else static.get(name, source.read(name))
                info = zipfile.ZipInfo(name, (2000,1,1,0,0,0))
                info.create_system = 0
                info.external_attr = 0x20
                # Standard DEFLATE rather than stored images; no ZIP64 or extra fields.
                info.compress_type = zipfile.ZIP_DEFLATED
                out.writestr(info, data)
            for name in sorted(static.keys()-set(source.namelist())):
                out.writestr(name, static[name])
        with zipfile.ZipFile(temp) as check, zipfile.ZipFile(seed) as source:
            if check.testzip() is not None:
                raise ValueError('Asha CRC validation failed')
            expected = {n for n in source.namelist() if not omitted(n)} | set(static)
            if set(check.namelist()) != expected or len(check.namelist()) != len(expected):
                raise ValueError('Asha archive resource mismatch')
            for name in expected - {'META-INF/MANIFEST.MF'}:
                if check.read(name) != (static[name] if name in static else source.read(name)):
                    raise ValueError('Asha asset mismatch: '+name)
            attrs = manifest_attributes(check.read('META-INF/MANIFEST.MF'))
            if attrs.get('MIDlet-Version') != version or attrs.get('Gunny-Device-Profile') != 'asha302':
                raise ValueError('Wrong Asha profile')
            for n in ('GunnyMIDlet.class', 'GameRelease.class', 'PhoneCanvas.class', 'screen.dat'):
                if n not in expected:
                    raise ValueError('Missing Asha runtime file: '+n)
        # JAD is rebuilt from the actual manifest; do not inherit stale E72 metadata.
        attrs['MIDlet-Jar-URL'] = jar.name
        attrs['MIDlet-Jar-Size'] = str(temp.stat().st_size)
        attrs.pop('Manifest-Version',None)
        temp_jad.write_bytes(('\r\n'.join(k+': '+v for k,v in attrs.items())+'\r\n').encode('utf-8'))
        os.replace(temp,jar)
        os.replace(temp_jad,jad)
        hashes.write_bytes(''.join(hashlib.sha256(p.read_bytes()).hexdigest()+'  '+p.name+'\n' for p in (jar,jad)).encode('ascii'))
        print('Asha302 Lite: '+jar.name+' ('+str(jar.stat().st_size)+' bytes)')
        print('Asha302 Lite JAD: '+jad.name+'; 20 FPS target, original static wing/NPC/weapon art.')
    finally:
        temp.unlink(missing_ok=True)
        temp_jad.unlink(missing_ok=True)
    return jar,jad
