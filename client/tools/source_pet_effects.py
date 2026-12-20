"""Retain an auditable element -> PC handler -> literal parameter mapping.

Unmapped elements stay explicit; this generator never invents a fallback effect.
"""
import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET
from pet_source_literals import constructor

ROOT=Path(__file__).resolve().parents[1]
REF=ROOT/'source-assets/pets/reference'


def literals(text,ident):
    values={name:'false' for name in re.findall(r'private\s+bool\s+(m_\w+)\s*;',text)}
    for name,value in re.findall(r'private\s+(?:int|double|bool)\s+(m_\w+)\s*=\s*(-?\d+(?:\.\d+)?|true|false)\s*;',text):
        values[name]=value
    cases=[];assigned={}
    for line in text.splitlines():
        match=re.search(r'case "(\d+)":',line)
        if match:cases.append(int(match[1]))
        match=re.search(r'\b(m_\w+)\s*=\s*(-?\d+(?:\.\d+)?|true|false)\s*;',line)
        if match and cases:assigned[match[1]]=match[2]
        if 'break;' in line:
            if ident in cases:values.update(assigned)
            cases=[];assigned={}
    # Uniform constants assigned in an event handler (rather than a switch).
    for name in set(re.findall(r'\b(m_\w+)\s*=',text)):
        choices=set(re.findall(r'\b'+re.escape(name)+r'\s*=\s*(-?\d+(?:\.\d+)?|true|false)\s*;',text))
        nonzero=choices-{'0','0.0','false'}
        if name not in values and len(nonzero)==1:values[name]=next(iter(nonzero))
    return {name:(True if value=='true' else False if value=='false' else float(value)) for name,value in values.items()}


def main():
    catalog=json.loads((ROOT/'source-assets/pets/full/catalog.json').read_text(encoding='utf-8'))
    wanted={int(x) for s in catalog['skills'] for x in s['ElementIDs'].split(',') if x}
    classes={}
    for path in (REF/'gunny125').rglob('*.cs'):
        text=path.read_text(encoding='utf-8-sig')
        name=re.search(r'public (?:abstract )?class (\w+)',text)
        if name:classes[name[1]]=(path,text)
    mappings={};cases=[]
    for line in (REF/'Gunny125Player.cs').read_text(encoding='utf-8').splitlines():
        match=re.search(r'case "(\d+)":',line)
        if match:cases.append(int(match[1]))
        match=re.search(r'new (Pet\w+)\(([^;]*)\)\.Start\(this\)',line)
        if match:
            for ident in cases:
                if ident in wanted:mappings[ident]=(match[1],match[2])
            cases=[]
        if 'break;' in line:cases=[]
    # Older PC releases register several existing handlers by class table rather
    # than the newer Player switch. Resolve only unambiguous source references.
    parents={}
    for name,(path,text) in classes.items():
        for child in re.findall(r'new (Pet\w+)\(',text):
            if child!=name:parents.setdefault(child,set()).add(name)
    def roots(name,seen):
        if name in seen:return set()
        seen=seen|{name}
        path,text=classes[name]
        if 'PassiveSk' in path.parent.name or 'ActiveSki' in path.parent.name:return {name}
        result=set()
        for parent in parents.get(name,set()):result.update(roots(parent,seen))
        return result
    candidates={}
    for name,(path,text) in classes.items():
        for ident in set(map(int,re.findall(r'"(\d+)"',text))):
            if ident in wanted and ident not in mappings:candidates.setdefault(ident,set()).update(roots(name,set()))
    inferred=[]
    for ident,names in candidates.items():
        if len(names)==1:
            name=next(iter(names));text=classes[name][1]
            signature=re.search(r'public '+re.escape(name)+r'\(([^)]*)\)',text)
            formals=[p.strip().split()[-1] for p in signature[1].split(',')] if signature else []
            args=','.join('1' if p=='count' else 'probability' if p=='probability' else 'num' if p=='skillId' else 'text2' for p in formals)
            mappings[ident]=(name,args);inferred.append(ident)
    rows=[]
    for ident in sorted(wanted):
        name,args=mappings.get(ident,('', ''))
        chain=[];values={}
        def follow(kind,seen,arguments):
            if kind in seen or kind not in classes:return
            seen.add(kind);path,text=classes[kind];chain.append(dict(name=kind,path=path.relative_to(REF).as_posix()))
            current=literals(text,ident)
            signature=re.search(r'public '+re.escape(kind)+r'\(([^)]*)\)',text)
            if signature:
                formals=[p.strip().split()[-1] for p in signature[1].split(',')]
                for formal,actual in zip(formals,arguments.split(',')):
                    actual=actual.strip();value=None
                    if re.fullmatch(r'-?\d+(?:\.\d+)?',actual):value=float(actual)
                    elif actual in values:value=values[actual]
                    if value is not None:
                        for field in re.findall(r'\b(m_\w+)\s*=\s*'+re.escape(formal)+r'\s*;',text):current[field]=value
            constructor(text,kind,ident,current)
            values.update(current)
            children=re.findall(r'new (Pet\w+)\(([^)]*)',text)
            for child,arguments in children:
                if child!=kind:follow(child,seen,arguments)
        follow(name,set(),args)
        duration=int(values.get('m_count',1)) or 1
        rows.append(dict(id=ident,kind=name,args=args,duration=duration,values=values,source=chain))
    report=dict(classTableResolved=inferred,candidateRoots={str(k):sorted(v) for k,v in candidates.items()},origin='https://github.com/ThaiDat202/Gunny12.5/tree/d022650fdca96a04d310c737cb9dff7ad7e1db08',elements=rows)
    (ROOT/'source-assets/pets/full/effect-handlers.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
    kinds=sorted({r['kind'] for r in rows if r['kind']})
    def ar(value):return '{'+','.join(ar(x) if isinstance(x,list) else json.dumps(x) for x in value)+'}'
    specs=[]
    for row in rows:
        v=row['values'];specs.append([row['id'],kinds.index(row['kind']) if row['kind'] else -1,row['duration'],round(v.get('m_value',0)*100),1 if v.get('m_percent') is True else 0,round(v.get('m_value1',v.get('m_value2',0))*100),round(v.get('m_percent',100) if type(v.get('m_percent')) in (int,float) else 100)])
    text=['/** Literal source parameters. Unmapped entries have kind -1, never a fabricated effect. */','final class PetSourceEffectData {',
          ' static final String[] KIND='+ar(kinds)+';',
          ' static final int[][] SPEC='+ar(specs)+';',
          ' static final int[][] ELEMENTS='+ar([[int(x) for x in s['ElementIDs'].split(',') if x] for s in catalog['skills']])+';',
          ' static int index(int id){int a=0,b=SPEC.length-1;while(a<=b){int m=(a+b)/2;if(SPEC[m][0]==id)return m;if(SPEC[m][0]<id)a=m+1;else b=m-1;}return -1;}',
          '}']
    for base in [ROOT/'src',ROOT.parent/'backend/src']:(base/'PetSourceEffectData.java').write_text('\n'.join(text)+'\n')
    print('Source-mapped elements:',sum(bool(r['kind']) for r in rows),'/',len(rows),flush=True)


if __name__=='__main__':main()
