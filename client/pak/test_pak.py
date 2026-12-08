"""Compile desktop checks against the real experiment + genuine MicroEmulator JSR75 extension."""
from pathlib import Path
import argparse
import os
import re
import subprocess

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--tools', type=Path, required=True)
parser.add_argument('--output', type=Path, required=True)
parser.add_argument('--mode', choices=('cold', 'full', 'battle', 'download', 'audio-pak', 'audio-baseline'), default='full')
args = parser.parse_args()
out = args.output.resolve()
classes = ROOT / ('build/e6-pak/tests/' + args.mode)
classes.mkdir(parents=True, exist_ok=True)
jsr = ROOT / 'build/e6-pak-tools/microemu-jsr-75.jar'
cp = os.pathsep.join(map(str, (out / 'Gunny-E6-PAK.jar', args.tools / 'microemulator.jar', args.tools / 'mmapi.jar', jsr)))
test = 'PakDownloadCheck' if args.mode == 'download' else 'PakAudioMemoryCheck' if args.mode.startswith('audio-') else 'PakRuntimeCheck'
subprocess.run(['javac', '-encoding', 'UTF-8', '-cp', cp, '-d', str(classes), str(ROOT / ('tests/' + test + '.java'))], check=True)
version = re.search(r'VERSION\s*=\s*"([^"]+)"', (ROOT / 'src/GameRelease.java').read_text(encoding='utf-8-sig')).group(1)
seed = ROOT.parent / ('public/downloads/Gunny-E6-Online-' + version.replace('.', '') + '.jar')
if args.mode == 'audio-baseline':
    cp = str(seed) + os.pathsep + cp
params = [args.mode.split('-')[1], str(out)] if args.mode.startswith('audio-') else [str(out), str(seed), args.mode]
run = ['java', '-Xmx32m' if args.mode in ('cold', 'audio-pak', 'audio-baseline') else '-Xmx96m', '-Djava.awt.headless=true', '-cp', str(classes) + os.pathsep + cp, test] + params
subprocess.run(run, check=True)
