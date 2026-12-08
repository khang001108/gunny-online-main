"""Compile desktop checks against the real experiment + genuine MicroEmulator JSR75 extension."""
from pathlib import Path
import argparse
import os
import re
import json
import subprocess

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--tools', type=Path, required=True)
parser.add_argument('--output', type=Path, required=True)
parser.add_argument('--heap', help='Override JVM heap for bounded-memory checks, e.g. 4m, 8m or 32m')
parser.add_argument('--mode', choices=('cold', 'full', 'battle', 'download', 'audio-pak', 'audio-baseline', 'device', 'folder'), default='full')
args = parser.parse_args()
out = args.output.resolve()
metadata = json.loads((out / 'build-report.json').read_text(encoding='utf-8'))
profile = metadata.get('profile', 'e6')
stem = metadata.get('jar_stem', 'Gunny-E6-PAK')
classes = ROOT / ('build/' + profile + '-pak/tests/' + args.mode)
classes.mkdir(parents=True, exist_ok=True)
jsr = ROOT / 'build/e6-pak-tools/microemu-jsr-75.jar'
cp = os.pathsep.join(map(str, (out / (stem + '.jar'), args.tools / 'microemulator.jar', args.tools / 'mmapi.jar', jsr)))
test = 'PakFolderPickerCheck' if args.mode == 'folder' else 'PakDevicePerformanceCheck' if args.mode == 'device' else 'PakDownloadCheck' if args.mode == 'download' else 'PakAudioMemoryCheck' if args.mode.startswith('audio-') else 'PakRuntimeCheck'
subprocess.run(['javac', '-encoding', 'UTF-8', '-cp', cp, '-d', str(classes), str(ROOT / ('tests/' + test + '.java'))], check=True)
version = re.search(r'VERSION\s*=\s*"([^"]+)"', (ROOT / 'src/GameRelease.java').read_text(encoding='utf-8-sig')).group(1)
seed = ROOT.parent / ('public/downloads/' + ('Gunny-E72-2009-Online-' if profile == 'e72' else 'Gunny-E6-Online-') + version.replace('.', '') + '.jar')
if args.mode == 'audio-baseline':
    cp = str(seed) + os.pathsep + cp
params = [args.mode.split('-')[1], str(out)] if args.mode.startswith('audio-') else [str(out), str(seed), args.mode]
small_check = args.mode in ('cold', 'audio-pak', 'audio-baseline', 'folder')
heap = args.heap or (('8m' if profile == 'e72' else '32m') if small_check else ('32m' if profile == 'e72' else '96m'))
if not re.fullmatch(r'[1-9][0-9]*[mkMK]', heap):
    raise SystemExit('Use a numeric heap size such as 4m, 8m or 32m')
run = ['java', '-Xmx' + heap, '-Djava.awt.headless=true', '-cp', str(classes) + os.pathsep + cp, test] + params
subprocess.run(run, check=True)
