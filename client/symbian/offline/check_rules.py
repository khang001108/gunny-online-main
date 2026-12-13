"""Run deterministic original offline rules on the JVM and compiled machine code."""
import argparse
import importlib.util
from pathlib import Path
import re
import shutil
import subprocess

HERE=Path(__file__).resolve().parent
spec=importlib.util.spec_from_file_location('offline_build',HERE/'build_offline.py')
builder=importlib.util.module_from_spec(spec);spec.loader.exec_module(builder)

def main():
    p=argparse.ArgumentParser();p.add_argument('--work-dir',type=Path,required=True);p.add_argument('--jcgo',type=Path,required=True);p.add_argument('--tinygc',type=Path,required=True);p.add_argument('--gcc',type=Path,required=True);a=p.parse_args()
    work=a.work_dir.resolve();work.mkdir(parents=True,exist_ok=True);source=builder.stage(work)
    for name in ('OfflineBotDiagnosticCheck','OfflineReturnCheck'):shutil.copy2(builder.CLIENT/'tests'/f'{name}.java',source/f'{name}.java')
    shutil.copy2(HERE/'tests/NativeRulesCheck.java',source/'NativeRulesCheck.java')
    classes=work/'classes';classes.mkdir(exist_ok=True)
    subprocess.run(['javac','--release','8','-encoding','UTF-8','-sourcepath',str(source),'-d',str(classes),str(source/'NativeRulesCheck.java')],check=True)
    expected=subprocess.check_output(['java','-cp',str(classes),'NativeRulesCheck'],text=True)
    generated=work/'generated';generated.mkdir(exist_ok=True)
    subprocess.run(['java','-Xss16m','-jar',str(a.jcgo/'jcgo.jar'),'-d',str(generated),'-sourcepath',str(source),'-sourcepath',str(a.jcgo/'goclsp/clsp_asc'),'NativeRulesCheck','@'+str(a.jcgo/'stdpaths.in')],cwd=a.jcgo,check=True)
    roots=set()
    for header in generated.glob('*.h'):
        for decl in re.findall(r'JCGO_SEP_GCEXTERN\s+([^;]+);',header.read_text(encoding='ascii')):roots.add(re.search(r'(\w+)\s*$',decl)[1])
    rootcode=''.join('GC_add_roots((void*)&'+n+', (char*)&'+n+'+sizeof('+n+'));\n' for n in sorted(roots))
    mainc=generated/'Main.c';text=mainc.read_text(encoding='ascii').replace(' JCGO_MAIN_LAUNCH(argc, targv);',' GC_INIT();\n'+rootcode+' JCGO_MAIN_LAUNCH(argc, targv);');mainc.write_text(text,encoding='ascii')
    exe=work/'native-rules.exe'
    subprocess.run([str(a.gcc),'-O2','-fwrapv','-fno-strict-aliasing','-fno-optimize-sibling-calls','-DJCGO_WIN32','-DJCGO_NOJNI','-DJCGO_NOSEGV','-DJCGO_SFTNULLP',
        '-I'+str(a.jcgo/'include'),'-I'+str(a.jcgo/'native'),'-I'+str(a.tinygc),str(mainc),str(a.tinygc/'tinygc.c'),'-o',str(exe),'-lws2_32'],check=True)
    actual=subprocess.check_output([str(exe)],text=True)
    (work/'java-result.txt').write_text(expected);(work/'native-result.txt').write_text(actual)
    if expected!=actual:raise SystemExit('Java/native offline rule mismatch. See result files.')
    print(actual,end='');print('PASS: exact Java/native output match')

if __name__=='__main__':main()
