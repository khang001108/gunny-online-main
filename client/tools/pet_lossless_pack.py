"""Lossless mobile pet repack. Original PNGs and frame indexes are never changed.

Deduplicate exact RGBA tiles across ALL actions of a movie, pack equal-height
shelves, and keep every original timeline entry/offset. Both densities share
coordinates; a tile is shared only when its pixels match at BOTH densities.
Called by build.py before compilation/packaging; does not build installers.
"""
from pathlib import Path
import hashlib
import io
import json
import re
import struct
from PIL import Image

VERSION = 1
PAGE = 256


def read_frames(path):
    text = path.read_text(encoding='utf-8')
    literal = re.search(r'FRAMES\s*=\s*(\{.*\});', text, re.S).group(1)
    return json.loads(literal.replace('{', '[').replace('}', ']'))


def locations(sizes):
    """Deterministic shelf packing, with no resampling or frame dropping."""
    result = [None] * len(sizes)
    shelves = []
    pages = 0
    for tile in sorted(range(len(sizes)), key=lambda i: (-sizes[i][1], -sizes[i][0], i)):
        w, h = sizes[tile]
        if not 0 < w <= PAGE or not 0 < h <= PAGE:
            raise ValueError('Pet tile exceeds bounded atlas')
        chosen = None
        for shelf in shelves:
            if shelf[3] >= h and shelf[2] + w <= PAGE:
                chosen = shelf
                break
        if chosen is None:
            page = pages - 1
            y = max((s[1] + s[3] + 1 for s in shelves if s[0] == page), default=0)
            if page < 0 or y + h > PAGE:
                page = pages
                pages += 1
                y = 0
            chosen = [page, y, 0, h]
            shelves.append(chosen)
        result[tile] = (chosen[0], chosen[2], chosen[1])
        chosen[2] += w + 1
    return result, pages


def encode(actions):
    out = io.BytesIO()
    out.write(struct.pack('>IH', 0x50505431, len(actions)))
    for frames in actions:
        unique = list(dict.fromkeys(tuple(f) for f in frames))
        index = {r: i for i, r in enumerate(unique)}
        if len(unique) > 65535 or len(frames) > 65535:
            raise ValueError('Pet timeline exceeds format limits')
        out.write(struct.pack('>HH', len(unique), len(frames)))
        for r in unique:
            out.write(struct.pack('>7h', *r))
        for r in frames:
            out.write(struct.pack('>H', index[tuple(r)]))
    return out.getvalue()


def used_actions(client):
    """All explicit skill actions plus the three UI/battle entry actions.

    Use the global skill set conservatively, so shared/evolved movies and older
    owned pets cannot lose an action just because one family's tree changed.
    """
    catalog = json.loads((client/'source-assets/pets/full/catalog.json').read_text(encoding='utf-8'))
    named = {row.get('Action', '').strip() for row in catalog['skills']} - {''}
    compiled = (client/'src/PetFullCatalog.java').read_text(encoding='utf-8')
    literal = re.search(r'\bACTION=(\{.*?\});', compiled, re.S).group(1)
    named.update(json.loads(literal.replace('{', '[').replace('}', ']')))
    source = (client/'src/PetFullMovieData.java').read_text(encoding='utf-8')
    literal = re.search(r'ACTIONS=(\{.*?\});', source, re.S).group(1)
    names = json.loads(literal.replace('{', '[').replace('}', ']'))
    return [{a for a, name in enumerate(row) if a < 3 or name in named} for row in names]


def used_movies(client):
    # The four classic base forms use petani-* / PetAnimationData instead.
    # Fail open if that routing changes: keep all movies until reviewed again.
    route = re.sub(r'\s+', '', (client/'src/PetAnimation.java').read_text(encoding='utf-8'))
    if 'returnpet>=4||level>=40;' not in route:
        return set(range(65))
    catalog = (client/'src/PetFullCatalog.java').read_text(encoding='utf-8')
    literal = re.search(r'\bMOVIES=(\{.*?\});', catalog, re.S).group(1)
    movies = json.loads(literal.replace('{', '[').replace('}', ']'))
    return {int(name[3:])-1 for species, forms in enumerate(movies)
            for form, name in enumerate(forms) if species >= 4 or form >= 1}


