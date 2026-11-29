"""Verify HUD source and both built HF47 installers after Build.bat."""
from pathlib import Path
import hashlib
import zipfile
import sys
root=Path(__file__).resolve().parent
source=root/'src/PhoneCanvas.java'
expected='3effbf14c3ae46fc00ef3b1d80693c0f7d67d2a31d0ddc40b589714278f56c32'
try:
    actual=hashlib.sha256(source.read_text(encoding='utf-8-sig').encode('utf-8')).hexdigest()
    if actual!=expected:
        raise ValueError('PhoneCanvas.java differs from merged HUD V3 source. Check extraction or later edits.')
    print('OK: merged HUD V3 source')
    if '--source-only' in sys.argv:
        sys.exit(0)
    def read_class(path):
        with zipfile.ZipFile(path) as z:
            return z.read('PhoneCanvas.class')
    code=read_class(root/'build/preverified.jar')
    for marker in (b'HUD_MERGED_REVISION_3',b'HUD_CAMERA_Y',b'teamNameCached',b'retryPackedWingsAfterLoading'):
        if marker not in code:
            raise ValueError('Compiled PhoneCanvas.class lacks '+marker.decode())
    for name in ('Gunny-E72-2009-Online-7922.jar','Gunny-E6-Online-7922.jar'):
        path=root.parent/'public/downloads'/name
        if read_class(path)!=code:
            raise ValueError(name+' contains a different PhoneCanvas.class')
        print('OK: '+name)
    print('HUD V3: source and both built JAR classes match.')
except (OSError,KeyError,ValueError,zipfile.BadZipFile) as e:
    sys.exit('ERROR: '+str(e))
