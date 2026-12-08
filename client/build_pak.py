"""Build a parallel E6/E72 Hybrid / External Indexed Split PAK experiment.

Never writes a normal release installer or edits normal client sources.
Python 3 + Pillow (only for optional pixel-verified PNG optimizers).
"""
from pathlib import Path
import argparse
import collections
from concurrent.futures import ThreadPoolExecutor
import hashlib
import io
import json
import os
import re
import shutil
import struct
import subprocess
import zipfile
import zlib

ROOT = Path(__file__).resolve().parent
MAX_PACK = 3 * 1024 * 1024
TARGET_SHARD = 512 * 1024
EMBEDDED_BUDGET = 4 * 1024 * 1024
PROFILES = {
    'e6': dict(label='E6', scale=2, seed='Gunny-E6-Online-', folder='GunnyE6PAK', embedded=4*1024*1024,
               image_budget=1024*1024, image_slots=96, image_max=192*1024, frame_budget=1024*1024, frame_slots=256, frame_max=96*1024,
               slope_budget=384*1024, slope_slots=48, readers=4, read_buffer=16384),
    'e72': dict(label='E72', scale=1, seed='Gunny-E72-2009-Online-', folder='GunnyE72PAK', embedded=512*1024,
                image_budget=192*1024, image_slots=48, image_max=48*1024, frame_budget=256*1024, frame_slots=128, frame_max=24*1024,
                slope_budget=96*1024, slope_slots=24, readers=2, read_buffer=8192),
}


def locality(name):
    """Place one map / equipment item together, not every background before all terrain."""
    match = re.fullmatch(r'(bg|land|map|collision|hard|spawn)(\d+)\.(png|dat)', name)
    if match:
        return (0, int(match[2]), ('collision', 'hard', 'spawn', 'bg', 'land', 'map').index(match[1]), name)
    match = re.fullmatch(r'(look|stand|cutin|item)(\d)_(\d+)_(\d+)\.png', name)
    if match:
        return (0, int(match[2]), int(match[3]), int(match[4]), ('look', 'stand', 'cutin', 'item').index(match[1]), name)
    return (1, name)


def embed_hot_ui(names, original, budget=EMBEDDED_BUDGET):
    chosen = {n for n in names if n in ('icon.png', 'screen.dat', 'font.dat', 'army-font.dat') or n.startswith('army-')}
    size = sum(original.getinfo(n).file_size for n in chosen)
    prefixes = ('hud', 'popup', 'ui-', 'dialog', 'button', 'prop', 'kit', 'level', 'home', 'quest', 'room', 'shop', 'bag', 'forge', 'base')
    candidates = []
    for n in names:
        if n in chosen or not n.endswith('.png') or original.getinfo(n).file_size > 192 * 1024:
            continue
        rank = next((i for i, p in enumerate(prefixes) if n.startswith(p)), None)
        if rank is not None and group(n) not in ('maps', 'weapons', 'outfits', 'audio'):
            candidates.append((rank, original.getinfo(n).file_size, n))
    for _, length, n in sorted(candidates):
        if size + length <= budget:
            chosen.add(n)
            size += length
    return chosen


def utf(value):
    # Asset names/version are ASCII, identical to DataInputStream.readUTF encoding.
    data = value.encode('ascii')
    if len(data) > 65535:
        raise ValueError('String too long')
    return struct.pack('>H', len(data)) + data


def group(name):
    if name.endswith('.mp3'):
        return 'audio'
    if re.match(r'(?:bg|land|map|collision|hard|spawn)\d+\.', name):
        return 'maps'
    if re.match(r'(?:weapon-|minotaure-|bullet\d|trail\d|carry\d|back\d|aim\d)', name):
        return 'weapons'
    if re.match(r'(?:look\d|stand\d|cutin\d|item\d|bot-|wing|hf\d+-.*(?:look|stand|pose))', name):
        return 'outfits'
    if re.match(r'(?:fx-|prop-|combat-title-|tribal|npc|vip-|pow)', name):
        return 'effects'
    return 'ui'


