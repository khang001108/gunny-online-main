"""Rebuild CLDC client classes and preserve the shipped handset assets."""
import argparse
import copy
from pathlib import Path
import subprocess
import zipfile
import re
import os
import time
import hashlib
import sys
import json
from package_downloads import PROFILES, restore_missing, package
from retire_asha import retire_asha
from tools.prepare_audio import load_pack
from tools.jewelry_pack import kept_icons, omitted as omitted_jewelry
from tools.pet_lossless_pack import prepare as prepare_pet_pack, omitted as omitted_pet

root = Path(__file__).resolve().parent
parser = argparse.ArgumentParser()
parser.add_argument('--profile', choices=('all','e72','e6','640x360'), default='all', help='640x360 is a local-only isolated build')
parser.add_argument('--tools', type=Path, help='Directory containing ecj.jar, proguard.jar, cldcapi11.jar, midpapi20.jar')
parser.add_argument('--hall-audio', type=Path, help='Retired: use tools/prepare_audio.py --hall instead')
parser.add_argument('--menu-audio', type=Path, help='Retired: use tools/prepare_audio.py --menu instead')
parser.add_argument('--code-only', action='store_true', help='Compile and preverify without replacing release installers')
parser.add_argument('--package-only', action='store_true', help='Package existing JAR/JAD pairs without recompiling')
args = parser.parse_args()
# The pack is encoded once from original FLVs. Never transcode an already compressed seed.
# Updating a track uses tools/prepare_audio.py; normal/manual builds need no ffmpeg.
audio_assets = load_pack(root)
if args.hall_audio or args.menu_audio:
    raise SystemExit('To replace original audio use tools/prepare_audio.py --source <Resource/sound> --hall <file> --menu <file>; then rebuild.')
print('Verified compressed audio pack: '+str(len(audio_assets))+' songs, '+str(sum(map(len,audio_assets.values())))+' bytes.')

retire_asha(root.parent)
if (root.parent/'.git').exists():subprocess.run([sys.executable,'-B',str(root.parent/'deploy/setup_git.py')],check=True)
if args.package_only and args.profile != 'all': parser.error('--package-only is not supported for isolated profile')
if args.package_only:
    package(root.parent/'public/downloads')
    raise SystemExit(0)
if args.tools is None:parser.error('--tools is required for compilation')
selected = PROFILES if args.profile == 'all' else {args.profile: PROFILES[args.profile]}
downloads = root.parent/'public/downloads' if args.profile == 'all' else root/'build'/(args.profile+'-java')
if args.profile != 'all':
    import shutil
    downloads.mkdir(parents=True,exist_ok=True)
    seed = root.parent/'public/downloads'/(args.profile+'.zip')
    shutil.copyfile(seed,downloads/(args.profile+'.zip'))
    # Start from the verified canonical asset seed, never stale local JARs.
    for p in downloads.glob('*.jar'): p.unlink()
    for p in downloads.glob('*.jad'): p.unlink()
restore_missing(downloads, selected)
tools = args.tools.resolve()
# Fail before compilation if the release files were not overlaid together.
APP_VERSION = "7.9.23"
for release_source in (root/'src/GameRelease.java', root.parent/'backend/src/GameRelease.java'):
    if not release_source.is_file():
        raise SystemExit('Missing release source: '+str(release_source))
    release_text = release_source.read_text(encoding='utf-8-sig')
    version = re.search(r'\bVERSION\s*=\s*"([^"]+)"', release_text)
    epoch = re.search(r'\bEPOCH\s*=\s*(\d+)', release_text)
    if not version or version.group(1) != APP_VERSION or not epoch or epoch.group(1) != '81':
        raise SystemExit('Release mismatch: '+str(release_source)+'; expected 7.9.23 HF81 (shared throw ballistics and isolated practice). Update client and server together.')
release_hashes = downloads/'Gunny-7923-SHA256.txt'
# Invalidate the marker before compiling, not after compilation succeeds.
if not args.code_only:
    release_hashes.unlink(missing_ok=True)
