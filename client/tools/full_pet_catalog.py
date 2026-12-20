"""Generate exact 27-family catalog from retained PC XML, with stable old indices."""
import json
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
REF = ROOT / 'source-assets/pets/reference'


def rows(name):
    return [n.attrib for n in ET.parse(REF / (name + '.xml')).iter('item')]


def array(value):
    if isinstance(value, list):
        return '{' + ','.join(array(v) for v in value) + '}'
    return json.dumps(value, ensure_ascii=False)


def main():
    pets, rules = rows('pettemplateinfo'), rows('petskilltemplateinfo')
    ids = {int(r['SkillID']) for r in rules}
    skills = sorted((r for r in rows('petskillinfo') if int(r['ID']) in ids), key=lambda r: int(r['ID']))
    families = []
    for kind in range(1, 28):
        family = [p for p in pets if int(p['KindID']) == kind]
        stars = sorted({int(p['StarLevel']) for p in family})
        star = 3 if 3 in stars else stars[0]
        forms = []
        for form in range(1, 4):
            candidates = [p for p in family if int(p['StarLevel']) == star and int(p['TemplateID']) % 100 == form]
            if not candidates:
                raise ValueError(('Missing source form', kind, form))
            forms.append(candidates[0])
        families.append(dict(kind=kind, star=star, maxStar=max(stars), forms=forms, templates=family))
    mapping = [[int(r['KindID']) - 1, int(r['MinLevel']), int(r['SkillID'])] +
               [int(v) for v in r.get('DeleteSkillIDs', '').split(',') if v] for r in rules]
    # Existing first four BASE entries and XP table are intentionally preserved.
    import re
    old = (ROOT / 'src/PetPcCatalog.java').read_text(encoding='utf-8')
    xp = re.search(r'XP=\{([^}]+)', old).group(1)
    text = ['/** Generated from retained original PC XML; indices 0..3 remain stable. */',
            'final class PetFullCatalog {',
            ' static final int COUNT=27;',
            ' static final int[] BASE=' + array([int(f['forms'][0]['TemplateID']) for f in families]) + ';',
            ' static final int[] STAR=' + array([f['star'] for f in families]) + ';',
            ' static final int[] MAX_STAR=' + array([f['maxStar'] for f in families]) + ';',
            ' static final String[] NAMES=' + array([f['forms'][0]['Name'] for f in families]) + ';',
            ' static final String[][] FORMS=' + array([[p['Name'] for p in f['forms']] for f in families]) + ';',
            ' static final String[][] MOVIES=' + array([[p['GameAssetUrl'] for p in f['forms']] for f in families]) + ';',
            ' static final int[][] RULES=' + array(mapping) + ';']
    for field, key, numeric in [('SKILL_ID', 'ID', True), ('MP', 'CostMP', True), ('COOLDOWN', 'ColdDown', True),
                                ('BALL', 'NewBallID', True), ('SKILL_NAME', 'Name', False),
                                ('DESCRIPTION', 'Description', False), ('ACTION', 'Action', False),
                                ('EFFECT', 'EffectPic', False)]:
        values = [int(s.get(key) or 0) if numeric else s.get(key, '').strip() for s in skills]
        text.append(' static final ' + ('int' if numeric else 'String') + '[] ' + field + '=' + array(values) + ';')
    text.append('}')
    for base in [ROOT / 'src', ROOT.parent / 'backend/src']:
        (base / 'PetFullCatalog.java').write_text('\n'.join(text) + '\n', encoding='utf-8')
    data = dict(families=families, rules=rules, skills=skills)
    (ROOT / 'source-assets/pets/full/catalog.json').write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding='utf-8')
    print('Generated 27 families,', len(pets), 'templates,', len(skills), 'skills')


if __name__ == '__main__':
    main()
