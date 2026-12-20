"""Give silent PC pet movies distinct source-SFX cues without duplicating PAK audio.

These are explicit mobile assignments, not claims of embedded PC pet voices.
The 24 movies with original audio and the four classic cues remain untouched.
"""
import hashlib
import json
from pathlib import Path
import re
import wave

ROOT = Path(__file__).resolve().parents[1]
# species, own cue, existing source Sound ID (weapon-impact namespace)
ASSIGNMENTS = [
    (4,624,102),(5,625,101),(6,626,95),(7,627,100),(8,628,98),
    (9,629,104),(10,630,106),(11,631,105),(12,632,109),(13,633,99),
    (14,634,122),(15,635,107),(16,636,94),(17,637,91),(20,638,89),
    (23,639,88),(24,640,87),(25,641,93),(26,642,152),
]


def apply():
    path = ROOT/'src/PetFullSounds.java'
    text = path.read_text(encoding='utf-8')
    events = json.loads(re.search(r'EVENTS=(\{[^;]+\});', text)[1].replace('{','[').replace('}',']'))
    timing = (ROOT/'src/PetFullTimings.java').read_text(encoding='utf-8')
    movies = json.loads(re.search(r'MOVIES=(\{[^;]+\});', timing)[1].replace('{','[').replace('}',']'))
    catalog = json.loads((ROOT/'source-assets/pets/full/catalog.json').read_text(encoding='utf-8'))
    rows, durations, sources = [], {}, []
    for species, cue, sound in ASSIGNMENTS:
        source = ROOT/'assets2'/('wfx-%03d.dat' % sound)
        with wave.open(str(source),'rb') as audio:
            ms = (audio.getnframes()*1000+audio.getframerate()-1)//audio.getframerate()
        if (ROOT/'assets1'/source.name).read_bytes()!=source.read_bytes():
            raise ValueError('Handset audio densities disagree: '+source.name)
        for movie in movies[species]:
            if events[movie] and events[movie]<624:
                raise ValueError('Would replace an original embedded sample')
            events[movie]=cue
        sources.append(400+sound);durations[cue]=ms
        rows.append(dict(species=species,name=catalog['families'][species]['forms'][0]['Name'],
                         event=cue,movies=movies[species],source=source.name,
                         source_symbol='Sound%03d'%sound,milliseconds=ms,
                         sha256=hashlib.sha256(source.read_bytes()).hexdigest(),
                         assignment='mobile source-SFX selection; not an embedded PC pet voice'))
    text=re.sub(r'EVENTS=\{[^;]+\};','EVENTS={'+','.join(map(str,events))+'};',text)
    text=re.sub(r' static final int\[\] SOURCE=\{[^;]+\};\n?', '', text)
    text=re.sub(r' static int source\(int event\)\{[^\n]+\}\n?', '', text)
    marker=' static int event(int species,int level)'
    fields=' static final int[] SOURCE={'+','.join(map(str,sources))+'};\n'
    fields+=' static int source(int event){return event>=624&&event<=642?SOURCE[event-624]:event;}\n'
    text=text.replace(marker,fields+marker,1)
    text=re.sub(r'case (62[4-9]|63[0-9]|64[0-2]):return \d+;', '', text)
    cases=''.join('case %d:return %d;'%(cue,ms) for cue,ms in sorted(durations.items()))
    text=text.replace('default:return 200;',cases+'default:return 200;')
    text=re.sub(r'/\*\*[^\n]*\*/', '/** Original embedded audio plus explicit per-pet source-SFX assignments for silent movies. */',text,count=1)
    path.write_text(text,encoding='utf-8')
    manifest=ROOT/'source-assets/pets/full/attack-sound-links.json'
    manifest.write_text(json.dumps(dict(original_movies_preserved=24,assigned_families=rows,
                                       duplicate_audio_bytes_added=0),ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print('Pet attack audio: 19 distinct cues; 41 silent movies assigned; original 24 preserved; no extra audio bytes')


if __name__=='__main__':
    apply()
