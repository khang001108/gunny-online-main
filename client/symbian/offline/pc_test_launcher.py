"""Standalone desktop Gunny test launcher, never invokes EKA2L1."""
import hashlib
import os
from pathlib import Path
import queue
import subprocess
import sys
import threading
import zipfile

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
PROFILES = {'e72': ('offline-e72', 'GunnyE72.exe', b'\x01'),
            'e6': ('offline', 'GunnyOffline.exe', b'\x02')}


def checkout_work(repo, workspace):
    key = hashlib.sha256(os.path.normcase(str(Path(repo).resolve())).encode('utf-8')).hexdigest()[:16]
    return Path(workspace).resolve() / 'work' / 'pc-checkouts' / key


def paths(repo, workspace, device):
    directory, binary, _ = PROFILES[device]
    folder = checkout_work(repo, workspace) / directory
    return folder / binary, folder / 'game.pak'


def validate_seed(seed, device):
    seed = Path(seed)
    if seed.suffix.lower() not in ('.jar', '.zip') or not zipfile.is_zipfile(seed):
        raise ValueError('Select a real Gunny JAR/ZIP (not a Git LFS pointer, SISX, or EXE).')
    import io
    with zipfile.ZipFile(seed) as z:
        nested = [n for n in z.namelist() if n.endswith('.jar')]
        if nested:
            with zipfile.ZipFile(io.BytesIO(z.read(nested[0]))) as jar:
                screen = jar.read('screen.dat')
        else:
            screen = z.read('screen.dat')
    if screen != PROFILES[device][2]:
        raise ValueError('Asset resolution does not match selected device: ' + device)
    return seed.resolve()


def validate_pc_pair(exe, pak, device):
    exe, pak = Path(exe).resolve(), Path(pak).resolve()
    if exe.name.lower() != PROFILES[device][1].lower():
        raise ValueError('Select the Windows ' + PROFILES[device][1] + ' for ' + device)
    with exe.open('rb') as stream:
        if stream.read(2) != b'MZ':
            raise ValueError('Not a Windows executable (SISX/ARM is unsupported).')
        stream.seek(0x3c)
        offset = int.from_bytes(stream.read(4), 'little')
        stream.seek(offset)
        if stream.read(4) != b'PE\0\0' or int.from_bytes(stream.read(2), 'little') not in (0x14c, 0x8664):
            raise ValueError('Expected x86/x64 Windows PE executable.')
    if pak.suffix.lower() != '.pak' or not pak.is_file() or pak.stat().st_size == 0:
        raise ValueError('Select the matching game.pak.')
    # Validate the actual Indexed PAK screen.dat, not just the selected filename.
    from indexed_pak import read_index
    entry = read_index(pak).get('screen.dat')
    if not entry or entry['bytes'] != 1:
        raise ValueError('Invalid or missing PAK screen.dat.')
    with pak.open('rb') as stream:
        stream.seek(entry['offset']); screen = stream.read(entry['bytes'])
    if hashlib.sha1(screen).hexdigest() != entry['sha1'] or screen != PROFILES[device][2]:
        raise ValueError('PAK resolution does not match selected device.')
    return exe, pak


def ps(script, *args):
    return ['powershell.exe', '-NoLogo', '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', str(script), *map(str, args)]


def build_command(repo, workspace, device, seed, clean=False):
    script = Path(repo) / 'client/symbian/offline/Build-Offline.ps1'
    cmd = ps(script, '-Platform', 'desktop', '-Device', device, '-Workspace', workspace,
             '-DesktopWorkRoot', checkout_work(repo, workspace), '-Seed', seed, '-Python', sys.executable)
    if clean:
        cmd.append('-NoCache')
    return cmd


def run_command(repo, workspace, device, exe, pak, manual=False):
    return ps(Path(repo) / 'client/symbian/offline/Test-PC.ps1', '-Device', device,
              '-Workspace', workspace, '-GameExe', exe, '-Pak', pak,
              '-SourceRepo', 'manual EXE/PAK' if manual else repo,
              '-ProfileRoot', checkout_work(repo, workspace) / 'profiles')


def pipeline(repo, workspace, device, seed, clean, run):
    repo, workspace = Path(repo).resolve(), Path(workspace).resolve()
    if not (repo / 'client/src/GameRelease.java').is_file():
        raise ValueError('Select the Gunny repository root, not its old SDK/work directory.')
    script = repo / 'client/symbian/offline/Build-Offline.ps1'
    if 'DesktopWorkRoot' not in script.read_text(encoding='utf-8-sig'):
        raise ValueError('Apply this launcher overlay to the selected checkout first.')
    if 'GameExe' not in (repo/'client/symbian/offline/Test-PC.ps1').read_text(encoding='utf-8-sig'):
        raise ValueError('Selected checkout does not contain the updated PC test runner.')
    seed = validate_seed(seed, device)
    exe, pak = paths(repo, workspace, device)
    # Force relinking the selected checkout's EXE; never open an old binary after failure.
    if exe.exists():
        exe.unlink()
    run(build_command(repo, workspace, device, seed, clean), repo)
    exe, pak = validate_pc_pair(exe, pak, device)
    run(run_command(repo, workspace, device, exe, pak), repo)