build = root / 'build'
classes = build / 'classes'
classes.mkdir(parents=True, exist_ok=True)
# Always regenerate both intermediate jars. ProGuard 6.2.2 otherwise
# may reuse an older output when filesystem timestamps compare equal.
for intermediate in (build/'classes.jar', build/'preverified.jar'):
    intermediate.unlink(missing_ok=True)
for stale in classes.glob('*.class'):
    stale.unlink()
required_classes = ('PowPortraitCache.class', 'ForgeExchangeRules.class', 'ForgeWorkshop.class', 'ForgeSupplies.class', 'ForgeLocal.class', 'Native360Layout.class', 'PracticeLab.class', 'AegisRules.class', 'AngelRules.class', 'AngelInventory.class', 'MapSpawns.class', 'Battle$SpawnGround.class', 'BattleProps.class', 'PropCombatArt.class', 'MapSound.class', 'MapAudio.class', 'BattleAchievements.class', 'GameEntry.class', 'QuestScreen.class', 'QuestBook.class', 'QuestData.class', 'GuideData.class', 'GuideDialog.class', 'OfflineQuests.class', 'QuestPractice.class', 'CombatTracker.class', 'GameRelease.class', 'PvpCardRules.class', 'CombatTitles.class', 'WeaponCombatArt.class', 'WeaponCombatArt$Pack.class', 'StudioArmOverlay.class', 'StudioArmOverlay$Entry.class', 'StudioWeaponPose.class', 'VipSystem.class', 'WingAttachment.class', 'WingOneArt.class', 'WingGroupArt.class', 'WingBattleArt.class', 'WingBalancedArt.class', 'WingPackedArt.class', 'WingPackedArt$Work.class')
# Repack source timelines losslessly before compiling/loading the final overlays.
pet_pack_files = None if args.code_only else prepare_pet_pack(root)
source_receipt = json.dumps({'format':1,'version':APP_VERSION,
    'sources':{p.name:hashlib.sha256(p.read_bytes()).hexdigest() for p in sorted((root/'src').glob('*.java'))}},
    sort_keys=True,separators=(',',':')).encode('utf-8')
receipt_name = 'META-INF/gunny-build.json'
subprocess.run(['java', '-jar', str(tools/'ecj.jar'), '-nowarn', '-source', '1.3', '-target', '1.2', '-encoding', 'UTF-8', '-bootclasspath', str(tools/'cldcapi11.jar')+os.pathsep+str(tools/'midpapi20.jar'), '-sourcepath', str(root/'src'), '-d', str(classes), str(root/'src/GunnyMIDlet.java'), str(root/'src/StudioArmOverlay.java'), str(root/'src/StudioWeaponPose.java')], check=True)
missing = [name for name in required_classes if not (classes/name).is_file()]
if missing:
    raise SystemExit('ECJ missing compiled classes: '+', '.join(missing))
with zipfile.ZipFile(build/'classes.jar', 'w', zipfile.ZIP_DEFLATED) as archive:
    for path in classes.glob('*.class'):
        archive.write(path, path.name)
config = build/'proguard.pro'
config.write_text('\n'.join([
    '-injars "'+str(build/'classes.jar')+'"',
    '-outjars "'+str(build/'preverified.jar')+'"',
    '-libraryjars "'+str(tools/'cldcapi11.jar')+'"',
    '-libraryjars "'+str(tools/'midpapi20.jar')+'"',
    '-microedition', '-target 1.2', '-dontshrink', '-dontoptimize', '-dontobfuscate', '-keepattributes Exceptions,InnerClasses',
]), encoding='utf-8')
subprocess.run(['java', '-jar', str(tools/'proguard.jar'), '@'+str(config)], check=True)
# Verify new preverified output before modifying any release JAR.
with zipfile.ZipFile(build/'preverified.jar') as verified, zipfile.ZipFile(build/'classes.jar') as compiled:
    names = set(verified.namelist())
    missing = sorted(n for n in compiled.namelist() if n.endswith('.class') and n not in names)
    if missing:
        raise SystemExit('ProGuard missing compiled classes: '+', '.join(missing))
    if verified.testzip() is not None:
        raise SystemExit('ProGuard output CRC error')
