"""Content-based cache helpers. Cache data belongs only in the build workspace."""
import hashlib
import json
from pathlib import Path


def digest(path):
    h=hashlib.sha256()
    with Path(path).open('rb') as f:
        for block in iter(lambda:f.read(1024*1024),b''):
            h.update(block)
    return h.hexdigest()


def write_bytes(path,data):
    path=Path(path)
    if path.is_file() and path.read_bytes()==data:
        return False
    path.parent.mkdir(parents=True,exist_ok=True)
    temp=path.with_name(path.name+'.gunny-tmp')
    temp.write_bytes(data)
    temp.replace(path)
    return True


def write_text(path,text,encoding='utf-8'):
    return write_bytes(path,text.encode(encoding))


def tree_hashes(root,pattern='*'):
    root=Path(root)
    return {p.relative_to(root).as_posix():digest(p) for p in sorted(root.rglob(pattern)) if p.is_file() and '__pycache__' not in p.parts}


def read_json(path):
    try:
        return json.loads(Path(path).read_text(encoding='utf-8'))
    except (OSError,ValueError):
        return None


def write_json(path,value):
    write_text(path,json.dumps(value,sort_keys=True,indent=2)+'\n')


def cache_matches(stamp,inputs,output):
    old=read_json(stamp)
    return bool(isinstance(old,dict) and old.get('inputs')==inputs and old.get('outputs') and old['outputs']==tree_hashes(output))

def output_hashes(paths):
    return {str(Path(p).resolve()):digest(p) for p in paths}

def outputs_match(stamp,inputs,paths):
    old=read_json(stamp)
    return bool(isinstance(old,dict) and old.get('inputs')==inputs and old.get('outputs') and
        all(Path(p).is_file() for p in paths) and old['outputs']==output_hashes(paths))