def optimize(name, data, work, report, enabled):
    if not enabled or not name.endswith('.png'):
        return data
    from PIL import Image
    work = work / 'png' / hashlib.sha256(data).hexdigest()
    work.mkdir(parents=True, exist_ok=True)
    original = Image.open(io.BytesIO(data)).convert('RGBA')
    best = data
    for tool in ('pngquant', 'oxipng'):
        executable = shutil.which(tool)
        if not executable:
            continue
        src, out = work / 'optimizer-in.png', work / 'optimizer-out.png'
        src.write_bytes(best)
        out.unlink(missing_ok=True)
        command = ([executable, '--force', '--quality', '100-100', '--speed', '3', '--output', str(out), '--', str(src)] if tool == 'pngquant'
                   else [executable, '-o', '3', '--out', str(out), str(src)])
        # A cache keyed by source bytes + exact optimizer version, never by filename.
        version = subprocess.run([executable, '--version'], capture_output=True).stdout
        cached = work / (tool + '-' + hashlib.sha256(best + version).hexdigest() + '.png')
        if cached.exists():
            candidate = cached.read_bytes()
            check = Image.open(io.BytesIO(candidate)).convert('RGBA')
            if check.size == original.size and check.tobytes() == original.tobytes() and len(candidate) < len(best):
                report['png_bytes_saved'] += len(best) - len(candidate)
                best = candidate
            continue
        try:
            run = subprocess.run(command, capture_output=True, timeout=30, env={**os.environ, 'OMP_NUM_THREADS': '1', 'RAYON_NUM_THREADS': '1'})
        except subprocess.TimeoutExpired:
            report['optimizer_errors'] += 1
            continue
        if tool == 'pngquant' and run.returncode == 99:
            report['quantization_rejected'] += 1
            cached.write_bytes(best)
            continue
        if run.returncode or not out.exists():
            report['optimizer_errors'] += 1
            continue
        candidate = out.read_bytes()
        check = Image.open(io.BytesIO(candidate)).convert('RGBA')
        if check.size != original.size or check.tobytes() != original.tobytes():
            report['pixel_change_rejected'] += 1
        elif len(candidate) < len(best):
            report['png_bytes_saved'] += len(best) - len(candidate)
            best = candidate
        cached.write_bytes(best)
    return best


def put_zip(archive, name, data):
    entry = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0))
    entry.compress_type = zipfile.ZIP_DEFLATED
    archive.writestr(entry, data)


def change(text, old, new, count=1):
    if text.count(old) != count:
        raise ValueError('Source adapter drift: ' + old[:100])
    return text.replace(old, new)


