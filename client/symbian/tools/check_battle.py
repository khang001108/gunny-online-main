"""Run actual Java Battle and extracted PhoneCanvas terrain methods as oracle."""
from pathlib import Path
import subprocess
import zipfile

def method(source,signature):
    begin=source.index(signature);brace=source.index('{',begin);depth=1;end=brace+1
    while depth:
        depth+=(source[end]=='{')-(source[end]=='}');end+=1
    return source[begin:end]

def run(client,here,work,seed,compiler):
    java=work/'battle-java';java.mkdir(exist_ok=True)
    source=(client/'src/PhoneCanvas.java').read_text(encoding='utf-8-sig')
    body='\n'.join(method(source,s) for s in ('boolean diggable(int x, int y)', 'public boolean solid(int x, int y)', 'public int surface(int x, int from)', 'public void crater(int x, int y, int r)'))
    oracle=java/'NativeGroundOracle.java'
    oracle.write_text('final class NativeGroundOracle implements Battle.Ground {\n'
        'int map,s=2,terrainWidth=1200,terrainHeight=660; byte[] onlineGround,hardTerrain;int[] pixels;'
        'boolean miniDirty;boolean[] dirty=new boolean[10];Object[] tiles=new Object[10];\n'+body+'\n}\n')
    subprocess.run(['javac','-encoding','UTF-8','-d',str(java),'-sourcepath',str(client.parent/'backend/src'),
                    str(client/'src/Battle.java'),str(oracle),str(here/'tests/BattleVector.java')],check=True)
    source_images=work/'oracle-images';source_images.mkdir(exist_ok=True)
    with zipfile.ZipFile(seed) as jar:
        for m in (0,1,40):(source_images/f'land{m}.png').write_bytes(jar.read(f'land{m}.png'))
    vector=work/'battle-vector.bin'
    subprocess.run(['java','-cp',str(java),'BattleVector',str(vector),str(work/'assets'),str(source_images)],check=True)
    executable=work/'battle-check.exe'
    subprocess.run([compiler,'-std=gnu++98','-O2','-Wall','-Wextra','-I'+str(here/'core'),'-I'+str(work),
                    str(here/'tests/battle_check.cpp'),'-o',str(executable)],check=True)
    subprocess.run([str(executable),str(vector)],check=True)