print('Fresh ECJ and ProGuard output verified: '+str(len([n for n in names if n.endswith('.class')]))+' classes.')
if args.code_only:
    print('Compiled and preverified client classes.')
    raise SystemExit(0)
release_errors=[]
APP_VENDOR = "Ronin-Lap"
APP_DESCRIPTION = "Gunny Java Online - Tac gia: Ronin-Lap"

VIEWPORT_PROPERTIES = {
    'MIDlet-Name': 'Gunny Java 640x360',
    'MIDlet-1': 'Gunny Java 640x360, /icon.png, GunnyMIDlet',
    'Nokia-MIDlet-Original-Display-Size': '640,360',
    'Nokia-MIDlet-Target-Display-Size': '640,360',
}

def repair_manifest(data, wide=False):
    # These unsigned Java ME installers use a single main attribute section.
    # Repair old releases that appended MIDlet-Description after a blank line.
    lines = data.splitlines()
    attrs = []
    seen = set()
    for line in lines:
        if not line.strip():
            continue
        if line.startswith(b" "):
            if not attrs:
                raise ValueError("Invalid manifest continuation")
            attrs[-1] += line[1:]
            continue
        key, sep, value = line.partition(b": ")
        if not sep or not re.fullmatch(rb"[A-Za-z0-9_-]+", key):
            raise ValueError("Invalid manifest attribute: " + repr(line))
        if key.lower() == b"name":
            raise ValueError("Unexpected named manifest section; refusing to flatten it")
        attrs.append(line)
    updates = {
        b"midlet-version": (b"MIDlet-Version", APP_VERSION.encode("ascii")),
        b"midlet-vendor": (b"MIDlet-Vendor", APP_VENDOR.encode("ascii")),
        b"midlet-description": (b"MIDlet-Description", APP_DESCRIPTION.encode("ascii")),
    }
    if wide:
        updates.update({key.lower().encode('ascii'): (key.encode('ascii'), value.encode('ascii'))
                        for key, value in VIEWPORT_PROPERTIES.items()})
    result = []
    for line in attrs:
        key = line.split(b":", 1)[0].lower()
        if key in seen:
            if key in updates:
                continue
            raise ValueError("Duplicate manifest attribute: " + repr(key))
        seen.add(key)
        if key in updates:
            name, value = updates[key]
            line = name + b": " + value
        if key == b"gunny-server-url":
            line = line.replace(b"socket://gunnyjava.xubi.org:22122", b"socket://gunnyjava.xubi.org:22123")
        result.append(line)
    for key, (name, value) in updates.items():
        if key not in seen:
            result.append(name + b": " + value)
    if not result or not result[0].lower().startswith(b"manifest-version: "):
        raise ValueError("Missing Manifest-Version at start of manifest")
    required = (b"midlet-name", b"midlet-1", b"microedition-configuration", b"microedition-profile")
    if any(key not in seen for key in required):
        raise ValueError("Missing required Java ME manifest attribute")
    # Fold long lines without changing the value; use CRLF throughout.
    physical = []
    for line in result:
        physical.append(line[:70])
        rest = line[70:]
        while rest:
            physical.append(b" " + rest[:69])
            rest = rest[69:]
    return b"\r\n".join(physical) + b"\r\n\r\n"

def upsert_prop_text(text, key, value):
    line = key + ": " + value
    pattern = r"(?m)^" + re.escape(key) + r": [^\r\n]+"
    if re.search(pattern, text):
        return re.sub(pattern, line, text)
    ending = "" if text.endswith(("\n", "\r")) else "\n"
    return text + ending + line + "\n"
# These sizes/effects have no runtime references; do not reintroduce them via overlays.
jewelry_icons = kept_icons(root)
def retired_asset(name):
    if pet_pack_files is not None and omitted_pet(name, pet_pack_files): return True
    if omitted_jewelry(name, jewelry_icons): return True
    if name in {'music-hall.mp3', 'auth-logo.png', 'online-button.png', 'online-waiting.png', 'roomlist-font.png', 'auth-background.png', 'teams-room-slot.png', 'online-card.png', 'auth-input.png', 'online-frame.png', 'teams-room-closed.png', 'auth-logo-small.png', 'auth-register-panel.png', 'roomlist-card.png', 'auth-button.png', 'teams-start.png', 'auth-login-panel.png', 'online-classic-frame.png'}:return True
    return name.startswith('hf39-npc-') or name == 'fx-pow-ring.png' or name.startswith(('wing795-game-', 'wing812-packed-', 'wing1-free-', 'winggroup-free-', 'wingbal')) or bool(re.fullmatch(r'vip-ring-[0-2]-(144|216)\.png', name)) or bool(re.fullmatch(r'vip-ring-hf18-[0-2]-8\.png', name))

