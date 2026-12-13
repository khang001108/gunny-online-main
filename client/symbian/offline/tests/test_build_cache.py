"""Host-only regression: cache hits, input changes, missing/corrupt output."""
import hashlib
import io
import json
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch
import zipfile

sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from build_cache import cache_matches, tree_hashes, write_json, write_text, outputs_match, output_hashes
from build_offline import assets, stage, compiler_signature, configure_project
from indexed_pak import ensure, verify

class BuildCacheTest(unittest.TestCase):
    def test_qmake_cache_cpp_edits_and_corrupt_makefile(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d);sdk=root/'sdk';(sdk/'bin').mkdir(parents=True);qmake=sdk/'bin/qmake.exe';qmake.write_bytes(b'qmake-test')
            work=root/'work';work.mkdir();(work/'GunnyOffline.pro').write_text('SOURCES += host.cpp\n');(work/'app-icon.svg').write_text('<svg/>')
            (work/'host.cpp').write_text('old source');(work/'host.h').write_text('class Host { Q_OBJECT };')
            def generate(*args,**kwargs):(work/'Makefile').write_text('generated make rules')
            with patch('build_offline.subprocess.run',side_effect=generate) as run:
                configure_project(work,qmake,False,'e6');self.assertEqual(1,run.call_count)
                configure_project(work,qmake,False,'e6');self.assertEqual(1,run.call_count)
                (work/'host.cpp').write_text('changed source')
                configure_project(work,qmake,False,'e6');self.assertEqual(1,run.call_count)
                (work/'Makefile').write_text('corrupt rules')
                configure_project(work,qmake,False,'e6');self.assertEqual(2,run.call_count)
                (work/'GunnyOffline.pro').write_text('SOURCES += host.cpp new.cpp\n')
                configure_project(work,qmake,False,'e6');self.assertEqual(3,run.call_count)
                configure_project(work,qmake,False,'e6',True);self.assertEqual(4,run.call_count)

    def test_signed_package_cache_detects_corruption_and_key_change(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d);out=root/'game.sisx';stamp=root/'cache.json';out.write_bytes(b'verified payload')
            inputs={'key':'signing-key-a','pak':'original','compiler':'a'}
            write_json(stamp,{'inputs':inputs,'outputs':output_hashes([out])})
            self.assertTrue(outputs_match(stamp,inputs,[out]))
            self.assertFalse(outputs_match(stamp,dict(inputs,key='signing-key-b'),[out]))
            out.write_bytes(b'corrupt payload!');self.assertFalse(outputs_match(stamp,inputs,[out]))
            out.unlink();self.assertFalse(outputs_match(stamp,inputs,[out]))

    def test_native_only_edit_keeps_aot_compilation(self):
        project='TARGET = Gunny\nCONFIG += release\nDEFINES += WIDTH=320\nSOURCES += host.cpp\nHEADERS += host.h\nLIBS += -leuser\n'
        self.assertEqual(compiler_signature(project),compiler_signature(project+'SOURCES += symbian_tcp.cpp\nLIBS += -lesock\n'))
        self.assertNotEqual(compiler_signature(project),compiler_signature(project.replace('WIDTH=320','WIDTH=640')))
        self.assertNotEqual(compiler_signature(project),compiler_signature(project+'QMAKE_CFLAGS += -O3\n'))

    def test_aot_output_and_input_identity(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d);out=root/'generated';out.mkdir();file=out/'Main.c';stamp=root/'cache.json'
            self.assertTrue(write_text(file,'one'))
            before=file.stat().st_mtime_ns
            self.assertFalse(write_text(file,'one'));self.assertEqual(before,file.stat().st_mtime_ns)
            inputs={'device':'e72','source':'abc'}
            write_json(stamp,{'inputs':inputs,'outputs':tree_hashes(out)})
            self.assertTrue(cache_matches(stamp,inputs,out))
            self.assertFalse(cache_matches(stamp,{'device':'e6','source':'abc'},out))
            write_text(file,'corrupt');self.assertFalse(cache_matches(stamp,inputs,out))
            file.unlink();self.assertFalse(cache_matches(stamp,inputs,out))
            stamp.write_text('invalid');self.assertFalse(cache_matches(stamp,inputs,out))

    def test_asset_and_pak_cache(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d);seed=root/'e72.zip';dest=root/'assets';pak=root/'game.pak'
            def make_seed(data):
                jar=io.BytesIO()
                with zipfile.ZipFile(jar,'w') as z:
                    z.writestr('screen.dat',b'\x01');z.writestr('icon.png',data);z.writestr('Game.class',b'ignored')
                with zipfile.ZipFile(seed,'w') as z:z.writestr('Game.jar',jar.getvalue())
            make_seed(b'old');assets(seed,dest,'e72');first=ensure(dest,pak)
            self.assertEqual(2,verify(pak,dest));before=pak.stat().st_mtime_ns;icon=dest/'icon.png';icon_time=icon.stat().st_mtime_ns
            assets(seed,dest,'e72');self.assertEqual(icon_time,icon.stat().st_mtime_ns)
            self.assertEqual(first,ensure(dest,pak));self.assertEqual(before,pak.stat().st_mtime_ns)
            icon.write_bytes(b'corrupt');assets(seed,dest,'e72');self.assertEqual(b'old',icon.read_bytes())
            pak.write_bytes(b'corrupt');self.assertEqual(first,ensure(dest,pak));self.assertEqual(2,verify(pak,dest))
            make_seed(b'new');assets(seed,dest,'e72');second=ensure(dest,pak)
            self.assertNotEqual(first['sha256'],second['sha256']);self.assertEqual(b'new',icon.read_bytes())
            self.assertEqual(second,ensure(dest,pak,force=True));self.assertEqual(2,verify(pak,dest))
            with self.assertRaises(ValueError):assets(seed,dest,'e6')

    def test_stage_unchanged_and_removed_source(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d);out=stage(root,'e72');file=out/'NativeUi.java';before=file.stat().st_mtime_ns
            stale=out/'Deleted.java';stale.write_text('stale')
            stage(root,'e72');self.assertEqual(before,file.stat().st_mtime_ns);self.assertFalse(stale.exists())
            platform=out/'nativegunny/Platform.java';self.assertIn('WIDTH=320',platform.read_text())
            stage(root,'e6');self.assertIn('WIDTH=640',platform.read_text())

if __name__=='__main__':unittest.main()
