"""The build gate must reject stale code and the wrong handset profile."""
import io,json,sys,zipfile
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from check_release_parity import check_java,class_hashes,RECEIPT

def fixture(source='new',screen=1,code=b'new'):
    b=io.BytesIO()
    with zipfile.ZipFile(b,'w') as z:
        z.writestr(RECEIPT,json.dumps({'format':1,'sources':{'PhoneCanvas.java':source}}))
        z.writestr('screen.dat',bytes([screen]));z.writestr('PhoneCanvas.class',code)
    return zipfile.ZipFile(io.BytesIO(b.getvalue()))

with fixture() as z:classes=class_hashes(z);assert check_java(z,{'PhoneCanvas.java':'new'},1,classes)==1
for kwargs in ({'source':'old'},{'screen':2},{'code':b'old'}):
    with fixture(**kwargs) as z:
        try:check_java(z,{'PhoneCanvas.java':'new'},1,classes)
        except ValueError:pass
        else:raise AssertionError('Accepted a stale/mixed release: '+str(kwargs))
print('PASS release gate: current code accepted; stale source, wrong assets and stale classes rejected')