with zipfile.ZipFile(build/'preverified.jar') as code:
    for profile, name in selected.items():
        wide = profile == '640x360'
        scale = 1 if profile == 'e72' else 2
        seed_name = PROFILES['e6'] if wide else name
        jar = downloads/(name+'.jar')
        temp = build/(name+'.jar')
        overlays = {p.name:p.read_bytes() for p in (root/('assets2' if scale == 2 else 'assets1')).iterdir() if p.is_file() and p.suffix in ('.png','.dat') and p.name!='tribal797-loading-bg.png' and not retired_asset(p.name)}
        # Shared artwork stays at its native pixel density; profile 3 selects a separate 640x360 layout.
        if wide: overlays["screen.dat"] = b"\x03"
        overlays.update(audio_assets)
        seed = next((p for p in (jar, downloads/(seed_name+'.jar'), downloads/(name.replace('7923','7922')+'.jar'), downloads/(name.replace('7923','7921')+'.jar'), downloads/(name.replace('7923','7920')+'.jar'), downloads/(name.replace('7923','7918')+'.jar'), downloads/(name.replace('7923','7917')+'.jar')) if p.is_file()), None)
        if seed is None:
            raise SystemExit('Missing handset asset seed: '+name)
        with zipfile.ZipFile(seed) as original, zipfile.ZipFile(temp, 'w', zipfile.ZIP_DEFLATED, allowZip64=False) as output:
            legacy = profile == 'e72'
            if legacy:
                manifest_entry = zipfile.ZipInfo('META-INF/MANIFEST.MF',(2000,1,1,0,0,0))
                manifest_entry.create_system=0;manifest_entry.external_attr=0x20
                output.writestr(manifest_entry,repair_manifest(original.read('META-INF/MANIFEST.MF'),wide))
            for info in original.infolist():
                if info.filename==receipt_name:continue
                if legacy and (info.is_dir() or info.filename.upper()=='META-INF/MANIFEST.MF'):continue
                if legacy and info.filename.upper().startswith('META-INF/') and info.filename.upper().endswith(('.SF','.RSA','.DSA')):raise SystemExit('Signed E72 seed requires re-signing')
                if info.filename.lower().endswith((".mp3", ".flv", ".wav", ".amr", ".aac", ".ogg", ".mid")) or retired_asset(info.filename) or (info.filename=='tribal797-loading-bg.png' or info.filename.startswith(('tribal-npc-', 'tribal-cover-')) or info.filename.startswith(('wing792-','wing793-','wing795-show-')) or re.match(r'vip-wing-[0-5]-(24|44|72)\.png$', info.filename)) or info.filename.startswith('vip-progress') or 'vip-ring-' in info.filename and '-216.png' in info.filename or info.filename.endswith('.class') or info.filename in overlays or info.filename in ('stone780.png','forge780-success.png','forge780-success-slot.png'):
                    continue
                data = original.read(info.filename)
                if info.filename.upper() == 'META-INF/MANIFEST.MF':
                    data = repair_manifest(data, wide)
                if legacy:
                    info=zipfile.ZipInfo(info.filename,(2000,1,1,0,0,0));info.create_system=0;info.external_attr=0x20;info.compress_type=zipfile.ZIP_DEFLATED;info.create_version=info.extract_version=20
                output.writestr(info, data)
            for filename,data in overlays.items():
                entry=zipfile.ZipInfo(filename,(2000,1,1,0,0,0));entry.create_system=0;entry.extra=b"";entry.flag_bits=0;entry.external_attr=0x20
                entry.compress_type=zipfile.ZIP_DEFLATED
                entry.create_version=entry.extract_version=20
                output.writestr(entry,data)
            for info in code.infolist():
                if info.filename.endswith('.class'):
                    entry=copy.copy(info)
                    entry.extra=b""
                    entry.flag_bits=0
                    entry.create_system=0
                    entry.compress_type=zipfile.ZIP_DEFLATED
                    entry.create_version=entry.extract_version=20
                    entry.external_attr=0x20
                    output.writestr(entry, code.read(info.filename))
            entry=zipfile.ZipInfo(receipt_name,(2000,1,1,0,0,0));entry.create_system=0;entry.external_attr=0x20
            output.writestr(entry,source_receipt,compress_type=zipfile.ZIP_DEFLATED)
        with zipfile.ZipFile(temp) as candidate:
            if candidate.read(receipt_name)!=source_receipt:raise SystemExit('Stale Java source receipt')
            actual_audio = {n for n in candidate.namelist() if n.endswith('.mp3')}
            if actual_audio != set(audio_assets) or any(candidate.read(n) != b for n,b in audio_assets.items()):
                raise SystemExit('Missing, stale or duplicate soundtracks in '+str(temp))
            manifest = candidate.read('META-INF/MANIFEST.MF')
            if repair_manifest(manifest, wide) != manifest:
                raise SystemExit('Manifest normalization failed: '+str(temp))
            if 'GunnyMIDlet.class' not in candidate.namelist():
                raise SystemExit('Missing GunnyMIDlet.class: '+str(temp))
            for required in required_classes:
                if required not in candidate.namelist():
                    raise SystemExit('Missing wing/release class: '+required)
            if APP_VERSION.encode('ascii') not in candidate.read('GameRelease.class'):
                raise SystemExit('Wrong GameRelease.class version')
            prop_assets = [('angel-bullet.png',512,128),('angel-impact.png',384,1024),('prop-heal.png',336,256),('prop-aegis.png',192,128),('prop-up-armor.png',384,384),('prop-up-power.png',384,384),('prop-nuclear-impact.png',480,480),('prop-nuclear-bullet.png',512,32)]
            prop_assets += [('kit-item'+str(i)+suffix+'.png',24,24) for i in range(7,16) for suffix in ('','-gray')]
            for asset,w,h in prop_assets:
                data=overlays.get(asset,b'')
                if len(data)<24 or int.from_bytes(data[16:20],'big')!=w*scale or int.from_bytes(data[20:24],'big')!=h*scale or candidate.read(asset)!=data:
                    raise SystemExit('Missing battle prop artwork: '+asset)
            for weapon in (w for w in range(20) if w != 6):
                required = 'weapon-combat-'+str(weapon)+'.dat'
                if required not in overlays or not overlays[required].startswith(b'GWC1') or candidate.read(required) != overlays[required]:
                    raise SystemExit('Missing or stale normal/POW weapon art: '+required)
            required = 'minotaure-launch.dat'
            if required not in overlays or not overlays[required].startswith(b'GWC1') or candidate.read(required) != overlays[required]:
                raise SystemExit('Missing or stale Minotaure launch art: '+required)
            for sex in range(2):
                required = f'studio-arm-{sex}.png'
                if required not in overlays or candidate.read(required) != overlays[required]:
                    raise SystemExit('Missing or stale arm overlay: '+required)
            for title in range(1,7):
                required = f'combat-title-{title}.png'
                if required not in overlays or candidate.read(required) != overlays[required]:
                    raise SystemExit('Missing or stale combat title: '+required)
            for bot in range(14,len(re.findall(r'"[^"]*"',re.search(r'\bNAMES\s*=\s*\{(.*?)\};',(root/'src/BotRoster.java').read_text(encoding='utf-8'),re.S).group(1)))):
                for prefix,w,h in [('bot-look-',1296,48),('bot-stand-',40,50)]:
                    asset = prefix+str(bot)+'.png'
                    data = overlays.get(asset,b'')
                    if len(data)<24 or int.from_bytes(data[16:20],'big')!=w*scale or int.from_bytes(data[20:24],'big')!=h*scale or candidate.read(asset)!=data:
                        raise SystemExit('Missing or stale modular bot outfit: '+asset)
            quest_assets = ['quest-frame.png','quest-dialog.png','quest-arrow.png','quest-scroll.png','quest-book.png']+[f'quest-{kind}{npc}.png' for kind in ('npc','head') for npc in range(3)]
            for required in quest_assets:
                if required not in overlays or candidate.read(required) != overlays[required]:
                    raise SystemExit('Missing or stale NPC/quest artwork: '+required)
            arrow = overlays['quest-arrow.png']
            if int.from_bytes(arrow[16:20],'big')!=28*19*scale or int.from_bytes(arrow[20:24],'big')!=42*scale:
                raise SystemExit('Wrong trainer arrow atlas size')
            for map_id in [m['map'] for m in json.loads((root/'source-assets/maps/manifest.json').read_text(encoding='utf-8'))['maps']]:
                terrain_name = f'land{map_id}.png'
                data = overlays.get(terrain_name, b'')
                if len(data)<24 or int.from_bytes(data[16:20],'big')!=600*scale or int.from_bytes(data[20:24],'big')!=330*scale:
                    raise SystemExit('Missing or wrong 125% terrain: '+terrain_name)
                for kind in ('hard','collision'):
                    asset = f'{kind}{map_id}.dat'
                    if len(overlays.get(asset,b''))!=24750 or candidate.read(asset)!=overlays[asset]:
                        raise SystemExit('Missing or stale 125% map mask: '+asset)
                asset=f'spawn{map_id}.dat'
                data=overlays.get(asset,b'')
                if data[:4]!=b'GSP1' or len(data)!=6+4*int.from_bytes(data[4:6],'big') or candidate.read(asset)!=data:
                    raise SystemExit('Missing or stale safe spawn table: '+asset)
            required_wings = [f'wingv4-{w}-{a}.dat' for w,n in enumerate((13,14,14,15,12,5)) for a in range(n)]
            for required in required_wings:
                if required not in overlays or candidate.read(required) != overlays[required]:
                    raise SystemExit('Missing or stale wing overlay: '+required)
            if scale == 1:
                for packed in required_wings:
                    required = packed[:-4]+'.png'
                    if required not in overlays or candidate.read(required) != overlays[required]:
                        raise SystemExit('Missing or stale E72 native wing: '+required)
            if any(name.startswith('wingbal') for name in candidate.namelist()):
                raise SystemExit('Legacy Balanced assets unexpectedly present')
            print('Wing V4: verified '+str(len(required_wings))+' lossless packed atlases for '+name)
            bad_entry = candidate.testzip()
            if bad_entry is not None:
                raise SystemExit('CRC error: '+bad_entry)
        for attempt in range(6):
            try:
                os.replace(temp, jar)
                break
            except OSError:
                if attempt == 5:
                    release_errors.append(str(jar))
                    print("Khong the cap nhat "+str(jar)+". Hay dong gia lap/chuong trinh dang mo file JAR, roi chay lai client/Build.bat.")
                    break
                time.sleep(0.3)

        if str(jar) in release_errors:
            temp.unlink(missing_ok=True)
            continue
        with zipfile.ZipFile(jar) as installed:
            for entry in code.infolist():
                if entry.filename.endswith('.class') and installed.read(entry.filename)!=code.read(entry.filename):
                    raise SystemExit('Sai ma nguon trong JAR: '+str(jar))
        jad = downloads/(name+'.jad')
        jad_seed = next((p for p in (jad, downloads/(seed_name+'.jad'), downloads/(name.replace('7923','7922')+'.jad'), downloads/(name.replace('7923','7921')+'.jad'), downloads/(name.replace('7923','7920')+'.jad'), downloads/(name.replace('7923','7918')+'.jad'), downloads/(name.replace('7923','7917')+'.jad')) if p.is_file()), None)
        if jad_seed is None:
            raise SystemExit('Missing handset JAD seed: '+name)
        text = jad_seed.read_text(encoding="utf-8").lstrip("\x00\r\n").replace(":22122", ":22123")
        text = upsert_prop_text(text, "MIDlet-Version", APP_VERSION)
        text = upsert_prop_text(text, "MIDlet-Vendor", APP_VENDOR)
        text = upsert_prop_text(text, "MIDlet-Description", APP_DESCRIPTION)
        text = upsert_prop_text(text, "MIDlet-Jar-URL", name+".jar")
        text = upsert_prop_text(text, "MIDlet-Jar-Size", str(jar.stat().st_size))
        if wide:
            for key, value in VIEWPORT_PROPERTIES.items():
                text = upsert_prop_text(text, key, value)
        if profile == 'e72':
            with zipfile.ZipFile(jar) as z:
                mf=z.read('META-INF/MANIFEST.MF').replace(b'\r\n ',b'').decode('utf-8')
            attrs=[line for line in mf.splitlines() if ': ' in line and not line.lower().startswith('manifest-version:')]
            # Build a fresh unsigned JAD, not an old descriptor with mismatched size or stale certificate.
            attrs=[line for line in attrs if not line.lower().startswith(('midlet-jar-url:','midlet-jar-size:','midlet-jar-rsa-sha1:','midlet-certificate-'))]
            attrs.extend(['MIDlet-Jar-URL: '+jar.name,'MIDlet-Jar-Size: '+str(jar.stat().st_size)])
            jad.write_bytes(('\r\n'.join(attrs)+'\r\n').encode('utf-8'))
        else:
            jad.write_text(text, encoding='utf-8')
