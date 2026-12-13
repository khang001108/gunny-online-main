"""Run pause/POW/dialogue checks using shipped JAR classes, never source shadows."""
import argparse,json,os,subprocess,sys
from pathlib import Path
CLIENT=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(CLIENT))
from package_downloads import PROFILES

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--microemu',type=Path,required=True);a=p.parse_args()
    root=CLIENT.parent;work=CLIENT/'build/release-runtime-checks';classes=work/'test-classes';empty=work/'empty-sourcepath'
    classes.mkdir(parents=True,exist_ok=True);empty.mkdir(exist_ok=True)
    names=('BattlePauseKeyCheck','PowPreloadReleaseCheck','SettingsPanelCheck')
    subprocess.run(['javac','-encoding','UTF-8','-sourcepath',str(empty),'-cp',os.pathsep.join([str(CLIENT/'build/preverified.jar'),str(a.microemu)]),'-d',str(classes)]+[str(CLIENT/'tests'/(n+'.java'))for n in names],cwd=root,check=True)
    if any(not f.stem.startswith(names)for f in classes.glob('*.class')):raise ValueError('Test output contains shadow game classes')
    results={}
    for profile,stem in PROFILES.items():
        width,height={'e6':(640,480),'e72':(320,240),'640x360':(640,360)}[profile]
        cp=os.pathsep.join([str(classes),str(root/'public/downloads'/(stem+'.jar')),str(a.microemu)])
        for test in names:
            args=[str(width),str(height)]if test in ('PowPreloadReleaseCheck','SettingsPanelCheck')else[str(width//320),str(height)]
            path=work/(profile+'-'+test+'.log')
            with path.open('w',encoding='utf-8')as log:
                result=subprocess.run(['java','-Xmx384m','-Dfile.encoding=UTF-8','-Djava.awt.headless=true','-cp',cp,test]+args,cwd=root,stdout=log,stderr=subprocess.STDOUT,timeout=90)
            text=path.read_text(encoding='utf-8',errors='replace')
            if result.returncode or 'PASS 'not in text or 'Exception'in text:raise ValueError(str(path)+'\n'+text[-3000:])
            print(profile+': '+next(l for l in text.splitlines()if l.startswith('PASS ')),flush=True)
        results[profile]={'settings_tabs_sliders':True,'pause':True,'pow_preload':True,'original_pixels':True,'dialogue_165':True,'tested_shipped_jar':True}
    (work/'results.json').write_text(json.dumps(results,indent=2)+'\n',encoding='utf-8')

if __name__=='__main__':main()
