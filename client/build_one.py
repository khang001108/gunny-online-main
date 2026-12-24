import sys, subprocess
from build_all import tools_default, CLIENT
if len(sys.argv)!=2 or sys.argv[1] not in ("e72","e6","640x360"):
    raise SystemExit("Choose e72, e6 or 640x360")
subprocess.run([sys.executable,str(CLIENT/"build.py"),"--profile",sys.argv[1],"--tools",str(tools_default())],check=True)

# Publish selected profile into the existing release folder, replacing only its files.
from package_downloads import PROFILES
import shutil
profile=sys.argv[1]
source=CLIENT/'build'/(profile+'-java')
destinations=[CLIENT/'build/releases']
if profile=='640x360':
    destinations.append(CLIENT/'build/releases/640x360')
for destination in destinations:
    destination.mkdir(parents=True,exist_ok=True)
    for name in (PROFILES[profile]+'.jar',PROFILES[profile]+'.jad',profile+'.zip'):
        temporary=destination/(name+'.tmp')
        shutil.copyfile(source/name,temporary)
        temporary.replace(destination/name)
    (destination/'release-parity.json').unlink(missing_ok=True)
    (destination/'SHA256SUMS.txt').unlink(missing_ok=True)
    print('Updated:',destination/ (PROFILES[profile]+'.jar'))
