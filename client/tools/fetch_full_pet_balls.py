"""Fetch every projectile referenced by the retained 27-family skill catalog."""
from pathlib import Path
import concurrent.futures
import json
from fetch_full_pet_assets import fetch, OUT


def main():
    balls = json.loads((OUT/'balls.json').read_text())
    paths = {'image/bomb/blastout/blastout'+b['ID']+'.swf' for b in balls}
    paths.update('image/bomb/bullet/bullet'+b['BombPartical']+'.swf' for b in balls if b['BombPartical'])
    with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
        files = list(pool.map(fetch, sorted(paths)))
    (OUT/'ball-manifest.json').write_text(json.dumps(files, indent=2))
    print('Original projectile assets:',sum(f['ok'] for f in files),'/',len(files),flush=True)
    for f in files:
        if not f['ok']:
            print(f['path'],f['error'],flush=True)


if __name__ == '__main__':
    main()
