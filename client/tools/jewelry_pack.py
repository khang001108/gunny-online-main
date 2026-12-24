"""Keep every +0..+15 icon required by the compact basic jewelry shop.
The complete catalog and original images stay in source for old accounts.
"""
from pathlib import Path
import json
import re


def kept_icons(client):
    client = Path(client)
    catalog = (client / 'src/JewelryCatalog.java').read_text(encoding='utf-8')
    shop = (client / 'src/JewelryShop.java').read_text(encoding='utf-8')
    ids = [int(n) for n in re.search(r'\bIDS=\{([^}]+)\}', catalog).group(1).split(',')]
    basic = [int(n) for n in re.search(r'\bIDS=\{([^}]+)\}', shop).group(1).split(',')]
    matrix = re.search(r'\bICON=(\{\{.*?\}\});', catalog, re.S).group(1)
    icons = json.loads(matrix.replace('{', '[').replace('}', ']'))
    keep = set()
    for template in basic:
        keep.update(icons[ids.index(template)])
    return keep


def omitted(name, keep):
    match = re.fullmatch(r'jewelry-(\d+)\.png', name)
    return match is not None and int(match.group(1)) not in keep