def adapt_sources(destination, profile=None):
    for source in sorted((ROOT / 'src').glob('*.java')):
        text = source.read_text(encoding='utf-8-sig')
        text = re.sub(r'(?:c\.getClass\(\)|getClass\(\)|WingPackedArt\.class)\.getResourceAsStream\(', 'AssetStore.open(', text)
        if source.name in ('PhoneCanvas.java', 'CombatTitles.java', 'WingPackedArt.java'):
            text = text.replace('Image.createImage("/', 'AssetStore.image("/')
        if source.name == 'GunnyMIDlet.java':
            text = change(text, '    PhoneCanvas game;', '    PhoneCanvas game;\n    PakBoot pakBoot;')
            text = change(text, '        try{\n            if(game==null){', '        try{\n            if(game==null&&!AssetStore.ready){\n                if(pakBoot==null)pakBoot=new PakBoot(this);\n                Display.getDisplay(this).setCurrent(pakBoot.form);return;\n            }\n            if(game==null){')
            text = change(text, 'protected void destroyApp(boolean unconditional){if(game!=null)game.stop();}', 'protected void destroyApp(boolean unconditional){if(pakBoot!=null&&pakBoot.worker!=null)pakBoot.worker.cancel();if(game!=null)game.stop();AssetStore.clear();}')
        if source.name == 'PhoneCanvas.java':
            text = change(text, '    void releaseBattleArt() {', '    void releaseBattleArt() {\n        AssetStore.trim();')
            text = change(text, '        if (vip.battleReady)\n            return;\n        System.gc();', '        if (vip.battleReady)\n            return;\n        AssetStore.clear();\n        System.gc();')
            text = change(text, '    void stop() {', '    void stop() {\n        AssetStore.trim();')
            text = change(text, '            g.drawRegion(im, x * s, y * s, w * s, h * s, flip ? Sprite.TRANS_MIRROR : Sprite.TRANS_NONE, ox + px * s,\n                    oy + py * s, Graphics.TOP | Graphics.LEFT);', '            E6DrawCache.region(g, im, x * s, y * s, w * s, h * s, flip ? Sprite.TRANS_MIRROR : Sprite.TRANS_NONE, ox + px * s, oy + py * s);')
            text = change(text, 'fpsText = "FPS " + fpsValue + ((onlineBattle() || offlineTest) ? " U" + updateMs + " P" + paintMs : "");', 'fpsText = "FPS " + fpsValue + " U" + updateMs + " P" + paintMs;')
            text = change(text, '        int key = anim + 100 * (u.slope + 65) + 20000 * (u.face + 1) + 60000 * u.weapon;', '        int key = anim + 100 * (u.slope + 65) + 20000 * (u.face + 1) + 60000 * u.weapon;\n        if (E6SlopeCache.draw(this,index,key,x,y)) return;')
            text = change(text, '            slopeBody[index] = Image.createRGBImage(slopeRotated, side, side, true);', '            if (E6SlopeCache.capture(this,index,key,slopeRotated,side,x,y)) {\n                slopeBody[index]=null;slopeKeys[index]=key;return;\n            }\n            slopeBody[index] = Image.createRGBImage(slopeRotated, side, side, true);')
        if source.name == 'MapSound.java':
            # MMAPI consumes a bounded FileConnection slice, not another 2 MiB song byte[].
            start = text.index('  byte[] data;')
            end = text.index('\n }\n private void release()', start)
            text = text[:start] + '  if(!current(token)){packed.close();return null;}\n  return packed;' + text[end:]
        (destination / source.name).write_text(text, encoding='utf-8')
    for source in (ROOT / 'pak/src').glob('*.java'):
        shutil.copyfile(source, destination / source.name)
    if profile is not None:
        values = {'ID': next(k for k, v in PROFILES.items() if v is profile), 'LABEL': profile['label'], 'DATA_FOLDER': profile['folder'],
                  'SCALE': profile['scale'], 'WIDTH': 320*profile['scale'], 'HEIGHT': 240*profile['scale']}
        values.update({name.upper(): profile[name] for name in ('image_budget', 'image_slots', 'image_max', 'frame_budget', 'frame_slots', 'frame_max', 'slope_budget', 'slope_slots', 'readers', 'read_buffer')})
        lines = ['/** Generated handset settings; assets are taken from this handset seed only. */', 'final class PakProfile {']
        for name, value in values.items():
            lines.append(' static final ' + ('String ' if isinstance(value, str) else 'int ') + name + '=' + (json.dumps(value) if isinstance(value, str) else str(value)) + ';')
        (destination / 'PakProfile.java').write_text('\n'.join(lines + ['}']), encoding='utf-8')
    leftovers = []
    for source in destination.glob('*.java'):
        if source.name not in ('AssetStore.java', 'PakInstaller.java') and re.search(r'getResourceAsStream|Image\.createImage\("/', source.read_text(encoding='utf-8')):
            leftovers.append(source.name)
    if leftovers:
        raise ValueError('Unadapted resources: ' + ', '.join(leftovers))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--profile', choices=PROFILES, default='e6')
    parser.add_argument('--tools', type=Path, required=True)
    parser.add_argument('--jsr75', type=Path, default=ROOT / 'build/e6-pak-tools/microemu-jsr-75.jar', help='Compile-only JSR75 API; never shipped')
    parser.add_argument('--seed', type=Path)
    parser.add_argument('--output', type=Path)
    parser.add_argument('--asset-url', default='', help='Static publish/ URL; empty = manual/offline until configured')
    parser.add_argument('--asset-dir', default='', help='Optional JSR75 file:/// data folder; default detects memory card')
    parser.add_argument('--optimize-png', action='store_true', help='Use installed pngquant/oxipng, accept only exact RGBA pixels')
    args = parser.parse_args()
    version = re.search(r'VERSION\s*=\s*"([^"]+)"', (ROOT / 'src/GameRelease.java').read_text(encoding='utf-8-sig')).group(1)
    profile = PROFILES[args.profile]
    width, height = 320*profile['scale'], 240*profile['scale']
    data_folder, jar_stem = profile['folder'], 'Gunny-' + profile['label'] + '-PAK'
    seed = args.seed or ROOT.parent / ('public/downloads/' + profile['seed'] + version.replace('.', '') + '.jar')
    tools, output = args.tools.resolve(), (args.output or ROOT / ('build/' + args.profile + '-pak/dist')).resolve()
    if output == ROOT.parent or ROOT.parent / 'public' in output.parents or output == ROOT.parent / 'public':
        raise SystemExit('Use a separate experiment output directory, never public releases.')
    if not args.jsr75.is_file():
        raise SystemExit('Missing compile-only JSR75 jar. Obtain org.microemu:microemu-jsr-75:2.0.4 from Maven Central and pass --jsr75.')
    if args.optimize_png and not any(shutil.which(t) for t in ('pngquant', 'oxipng')):
        raise SystemExit('Install pngquant/oxipng or omit --optimize-png; build preserves all existing PNG bytes.')
    work = ROOT / ('build/' + args.profile + '-pak/work')
    sources, classes = work / 'src', work / 'classes'
    for folder in (work, sources, classes, output, output / data_folder, output / 'publish'):
        folder.mkdir(parents=True, exist_ok=True)
    for path in sources.glob('*.java'):
        path.unlink()
    for path in classes.glob('*.class'):
        path.unlink()
    report = dict(version=version, profile=args.profile, width=width, height=height, data_folder=data_folder, jar_stem=jar_stem,
                  seed_sha256=hashlib.sha256(seed.read_bytes()).hexdigest(), png_bytes_saved=0, pixel_change_rejected=0, quantization_rejected=0, optimizer_errors=0,
                  optimizers={t: shutil.which(t) for t in ('pngquant', 'oxipng')}, cache_budget=profile['image_budget'], region_cache_budget=profile['frame_budget'], slope_cache_budget=profile['slope_budget'],
                  read_buffer=profile['read_buffer'], idle_readers=profile['readers'], max_shard=MAX_PACK, target_shard=TARGET_SHARD, embedded_budget=profile['embedded'], format=2)
    with zipfile.ZipFile(seed) as original:
        if original.read('screen.dat') != bytes([profile['scale']]):
            raise SystemExit('Seed resolution does not match --profile; never substitute E6 artwork into E72.')
        names = sorted(n for n in original.namelist() if not n.endswith('/') and not n.endswith('.class') and not n.startswith('META-INF/'))
        embedded, groups = {}, collections.defaultdict(dict)
        hot_ui = embed_hot_ui(names, original, profile['embedded'])
        originals = {}
        for name in names:
            if '/' in name or not re.fullmatch(r'[A-Za-z0-9_.-]+', name):
                raise ValueError('Unsupported resource path ' + name)
            data = original.read(name)
            originals[name] = hashlib.sha256(data).hexdigest()
            if name in hot_ui:
                embedded[name] = data
            else:
                groups[group(name)][name] = data
        manifest_lines = []
        for line in original.read('META-INF/MANIFEST.MF').decode().splitlines():
            if line.startswith(' ') and manifest_lines:
                manifest_lines[-1] += line[1:]
            elif line.strip():
                manifest_lines.append(line)
    if args.optimize_png:
        # Deduplicate identical inputs before concurrent optimizers touch their cache directories.
        unique = {hashlib.sha256(data).digest(): (name, data) for files in groups.values() for name, data in files.items() if name.endswith('.png')}
        def job(item):
            key, (name, data) = item
            counts = dict(png_bytes_saved=0, pixel_change_rejected=0, quantization_rejected=0, optimizer_errors=0)
            return key, optimize(name, data, work, counts, True), counts
        optimized = {}
        with ThreadPoolExecutor(max_workers=4) as pool:
            for i, (key, data, counts) in enumerate(pool.map(job, unique.items())):
                optimized[key] = data
                for name, count in counts.items():
                    report[name] += count
                if i % 100 == 0:
                    print('Pixel-verified PNG optimization:', i, '/', len(unique), flush=True)
        for files in groups.values():
            for name, data in files.items():
                if name.endswith('.png'):
                    files[name] = optimized[hashlib.sha256(data).digest()]
    packs, pack_ids, entries, stats = [], {}, {}, {}
    for category in sorted(groups):
        payload, pending, dedupe = bytearray(), [], {}
        category_count = 0

        def flush():
            nonlocal payload, pending, dedupe, category_count
            if not payload:
                return
            digest = hashlib.sha256(payload).digest()
            filename = category + '-' + digest.hex() + '.gpk'
            p = pack_ids.get(filename)
            if p is None:
                p = len(packs)
                pack_ids[filename] = p
                packs.append((filename, len(payload), digest))
                category_count += 1
            for name, offset, data in pending:
                entries[name] = (p, offset, len(data), zlib.crc32(data))
            (output / data_folder / filename).write_bytes(payload)
            shutil.copyfile(output / data_folder / filename, output / 'publish' / filename)
            payload, pending, dedupe = bytearray(), [], {}

        for name, data in sorted(groups[category].items(), key=lambda item: locality(item[0])):
            if len(data) > MAX_PACK:
                raise ValueError('Resource exceeds shard limit: ' + name)
            digest = hashlib.sha256(data).digest()
            if digest not in dedupe and len(payload) + len(data) > TARGET_SHARD:
                flush()
            if digest in dedupe:
                offset = dedupe[digest]
                assert payload[offset:offset + len(data)] == data
            else:
                offset = len(payload)
                dedupe[digest] = offset
                payload.extend(data)
            pending.append((name, offset, data))
        flush()
        stats[category] = dict(entries=len(groups[category]), shards=category_count, source_bytes=sum(map(len, groups[category].values())))
    contract = b''.join(utf(n) + hashlib.sha256(data).digest() for category in sorted(groups) for n, data in groups[category].items())
    release = hashlib.sha256(contract).hexdigest()[:24]
    if len(packs) > 512:
        raise ValueError('Too many shards for the device index')
    catalog = struct.pack('>IHHH', 0x47504B31, 2, width, height) + utf(version) + utf(release) + struct.pack('>H', len(packs))
    for name, size, digest in packs:
        catalog += utf(name) + struct.pack('>I', size) + digest
    catalog += struct.pack('>H', len(entries))
    for name, (p, offset, length, crc) in sorted(entries.items()):
        catalog += utf(name) + struct.pack('>HIII', p, offset, length, crc)
    if len(catalog) > 512 * 1024:
        raise ValueError('Catalog exceeds runtime cap')
    for folder in (data_folder, 'publish'):
        (output / folder / 'catalog.gpi').write_bytes(catalog)
    # Audit all indexed ranges against current payloads, including duplicate aliases.
    loaded = {}
    for name, (p, offset, length, crc) in entries.items():
        filename = packs[p][0]
        if filename not in loaded:
            loaded[filename] = (output / data_folder / filename).read_bytes()
        data = loaded[filename][offset:offset + length]
        assert len(data) == length and zlib.crc32(data) == crc
        assert data == groups[group(name)][name]
    del loaded
    adapt_sources(sources, profile)
    classpath = os.pathsep.join(str(x) for x in (tools / 'cldcapi11.jar', tools / 'midpapi20.jar', args.jsr75.resolve()))
    subprocess.run(['java', '-jar', str(tools / 'ecj.jar'), '-nowarn', '-source', '1.3', '-target', '1.2', '-encoding', 'UTF-8', '-bootclasspath', classpath,
                    '-sourcepath', str(sources), '-d', str(classes), str(sources / 'GunnyMIDlet.java'), str(sources / 'StudioArmOverlay.java'), str(sources / 'StudioWeaponPose.java')], check=True)
    with zipfile.ZipFile(work / 'classes.jar', 'w') as jar:
        for path in sorted(classes.glob('*.class')):
            put_zip(jar, path.name, path.read_bytes())
    (work / 'verified.jar').unlink(missing_ok=True)
    config = work / 'proguard.pro'
    config.write_text('\n'.join(['-injars "' + str(work / 'classes.jar') + '"', '-outjars "' + str(work / 'verified.jar') + '"'] +
                                ['-libraryjars "' + str(x) + '"' for x in (tools / 'cldcapi11.jar', tools / 'midpapi20.jar', args.jsr75.resolve())] +
                                ['-microedition', '-target 1.2', '-dontshrink', '-dontoptimize', '-dontobfuscate', '-keepattributes Exceptions,InnerClasses']), encoding='utf-8')
    subprocess.run(['java', '-jar', str(tools / 'proguard.jar'), '@' + str(config)], check=True)
    manifest = {}
    for line in manifest_lines:
        key, value = line.split(': ', 1)
        manifest[key] = value
    manifest.update({'MIDlet-Name': 'Gunny Java ' + profile['label'] + ' PAK', 'MIDlet-1': 'Gunny Java ' + profile['label'] + ' PAK, /icon.png, GunnyMIDlet',
                     'MIDlet-Description': 'Gunny ' + profile['label'] + ' PAK experimental - separate install',
                     'Nokia-MIDlet-Original-Display-Size': str(width)+','+str(height), 'Nokia-MIDlet-Target-Display-Size': str(width)+','+str(height),
                     'MIDlet-Permissions-Opt': 'javax.microedition.io.Connector.socket, javax.microedition.io.Connector.http, javax.microedition.io.Connector.https, javax.microedition.io.Connector.file.read, javax.microedition.io.Connector.file.write'})
    if args.asset_url:
        manifest['Gunny-Asset-URL'] = args.asset_url
    if args.asset_dir:
        manifest['Gunny-Asset-Dir'] = args.asset_dir
    jar_path = output / (jar_stem + '.jar')
    folded = []
    for key, value in manifest.items():
        line = key + ': ' + value
        while len(line.encode('utf-8')) > 70:
            # Manifest values here are deliberately ASCII, including escaped file URLs.
            folded.append(line[:70])
            line = ' ' + line[70:]
        folded.append(line)
    with zipfile.ZipFile(jar_path, 'w') as jar, zipfile.ZipFile(work / 'verified.jar') as compiled:
        put_zip(jar, 'META-INF/MANIFEST.MF', ('\r\n'.join(folded) + '\r\n\r\n').encode())
        for name in sorted(compiled.namelist()):
            if name.endswith('.class'):
                if '/' in name:
                    raise ValueError('Do not ship JSR75 or emulator implementation classes')
                put_zip(jar, name, compiled.read(name))
        for name, data in embedded.items():
            put_zip(jar, name, data)
        put_zip(jar, 'pak/catalog.gpi', catalog)
    jad = {k: v for k, v in manifest.items() if k != 'Manifest-Version'}
    jad.update({'MIDlet-Jar-URL': jar_path.name, 'MIDlet-Jar-Size': str(jar_path.stat().st_size)})
    (output / (jar_stem + '.jad')).write_text('\n'.join(k + ': ' + v for k, v in jad.items()) + '\n', encoding='utf-8')
    report.update(dict(seed_bytes=seed.stat().st_size, thin_jar_bytes=jar_path.stat().st_size, embedded_entries=len(embedded), embedded_bytes=sum(map(len, embedded.values())), external_entries=len(entries),
                       catalog_bytes=len(catalog), groups=stats, packs=len(packs), packed_bytes=sum(p[1] for p in packs), release=release,
                       retained_atlases=sum(n.startswith(('weapon-combat-', 'wingv4-')) for n in entries), resource_sha256=originals))
    (output / 'build-report.json').write_text(json.dumps(report, indent=2), encoding='utf-8')
    shutil.copyfile(ROOT / 'pak/README.md', output / 'HUONG-DAN.md')
    if args.profile == 'e72':
        shutil.copyfile(ROOT / 'pak/E72.md', output / 'HUONG-DAN.md')
    shutil.copyfile(ROOT / ('pak/E72-VERIFICATION.md' if args.profile == 'e72' else 'pak/VERIFICATION.md'), output / 'KIEM-TRA.md')
    allowed = [jar_path, output / (jar_stem + '.jad'), output / 'HUONG-DAN.md', output / 'KIEM-TRA.md', output / 'build-report.json', output / data_folder / 'catalog.gpi']
    allowed += [output / data_folder / name for name, _, _ in packs]
    archive_path = output / (args.profile + '-pak.zip')
    with zipfile.ZipFile(archive_path, 'w') as archive:
        for path in allowed:
            put_zip(archive, path.relative_to(output).as_posix(), path.read_bytes())
    print(json.dumps({k: v for k, v in report.items() if k != 'resource_sha256'}, indent=2))
    print('Parallel experiment:', archive_path)


if __name__ == '__main__':
    main()