if release_errors:
    raise SystemExit('CHUA cap nhat cac ban cai dang bi khoa: '+', '.join(release_errors))
# All installers have been rebuilt successfully. Check JAD/JAR pairs before
# removing old release seeds. Never remove unrelated downloads or current files.
release_suffix = APP_VERSION.replace('.', '')
release_prefixes = tuple(stem.rsplit('-', 1)[0] + '-' for stem in selected.values())
for prefix in release_prefixes:
    stem = prefix + release_suffix
    current_jar = downloads / (stem + '.jar')
    current_jad = downloads / (stem + '.jad')
    if not current_jar.is_file() or not current_jad.is_file():
        raise SystemExit('Missing current release pair: ' + stem)
    props = dict(line.split(': ', 1) for line in current_jad.read_text(encoding='utf-8').splitlines() if ': ' in line)
    if (props.get('MIDlet-Jar-URL') != current_jar.name or
            props.get('MIDlet-Jar-Size') != str(current_jar.stat().st_size) or
            props.get('MIDlet-Version') != APP_VERSION):
        raise SystemExit('Invalid current JAD: ' + str(current_jad))

old_release = re.compile(r'(?:Gunny-E6-Online-|Gunny-E72-2009-Online-|Gunny-640x360-Online-)[0-9]+(?:-[A-Za-z0-9]+)*\.(?:jar|jad)')
old_hashes = re.compile(r'Gunny-(?:[0-9]+(?:-[A-Za-z0-9]+)*|mapfill)-SHA256\.txt')
current_files = {prefix + release_suffix + ext for prefix in release_prefixes for ext in ('.jar','.jad')}
current_files.add(release_hashes.name)
cleanup_errors = []
for path in sorted(downloads.iterdir()):
    if path.name in current_files or not path.is_file() or not (old_release.fullmatch(path.name) or old_hashes.fullmatch(path.name)):
        continue
    try:
        path.unlink()
        print('Removed old installer: ' + path.name)
    except OSError:
        cleanup_errors.append(path.name)
if cleanup_errors:
    raise SystemExit('Build OK, nhung chua xoa duoc file cu. Dong chuong trinh dang mo file va build lai: ' + ', '.join(cleanup_errors))
print('Rebuilt and verified '+','.join(selected)+' '+APP_VERSION+' JAR and JAD with canonical filenames.')

# Release marker checked in Docker. Written only after all builds pass.
files = [downloads / (prefix + release_suffix + ext) for prefix in release_prefixes for ext in ('.jar','.jad')]
release_hashes.write_bytes(''.join(hashlib.sha256(p.read_bytes()).hexdigest()+'  '+p.name+'\n' for p in files).encode('ascii'))
print('SHA256 release manifest: '+str(release_hashes))

# Canonical ZIPs are the only Git-published installers; raw pairs stay for local use.
package(downloads, selected)
