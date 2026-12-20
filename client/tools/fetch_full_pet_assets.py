"""Retain complete PC pet provenance; no substitutions for missing originals."""
import concurrent.futures
import hashlib
import json
from pathlib import Path
import urllib.request
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'source-assets/pets/full'
REF = ROOT / 'source-assets/pets/reference'
ORIGIN = 'https://gunny.vcdn.vn/'


def fetch(path):
    dest = OUT / path
    failure = ''
    for actual in dict.fromkeys((path, path.lower())):
        try:
            data = dest.read_bytes() if dest.is_file() else urllib.request.urlopen(ORIGIN + actual, timeout=25).read(16 * 1024 * 1024)
            valid = data.startswith(b'\x89PNG') if path.endswith('.png') else data[:3] in (b'FWS', b'CWS', b'ZWS')
            if not valid:
                raise ValueError('Unexpected source resource format')
            dest.parent.mkdir(parents=True, exist_ok=True)
            dest.write_bytes(data)
            return dict(path=path, url=ORIGIN + actual, bytes=len(data), sha256=hashlib.sha256(data).hexdigest(), ok=True)
        except Exception as error:
            failure = str(error)
    return dict(path=path, ok=False, error=failure)


def main():
    pets = [n.attrib for n in ET.parse(REF / 'pettemplateinfo.xml').iter('item')]
    rules = [n.attrib for n in ET.parse(REF / 'petskilltemplateinfo.xml').iter('item')]
    ids = {int(r['SkillID']) for r in rules}
    skills = [n.attrib for n in ET.parse(REF / 'petskillinfo.xml').iter('item') if int(n.get('ID', 0)) in ids]
    paths = {'image/gameasset/' + p['GameAssetUrl'] + '.swf' for p in pets}
    paths.update('image/petskill/' + s['Pic'] + '/icon.png' for s in skills)
    paths.update('image/skilleffect/' + s['EffectPic'] + '.swf' for s in skills if s.get('EffectPic'))
    # Source forms use icon1/2/3 for level 1/40/50, distinct from battle SWFs.
    paths.update('image/pet/' + p['Pic'] + '/icon' + str(form) + '.png' for p in pets for form in (1, 2, 3))
    OUT.mkdir(parents=True, exist_ok=True)
    with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
        files = list(pool.map(fetch, sorted(paths)))
    manifest = dict(origin=ORIGIN, pets=pets, rules=rules, skills=skills, files=files)
    (OUT / 'manifest.json').write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding='utf-8')
    print('Original pet assets:', sum(f['ok'] for f in files), '/', len(files), flush=True)
    for f in files:
        if not f['ok']:
            print(f['path'], f['error'], flush=True)


if __name__ == '__main__':
    main()