def main():
    import tkinter as tk
    from tkinter import ttk, filedialog, messagebox
    root = tk.Tk(); root.title('Gunny - PC native test (E72 / E6)'); root.geometry('850x580'); root.minsize(700,500)
    repo = tk.StringVar(value=str(REPO)); workspace = tk.StringVar(value=os.environ.get('GUNNY_NATIVE_WORKSPACE', r'D:\gunny\e6-native'))
    device = tk.StringVar(value=sys.argv[1].lower() if len(sys.argv)==2 and sys.argv[1].lower() in PROFILES else 'e72'); seed = tk.StringVar(); exe = tk.StringVar(); pak = tk.StringVar()
    clean = tk.BooleanVar(value=False); messages = queue.Queue(); busy = False
    frame = ttk.Frame(root, padding=12); frame.pack(fill='both', expand=True); frame.columnconfigure(1, weight=1); frame.rowconfigure(8, weight=1)
    def choose_dir(var):
        picked = filedialog.askdirectory(initialdir=var.get() if Path(var.get()).is_dir() else str(REPO))
        if picked: var.set(picked)
    def choose_file(var, types):
        picked = filedialog.askopenfilename(initialdir=str(Path(repo.get())), filetypes=types)
        if picked: var.set(picked)
    def line(i, label, var, command):
        ttk.Label(frame, text=label).grid(row=i,column=0,sticky='w',pady=4)
        ttk.Entry(frame,textvariable=var).grid(row=i,column=1,sticky='ew',padx=8)
        ttk.Button(frame,text='Browse...',command=command).grid(row=i,column=2)
    def reset_seed(*_):
        seed.set(str(Path(repo.get())/'public'/'downloads'/(device.get()+'.zip')))
        exe.set(''); pak.set('')
    line(0,'Source repo',repo,lambda:choose_dir(repo)); line(1,'SDK workspace',workspace,lambda:choose_dir(workspace))
    devices=ttk.Frame(frame); devices.grid(row=2,column=1,sticky='w')
    for value,label in [('e72','Nokia E72 - 320 x 240 (CPU)'),('e6','Nokia E6 - 640 x 480 (OpenGL)')]:
        ttk.Radiobutton(devices,text=label,value=value,variable=device).pack(side='left',padx=4)
    line(3,'Asset JAR/ZIP',seed,lambda:choose_file(seed,[('Gunny assets','*.jar *.zip')]))
    line(4,'Windows EXE',exe,lambda:choose_file(exe,[('Windows game','*.exe')]))
    line(5,'Matching PAK',pak,lambda:choose_file(pak,[('Game PAK','*.pak')]))
    ttk.Checkbutton(frame,text='Rebuild AOT/assets without cache',variable=clean).grid(row=6,column=1,sticky='w')
    buttons=ttk.Frame(frame);buttons.grid(row=7,column=0,columnspan=3,sticky='ew',pady=6)
    log=tk.Text(frame,height=12,wrap='word',state='disabled');log.grid(row=8,column=0,columnspan=3,sticky='nsew')
    def write(text):
        log.configure(state='normal'); log.insert('end',text+'\n'); log.see('end');log.configure(state='disabled')
    def run(cmd,cwd):
        messages.put(('log','> '+subprocess.list2cmdline(cmd)))
        with subprocess.Popen(cmd,cwd=str(cwd),stdout=subprocess.PIPE,stderr=subprocess.STDOUT, text=True,errors='replace',creationflags=getattr(subprocess,'CREATE_NO_WINDOW',0)) as process:
            for line in process.stdout: messages.put(('log',line.rstrip()))
            code=process.wait()
        if code: raise RuntimeError('Command failed (exit %s). No old game will be opened.'%code)
    def start(manual):
        nonlocal busy
        if busy:return
        r,w,d,s,c,e,p=repo.get(),workspace.get(),device.get(),seed.get(),clean.get(),exe.get(),pak.get()
        if not r or not w or (manual and (not e or not p)) or (not manual and not s):
            messagebox.showerror('Gunny','Select the required paths first.');return
        busy=True
        for b in (fresh,existing): b.configure(state='disabled')
        def worker():
            try:
                if manual:
                    a,b=validate_pc_pair(e,p,d); run(run_command(Path(r).resolve(),Path(w).resolve(),d,a,b,True),Path(r).resolve())
                else: pipeline(r,w,d,s,c,run)
                messages.put(('log','[OK] Test finished.'))
            except Exception as error: messages.put(('error',str(error)))
            finally:messages.put(('done',''))
        threading.Thread(target=worker,daemon=True).start()
    fresh=ttk.Button(buttons,text='Build current source & Run',command=lambda:start(False));fresh.pack(side='left',padx=4)
    existing=ttk.Button(buttons,text='Run selected EXE + PAK',command=lambda:start(True));existing.pack(side='left',padx=4)
    def poll():
        nonlocal busy
        while True:
            try: typ,msg=messages.get_nowait()
            except queue.Empty:break
            if typ=='done':
                busy=False
                for b in (fresh,existing):b.configure(state='normal')
            else:
                write(msg)
                if typ=='error':messagebox.showerror('Gunny PC test',msg)
        root.after(100,poll)
    def close():
        if busy:messagebox.showinfo('Gunny','Close the running game / allow build to finish first.')
        else:root.destroy()
    root.protocol('WM_DELETE_WINDOW',close);repo.trace_add('write',reset_seed);device.trace_add('write',reset_seed);reset_seed()
    write('Build current source & Run: builds from Source repo, not the old SDK work folder.\nPC test uses Windows Qt desktop host. No EKA2L1/ROM/SISX execution.');poll();root.mainloop()

if __name__=='__main__':main()
