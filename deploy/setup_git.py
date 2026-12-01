"""Enable this repository's release guards without changing global Git settings."""
from pathlib import Path
import subprocess
ROOT=Path(__file__).resolve().parents[1]
def setup():
 if not (ROOT/'.git').exists():return
 subprocess.run(['git','lfs','install','--local','--skip-repo'],cwd=ROOT,check=True,stdout=subprocess.DEVNULL)
 subprocess.run(['git','config','--local','core.hooksPath','.githooks'],cwd=ROOT,check=True)
if __name__=='__main__':setup();print('Local Git hooks and LFS configured.')
