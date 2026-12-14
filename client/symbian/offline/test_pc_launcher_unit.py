import hashlib
import json
from pathlib import Path
import tempfile
import unittest
import zipfile
import pc_test_launcher as launch
from indexed_pak import build


class TestLauncher(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory(); self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        self.repo = self.root/'new repo'; self.workspace = self.root/'sdk'
        (self.repo/'client/src').mkdir(parents=True)
        (self.repo/'client/src/GameRelease.java').touch()
        scripts=self.repo/'client/symbian/offline';scripts.mkdir(parents=True)
        (scripts/'Build-Offline.ps1').write_text('DesktopWorkRoot');(scripts/'Test-PC.ps1').write_text('GameExe')
        self.seed=self.root/'e72.jar'
        with zipfile.ZipFile(self.seed,'w') as z:z.writestr('screen.dat',b'\x01')

    def make_pair(self,device='e72',screen=None):
        exe,pak=launch.paths(self.repo,self.workspace,device);exe.parent.mkdir(parents=True,exist_ok=True)
        data=bytearray(128);data[:2]=b'MZ';data[60:64]=(64).to_bytes(4,'little');data[64:70]=b'PE\0\0\x4c\x01';exe.write_bytes(data)
        assets=exe.parent/'assets';assets.mkdir(exist_ok=True);s=screen if screen is not None else launch.PROFILES[device][2]
        (assets/'screen.dat').write_bytes(s);(assets/'native-assets.json').write_text(json.dumps({'screen.dat':{'bytes':len(s),'sha256':hashlib.sha256(s).hexdigest()}}));build(assets,pak)
        return exe,pak

    def test_separate_checkouts(self):
        self.assertNotEqual(launch.paths(self.repo,self.workspace,'e72'),launch.paths(self.root/'old repo',self.workspace,'e72'))
    def test_separate_devices(self):
        self.assertNotEqual(launch.paths(self.repo,self.workspace,'e72'),launch.paths(self.repo,self.workspace,'e6'))
    def test_seed_match(self):
        self.assertEqual(launch.validate_seed(self.seed,'e72'),self.seed)
    def test_seed_wrong_device(self):
        with self.assertRaises(ValueError):launch.validate_seed(self.seed,'e6')
    def test_lfs_pointer(self):
        f=self.root/'e72.zip';f.write_text('version https://git-lfs.github.com/spec/v1')
        with self.assertRaises(ValueError):launch.validate_seed(f,'e72')
    def test_pc_pair(self):
        for d in launch.PROFILES:
            a,b=self.make_pair(d);self.assertEqual(launch.validate_pc_pair(a,b,d),(a,b))
    def test_pak_wrong_device(self):
        a,b=self.make_pair('e72',b'\x02')
        with self.assertRaises(ValueError):launch.validate_pc_pair(a,b,'e72')
    def test_arm_rejected(self):
        a,b=self.make_pair();a.write_bytes(b'not PE')
        with self.assertRaises(ValueError):launch.validate_pc_pair(a,b,'e72')
    def test_failure_no_launch(self):
        a,b=self.make_pair();calls=[]
        def fail(cmd,cwd):
            calls.append(cmd);self.assertFalse(a.exists());raise RuntimeError('build failed')
        with self.assertRaises(RuntimeError):launch.pipeline(self.repo,self.workspace,'e72',self.seed,False,fail)
        self.assertEqual(len(calls),1)
    def test_missing_output_no_launch(self):
        calls=[]
        with self.assertRaises(FileNotFoundError):launch.pipeline(self.repo,self.workspace,'e72',self.seed,False,lambda cmd,cwd:calls.append(cmd))
        self.assertEqual(len(calls),1)
    def test_build_then_exact_run(self):
        calls=[]
        def run(cmd,cwd):
            self.assertEqual(cwd,self.repo);calls.append(cmd)
            if len(calls)==1:self.make_pair()
        launch.pipeline(self.repo,self.workspace,'e72',self.seed,True,run)
        a,b=launch.paths(self.repo,self.workspace,'e72')
        self.assertIn('-NoCache',calls[0]);self.assertIn(str(self.seed),calls[0]);self.assertIn(str(a),calls[1]);self.assertIn(str(b),calls[1]);self.assertNotIn('-LegacyWorkspace',calls[1]);self.assertEqual(len(calls),2)

if __name__=='__main__':unittest.main()
