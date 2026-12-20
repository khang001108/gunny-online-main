import importlib.util,struct,tempfile,unittest
from pathlib import Path
import sys
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from package_offline import packaging_tool
class LargePackagingCheck(unittest.TestCase):
 def test_workspace_copy_changes_only_address_space_flag(self):
  with tempfile.TemporaryDirectory() as d:
   root=Path(d);exe=root/'sdk-tool.exe';data=bytearray(128);data[:2]=b'MZ';struct.pack_into('<I',data,60,64);data[64:68]=b'PE\0\0';struct.pack_into('<H',data,68,0x14c);struct.pack_into('<H',data,86,0x30e);exe.write_bytes(data)
   out=packaging_tool(exe,root);self.assertNotEqual(out,exe);self.assertEqual(exe.read_bytes(),data)
   expected=bytearray(data);struct.pack_into('<H',expected,86,0x32e);self.assertEqual(out.read_bytes(),expected);self.assertEqual(packaging_tool(exe,root),out)
 def test_reject_non_pe(self):
  with tempfile.TemporaryDirectory() as d:
   root=Path(d);exe=root/'bad.exe';exe.write_bytes(b'bad')
   with self.assertRaises(ValueError):packaging_tool(exe,root)
if __name__=='__main__':unittest.main()