def pack_movie(client, movie, used=None):
    source = read_frames(client / 'src' / ('PetMovie%d.java' % movie))
    tiles, tile_ids, sequence = [], {}, []
    old_pages = {(scale,a,r[0]) for a,frames in enumerate(source) for r in frames for scale in (1,2)}
    for action, frames in enumerate(source):
        if used is not None and action not in used:
            sequence.append([])
            continue
        cache = {}
        refs = []
        for page, x, y, w, h, dx, dy in frames:
            pair = []
            for scale in (1, 2):
                key = (scale, page)
                if key not in cache:
                    path = client / ('assets%d' % scale) / ('petfull-pet%03d-%d-%d.png' % (movie+1, action, page))
                    with Image.open(path) as image:
                        cache[key] = image.convert('RGBA')
                    old_pages.add((scale, action, page))
                pair.append(cache[key].crop((x*scale, y*scale, (x+w)*scale, (y+h)*scale)))
            digest = hashlib.sha256(struct.pack('>HH', w, h) + pair[0].tobytes() + pair[1].tobytes()).digest()
            tile = tile_ids.get(digest)
            if tile is None:
                tile = len(tiles)
                tile_ids[digest] = tile
                tiles.append(pair)
            refs.append((tile, dx, dy))
        sequence.append(refs)
    coords, pages = locations([pair[0].size for pair in tiles])
    actions = []
    for refs in sequence:
        actions.append([[*coords[tile], *tiles[tile][0].size, dx, dy] for tile, dx, dy in refs])
    # Verify the repack against the exact cropped input pixels before publishing.
    outputs = []
    for scale in (1, 2):
        atlases = [Image.new('RGBA', (PAGE*scale, PAGE*scale)) for _ in range(pages)]
        for tile, pair in enumerate(tiles):
            page, x, y = coords[tile]
            # paste preserves hidden RGB under alpha=0 as well as visible RGBA.
            atlases[page].paste(pair[scale-1], (x*scale, y*scale))
        for tile, pair in enumerate(tiles):
            page, x, y = coords[tile]
            w, h = pair[scale-1].size
            if atlases[page].crop((x*scale, y*scale, x*scale+w, y*scale+h)).tobytes() != pair[scale-1].tobytes():
                raise ValueError('Lossless pet pixel verification failed')
        directory = client / ('assets%d' % scale)
        for page, image in enumerate(atlases):
            name = 'petpacked-pet%03d-%d.png' % (movie+1, page)
            # Remove unused right/bottom atlas padding, retaining every indexed tile.
            right=max((x+tiles[tile][0].width for tile,(p,x,y) in enumerate(coords) if p==page),default=1)
            bottom=max((y+tiles[tile][0].height for tile,(p,x,y) in enumerate(coords) if p==page),default=1)
            image=image.crop((0,0,right*scale,bottom*scale))
            raw=io.BytesIO();image.save(raw,format='PNG',optimize=True)
            best=raw.getvalue()
            # A palette is safe only when the decoded RGBA pixels are exactly equal.
            if image.getcolors(256) is not None:
                candidate=io.BytesIO();image.quantize(colors=256,method=Image.Quantize.FASTOCTREE,dither=Image.Dither.NONE).save(candidate,format='PNG',optimize=True)
                if len(candidate.getvalue())<len(best):
                    with Image.open(io.BytesIO(candidate.getvalue())) as check:
                        if check.convert('RGBA').tobytes()==image.tobytes():best=candidate.getvalue()
            (directory / name).write_bytes(best)
            outputs.append(name)
        name = 'petpacked-pet%03d.dat' % (movie+1)
        (directory / name).write_bytes(encode(actions))
        outputs.append(name)
    return dict(movie=movie, frames=sum(map(len, sequence)), source_frames=sum(map(len, source)),
                omitted_actions=[a for a in range(len(source)) if used is not None and a not in used], unique_tiles=len(tiles),
                original_pages=len(old_pages)//2, pages=pages, files=sorted(set(outputs)))


def prepare(client):
    client = Path(client)
    stamp = client / 'build/pet-lossless-pack.json'
    # Content of the source indexes plus PNG stat metadata invalidates the cache.
    inputs = hashlib.sha256(Path(__file__).read_bytes())
    inputs.update((client/'source-assets/pets/full/catalog.json').read_bytes())
    inputs.update((client/'src/PetFullMovieData.java').read_bytes())
    inputs.update((client/'src/PetFullCatalog.java').read_bytes())
    inputs.update((client/'src/PetAnimation.java').read_bytes())
    for p in sorted((client/'src').glob('PetMovie[0-9]*.java')):
        inputs.update(p.name.encode()); inputs.update(p.read_bytes())
    for scale in (1, 2):
        for p in sorted((client/('assets%d' % scale)).glob('petfull-pet*.png')):
            st = p.stat(); inputs.update(('%d/%s/%d/%d' % (scale,p.name,st.st_size,st.st_mtime_ns)).encode())
    signature = inputs.hexdigest()
    old = json.loads(stamp.read_text()) if stamp.exists() else None
    if old and old.get('signature') == signature and all((client/('assets%d'%scale)/n).exists() for n in old['files'] for scale in (1,2)):
        return set(old['files'])
    results = []; reachable = used_actions(client); movies = used_movies(client)
    for movie in range(65):
        if movie not in movies:
            source = read_frames(client/'src'/('PetMovie%d.java'%movie))
            result = dict(movie=movie,frames=0,source_frames=sum(map(len,source)),
                          omitted_actions=list(range(len(source))),unique_tiles=0,
                          original_pages=len({(a,r[0]) for a,frames in enumerate(source) for r in frames}),
                          pages=0,files=[],classic_base_routed=True)
            results.append(result)
            print('Pet lossless %d/65: unused full export omitted; classic game animation retained' % (movie+1), flush=True)
            continue
        result = pack_movie(client, movie, reachable[movie]);results.append(result)
        print('Pet lossless %d/65: %d -> %d pages; %d used frames preserved; %d unused actions omitted' % (movie+1,result['original_pages'],result['pages'],result['frames'],len(result['omitted_actions'])), flush=True)
    report = dict(version=VERSION,signature=signature,movies=results,files=sorted({n for r in results for n in r['files']}))
    stamp.parent.mkdir(parents=True,exist_ok=True)
    stamp.write_text(json.dumps(report,indent=2),encoding='utf-8')
    return set(report['files'])


def omitted(name, keep):
    return bool(re.fullmatch(r'petfull-pet\d+-\d+-\d+\.png', name)) or name.startswith('petpacked-') and name not in keep


if __name__ == '__main__':
    prepare(Path(__file__).resolve().parents[1])
