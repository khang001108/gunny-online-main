import importlib.util
import json
from pathlib import Path
import struct
import tempfile
import unittest
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location('pet_lossless_pack', ROOT/'tools/pet_lossless_pack.py')
pack = importlib.util.module_from_spec(spec)
spec.loader.exec_module(pack)


class PetPackTest(unittest.TestCase):
    def test_shared_frames_preserve_both_densities_offsets_and_timeline(self):
        with tempfile.TemporaryDirectory(dir=ROOT/'build') as folder:
            root = Path(folder)
            (root/'src').mkdir()
            original = [[[0, 0, 0, 12, 8, -6, -8], [0, 0, 0, 12, 8, -5, -8]],
                        [[0, 0, 0, 12, 8, -6, -8], [0, 12, 0, 12, 8, -6, -8]]]
            literal = json.dumps(original).replace('[', '{').replace(']', '}')
            (root/'src/PetMovie0.java').write_text('class PetMovie0 { static final int[][][] FRAMES='+literal+'; }')
            for scale in (1, 2):
                out = root/('assets%d'%scale);out.mkdir()
                for action in (0, 1):
                    image = Image.new('RGBA', (256*scale,256*scale))
                    image.paste((255,10,80,180), (0,0,12*scale,8*scale))
                    # This tile differs ONLY at density 2: it must not be merged.
                    image.paste((255,10,80,180 if scale==1 else 181), (12*scale,0,24*scale,8*scale))
                    image.save(out/('petfull-pet001-%d-0.png'%action))
            report = pack.pack_movie(root, 0)
            self.assertEqual(report['frames'], 4)
            self.assertEqual(report['unique_tiles'], 2)
            self.assertEqual(report['pages'], 1)
            blob = (root/'assets1/petpacked-pet001.dat').read_bytes()
            self.assertEqual(blob, (root/'assets2/petpacked-pet001.dat').read_bytes())
            magic, actions = struct.unpack_from('>IH',blob);self.assertEqual(magic,0x50505431)
            self.assertEqual(actions,2);offset=6;decoded=[]
            for action in range(actions):
                count, length=struct.unpack_from('>HH',blob,offset);offset+=4
                rows=[]
                for _ in range(count):rows.append(struct.unpack_from('>7h',blob,offset));offset+=14
                frames=[]
                for _ in range(length):frames.append(rows[struct.unpack_from('>H',blob,offset)[0]]);offset+=2
                decoded.append(frames)
                self.assertEqual(len(frames),len(original[action]))
                for old,new in zip(original[action],frames):
                    self.assertEqual(old[3:],list(new[3:]))
                    for scale in (1,2):
                        with Image.open(root/('assets%d'%scale)/('petfull-pet001-%d-0.png'%action)) as image:
                            before=image.crop((old[1]*scale,old[2]*scale,(old[1]+old[3])*scale,(old[2]+old[4])*scale))
                        with Image.open(root/('assets%d'%scale)/('petpacked-pet001-%d.png'%new[0])) as image:
                            after=image.crop((new[1]*scale,new[2]*scale,(new[1]+new[3])*scale,(new[2]+new[4])*scale))
                        self.assertEqual(before.tobytes(),after.tobytes())
            self.assertEqual(offset,len(blob))
            self.assertEqual(decoded[0][0][:5],decoded[1][0][:5])
            self.assertNotEqual(decoded[1][0][:5],decoded[1][1][:5])
            self.assertTrue(pack.omitted('petfull-pet001-0-0.png',set(report['files'])))
            self.assertFalse(pack.omitted('petfull-fx-1.png',set(report['files'])))
            pruned=pack.pack_movie(root,0,{0})
            self.assertEqual(pruned['omitted_actions'],[1])
            self.assertEqual(pruned['frames'],2)
            self.assertEqual(pruned['source_frames'],4)
            blob=(root/'assets1/petpacked-pet001.dat').read_bytes()
            count,length=struct.unpack_from('>HH',blob,6)
            offset=10+count*14+length*2
            self.assertEqual(struct.unpack_from('>HH',blob,offset),(0,0))

    def test_no_source_skill_action_is_pruned(self):
        catalog=json.loads((ROOT/'source-assets/pets/full/catalog.json').read_text(encoding='utf-8'))
        named={s.get('Action','').strip() for s in catalog['skills']} - {''}
        import re
        text=(ROOT/'src/PetFullMovieData.java').read_text(encoding='utf-8')
        rows=json.loads(re.search(r'ACTIONS=(\{.*?\});',text,re.S).group(1).replace('{','[').replace('}',']'))
        reachable=pack.used_actions(ROOT)
        for names,keep in zip(rows,reachable):
            self.assertTrue({0,1,2}.issubset(keep))
            for index,name in enumerate(names):
                if name in named:self.assertIn(index,keep)

    def test_every_extended_pet_form_keeps_its_movie(self):
        import re
        text=(ROOT/'src/PetFullCatalog.java').read_text(encoding='utf-8')
        forms=json.loads(re.search(r'MOVIES=(\{.*?\});',text,re.S).group(1).replace('{','[').replace('}',']'))
        kept=pack.used_movies(ROOT)
        for species,row in enumerate(forms):
            for form,name in enumerate(row):
                if species>=4 or form>=1:self.assertIn(int(name[3:])-1,kept)
        self.assertEqual(set(range(65))-kept,{0,6,12,18})


if __name__ == '__main__':unittest.main()
