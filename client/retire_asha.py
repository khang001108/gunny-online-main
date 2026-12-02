"""HF79: remove only the discontinued Asha profile, never E72/E6 files."""
from pathlib import Path
import shutil
ROOT=Path(__file__).resolve().parents[1]
def retire_asha(root=ROOT, downloads=None):
    root=Path(root); downloads=Path(downloads) if downloads is not None else root/'public/downloads'
    for name in ('client/assets-asha',):
        path=root/name
        if path.is_symlink():path.unlink()
        elif path.is_dir():shutil.rmtree(path)
    for name in ('client/build_asha.py','client/tools/repack_asha_weapon_angles.py','client/src/AshaWingArt.java'):
        (root/name).unlink(missing_ok=True)
    for folder in (downloads,root/'client/build'):
        if not folder.is_dir():continue
        for path in folder.iterdir():
            if path.is_file() and (path.name.lower() in ('asha.zip','asha.zip.tmp','asha.zip.lfs-download') or path.name.startswith('Gunny-Asha302-')):
                path.unlink()
    sums=downloads/'SHA256SUMS.txt'
    if sums.is_file():
        old=sums.read_text(encoding='ascii');new=''.join(l+'\n' for l in old.splitlines() if not l.strip().endswith('asha.zip'))
        if new!=old:sums.write_text(new,encoding='ascii')
if __name__=='__main__':
    retire_asha();print('Removed retired Asha profile. E72/E6 preserved.')
