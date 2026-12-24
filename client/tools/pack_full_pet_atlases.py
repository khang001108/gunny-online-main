"""Pack original labelled timelines into bounded, per-movie mobile atlases."""
import json
import math
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
EXPORT = ROOT / 'build/full-pet-export'
ACTIONS = [('stand', 'standA'), ('walk', 'walkA'), ('attack1', 'shoot', 'attackA', 'attack'),
           ('bornB', 'born', 'inA'), ('beatA', 'beat'), ('outC', 'out'), ('hunger',)]


def ar(value):
    return '{' + ','.join(ar(v) if isinstance(v, list) else str(v) for v in value) + '}'


def pack(movie, info, size):
    folder = next((EXPORT / movie).glob('*_' + info['symbol']))
    labels = info['labels']
    spans = {r['name'].strip(): (r['frame'], labels[i+1]['frame'] if i+1 < len(labels) else info['count']+1)
             for i, r in enumerate(labels)}
    default = 'stand' if 'stand' in spans else 'standA'
    start = spans[default][0]
    body = Image.open(folder / (str(start) + '.png')).convert('RGBA')
    box = body.getbbox()
    if not box:
        raise ValueError(('Empty source stand', movie))
    bounds_file = EXPORT / movie / 'frame-bounds.json'
    if bounds_file.is_file():
        bounds = json.loads(bounds_file.read_text())
    else:
        bounds = {}
        for f in range(1, info['count']+1):
            with Image.open(folder/(str(f)+'.png')) as image:
                bounds[str(f)] = image.convert('RGBA').getbbox()
        bounds_file.write_text(json.dumps(bounds))
    largest = max(max(b[2]-b[0], b[3]-b[1]) for b in bounds.values() if b)
    factor = min(size / (box[3] - box[1]), 255 / largest)
    anchor = ((box[0]+box[2])/2, box[3])
    result, duration, sample = [], [], 0
    actions = list(ACTIONS)
    selected = {next((n for n in a if n in spans), default) for a in actions}
    actions.extend((name,) for name in spans if name not in selected)
    names = []
    for action, aliases in enumerate(actions):
        label = next((label for label in aliases if label in spans), default)
        names.append(label)
        first, end = spans[label]
        duration.append(math.ceil((end-first)*1000/info['fps']))
        if action == 2:
            sounds = [s for s in info['sounds'] if first <= s['frame'] < end]
            if sounds:
                sample = sounds[0]['id']
        frames = []
        for scale in (1, 2):
            side = 256 * scale
            atlas = Image.new('RGBA', (side, side))
            page, x, y, row = 0, 0, 0, 0
            records = []
            def save():
                atlas.save(ROOT/f'assets{scale}'/f'petfull-{movie}-{action}-{page}.png', optimize=True)
            for f in range(first, end):
                im = Image.open(folder / (str(f)+'.png')).convert('RGBA')
                box = im.getbbox()
                if box:
                    w = max(1, round((box[2]-box[0])*factor))
                    h = max(1, round((box[3]-box[1])*factor))
                    dx, dy = round((box[0]-anchor[0])*factor), round((box[1]-anchor[1])*factor)
                    tile = im.crop(box).resize((w*scale,h*scale), Image.Resampling.LANCZOS)
                else:
                    w = h = 1; dx = dy = 0
                    tile = Image.new('RGBA', (scale, scale))
                if w > 256 or h > 256:
                    raise ValueError(('Source frame exceeds bounded atlas', movie, action, f, w, h))
                if x + w*scale > side:
                    x, y, row = 0, y+row+scale, 0
                if y + h*scale > side:
                    save(); page += 1; x = y = row = 0
                    atlas = Image.new('RGBA', (side, side))
                atlas.alpha_composite(tile, (x,y))
                records.append([page,x//scale,y//scale,w,h,dx,dy])
                x += (w+1)*scale; row = max(row,h*scale)
            save()
            if scale == 1:
                frames = records
            elif frames != records:
                raise ValueError('Atlas densities must share coordinates')
        result.append(frames)
    return result, duration, sample, names


def main():
    infos = json.loads((EXPORT / 'timelines.json').read_text())
    catalog = json.loads((ROOT/'source-assets/pets/full/catalog.json').read_text(encoding='utf-8'))
    sizes = {}
    for f in catalog['families']:
        for i,p in enumerate(f['forms']):
            sizes[p['GameAssetUrl']] = max(sizes.get(p['GameAssetUrl'],0),26+6*i)
    for movie in ("pet028","pet029","pet030","pet062","pet065"):
        sizes[movie] = max(sizes[movie], 52)
    durations, samples, actions = [], [], []
    for i, info in enumerate(infos):
        movie = info['movie']
        frames, length, sample, names = pack(movie, info, sizes[movie])
        durations.append(length); samples.append(sample); actions.append(names)
        text = '/** Original '+movie+' frames, loaded only when this movie is used. */\nfinal class PetMovie'+str(i)+' {\n static final int[][][] FRAMES='+ar(frames)+';\n}\n'
        (ROOT/'src'/('PetMovie'+str(i)+'.java')).write_text(text)
        print('Packed',movie,sum(map(len,frames)),'original frames',flush=True)
    lines=['/** Lazy source animation lookup; no eager decoding of all pets. */','final class PetFullMovieData {',
           ' static final int[][] DURATION='+ar(durations)+';',
           ' static final String[][] ACTIONS='+json.dumps(actions).replace('[','{').replace(']','}')+';',
           ' static int[][] frames(int movie,int action){int[][] packed=PetPackedData.frames(movie,action);if(packed!=null)return packed;switch(movie){']
    for i in range(len(infos)):
        lines.append(' case '+str(i)+':return PetMovie'+str(i)+'.FRAMES[action];')
    lines+=[' default:return null;}}','}']
    (ROOT/'src/PetFullMovieData.java').write_text('\n'.join(lines)+'\n')
    print('PASS all original pet atlases',len(infos),flush=True)


if __name__ == '__main__':
    main()
