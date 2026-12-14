param(
    [ValidateSet('e6','e72','pc')][string]$Device='e6',
    [string]$Workspace='D:\gunny\e6-native',
    [string]$GameExe='',
    [string]$Pak='',
    [string]$SourceRepo='',
    [string]$ProfileRoot='',
    [switch]$LegacyWorkspace,
    [switch]$Effects,
    [switch]$LegacyEffects,
    [switch]$Smoke,
    [switch]$Audit,
    [ValidateRange(0,86400)][int]$Seconds=0
)
$ErrorActionPreference='Stop'
try {
    $nativeWorkspace=[IO.Path]::GetFullPath($Workspace)
    $config=Get-Content -LiteralPath "$PSScriptRoot\device-profiles.json" -Raw | ConvertFrom-Json
    $deviceProfile=$config.$Device
    if($deviceProfile.status -ne 'ready'){
        throw 'This native device build is not ready.'
    }
    if(($Effects -and $Smoke) -or ($Audit -and !$Smoke)){throw 'Use -Effects alone, or -Smoke [-Audit].'}
    if($LegacyEffects -and !$Effects){throw '-LegacyEffects is only for the -Effects comparison test.'}
    $env:QTDIR=Join-Path $nativeWorkspace 'sdk\Desktop\Qt\4.8.1\mingw'
    $env:QT_PLUGIN_PATH=Join-Path $env:QTDIR 'plugins'
    $env:PATH="$env:QTDIR\bin;$nativeWorkspace\sdk\mingw\bin;$env:PATH"
    $env:TEMP=Join-Path $nativeWorkspace 'tmp';$env:TMP=$env:TEMP
    $gameWork=Join-Path $nativeWorkspace ('work\'+$deviceProfile.desktopWork)
    if([bool]$GameExe -ne [bool]$Pak){throw 'Specify both -GameExe and -Pak.'}
    if($GameExe){
        $gameExe=[IO.Path]::GetFullPath($GameExe)
        $pak=[IO.Path]::GetFullPath($Pak)
        if([IO.Path]::GetExtension($gameExe) -ne '.exe' -or [IO.Path]::GetExtension($pak) -ne '.pak'){throw 'PC test requires a Windows EXE and PAK, not SISX.'}
    }elseif($LegacyWorkspace){
        $gameExe=Join-Path $gameWork $deviceProfile.desktopBinary
        $pak=Join-Path $gameWork 'game.pak'
    }else{throw 'Select EXE/PAK in the new test launcher, or explicitly opt into -LegacyWorkspace.'}
    if(!(Test-Path -LiteralPath $gameExe) -or !(Test-Path -LiteralPath $pak)){
        throw "Missing native PC game or PAK. Run client\symbian\offline\Build-Offline.ps1 -Platform desktop -Workspace `"$nativeWorkspace`" first."
    }
    $stamp=Get-Date -Format 'yyyyMMdd-HHmmss-fff'
    $runDir=Join-Path $nativeWorkspace "logs\pc\$Device\$stamp"
    $saveDir=if($ProfileRoot){Join-Path ([IO.Path]::GetFullPath($ProfileRoot)) $Device}else{Join-Path $nativeWorkspace "work\pc-profiles\$Device"}
    if($Smoke -or $Effects){$saveDir=Join-Path $runDir 'isolated-profile'}
    New-Item -ItemType Directory -Force -Path $runDir,$saveDir,$env:TEMP | Out-Null
    $gameArgs=@('--pak',$pak,'--profile',$saveDir,'--test-device',$Device,'--frame-log',"$runDir\frames.csv")
    if($Effects){$gameArgs+=@('--effects-benchmark',"$runDir\effects")}
    if($LegacyEffects){$gameArgs+='--legacy-effect-pages'}
    if($Smoke){$gameArgs+=@('--smoke',"$runDir\screenshots")}
    if($Audit){$gameArgs+='--audit'}
    if($Seconds -gt 0){$gameArgs+=@('--test-seconds',[string]$Seconds)}
    Write-Host "Gunny PC test - $($deviceProfile.name) - $($deviceProfile.width)x$($deviceProfile.height)"
    Write-Host "EXE: $gameExe"
    Write-Host "PAK: $pak"
    Write-Host "Source repo: $SourceRepo"
    Write-Host "Target: 30 FPS / 33.3 ms. Logs: $runDir"
    if($Device -ne 'pc'){
        Write-Host "Applied: one logical CPU, $($deviceProfile.totalRamMiB) MiB Windows committed-memory ceiling."
        Write-Host "Reference only: $($deviceProfile.cpu) $($deviceProfile.nominalCpuMHz) MHz; phone RAM $($deviceProfile.totalRamMiB) MiB; $($deviceProfile.gpu)."
        Write-Host 'PC CPU/GPU remain PC hardware. This is a constrained test, not cycle-accurate phone emulation.'
        Write-Host 'The Windows memory ceiling is NOT the amount of RAM available to the game on a phone.'
    }
    Write-Host 'Keys: arrows / Enter / F1 / F2; other keys follow game settings. Close game to finish.'
    Write-Host 'Optional CLI: -Effects / -Smoke / -Audit with explicit EXE and PAK.'
    Add-Type -TypeDefinition @'
using System;
using System.IO;
using System.Text;
using System.ComponentModel;
using System.Runtime.InteropServices;
public static class GunnyPcRunner {
    [StructLayout(LayoutKind.Sequential)] struct SA { public int size; public IntPtr security; [MarshalAs(UnmanagedType.Bool)] public bool inherit; }
    [StructLayout(LayoutKind.Sequential, CharSet=CharSet.Unicode)] struct SI {
        public int size; public string reserved,desktop,title; public uint x,y,width,height,xChars,yChars,fill,flags; public short show,reserved2; public IntPtr reservedPtr,input,output,error;
    }
    [StructLayout(LayoutKind.Sequential)] struct PI { public IntPtr process,thread; public uint pid,tid; }
    [StructLayout(LayoutKind.Sequential)] struct Basic {
        public long processTime,jobTime; public uint flags; public UIntPtr minWorking,maxWorking; public uint active; public UIntPtr affinity; public uint priority,scheduling;
    }
    [StructLayout(LayoutKind.Sequential)] struct IO { public ulong rOps,wOps,oOps,rBytes,wBytes,oBytes; }
    [StructLayout(LayoutKind.Sequential)] struct Extended { public Basic basic; public IO io; public UIntPtr processMemory,jobMemory,peakProcess,peakJob; }
    public sealed class Result { public uint ExitCode,ProcessId; public ulong AffinityMask,MemoryCeilingBytes,PeakCommitBytes; }
    [DllImport("kernel32.dll",CharSet=CharSet.Unicode,SetLastError=true)] static extern IntPtr CreateJobObject(IntPtr attributes,string name);
    [DllImport("kernel32.dll",SetLastError=true)] static extern bool SetInformationJobObject(IntPtr job,int info,ref Extended data,uint length);
    [DllImport("kernel32.dll",SetLastError=true)] static extern bool QueryInformationJobObject(IntPtr job,int info,out Extended data,uint length,IntPtr returned);
    [DllImport("kernel32.dll",SetLastError=true)] static extern bool AssignProcessToJobObject(IntPtr job,IntPtr process);
    [DllImport("kernel32.dll",SetLastError=true)] static extern bool GetProcessAffinityMask(IntPtr process,out UIntPtr processMask,out UIntPtr systemMask);
    [DllImport("kernel32.dll",SetLastError=true)] static extern bool SetProcessAffinityMask(IntPtr process,UIntPtr mask);
    [DllImport("kernel32.dll",CharSet=CharSet.Unicode,SetLastError=true)] static extern bool CreateProcess(string app,StringBuilder command,IntPtr processAttributes,IntPtr threadAttributes,bool inherit,uint flags,IntPtr env,string directory,ref SI si,out PI pi);
    [DllImport("kernel32.dll",CharSet=CharSet.Unicode,SetLastError=true)] static extern IntPtr CreateFile(string name,uint access,uint share,ref SA attributes,uint creation,uint flags,IntPtr template);
    [DllImport("kernel32.dll",SetLastError=true)] static extern uint ResumeThread(IntPtr thread);
    [DllImport("kernel32.dll",SetLastError=true)] static extern uint WaitForSingleObject(IntPtr handle,uint ms);
    [DllImport("kernel32.dll",SetLastError=true)] static extern bool GetExitCodeProcess(IntPtr process,out uint code);
    [DllImport("kernel32.dll",SetLastError=true)] static extern bool TerminateProcess(IntPtr process,uint code);
    [DllImport("kernel32.dll")] static extern bool CloseHandle(IntPtr handle);
    static void Check(bool ok){if(!ok)throw new Win32Exception(Marshal.GetLastWin32Error());}
    static string Quote(string arg){
        StringBuilder b=new StringBuilder("\"");int slashes=0;
        foreach(char c in arg){if(c=='\\'){slashes++;continue;}if(c=='\"'){b.Append('\\',slashes*2+1);b.Append(c);}else{b.Append('\\',slashes);b.Append(c);}slashes=0;}
        b.Append('\\',slashes*2);return b.Append('"').ToString();
    }
    public static Result Run(string exe,string[] args,string log,ulong memory,bool oneCore){
        IntPtr job=IntPtr.Zero,output=IntPtr.Zero,input=IntPtr.Zero;PI pi=new PI();bool resumed=false;
        try {
            SA sa=new SA();sa.size=Marshal.SizeOf(typeof(SA));sa.inherit=true;
            output=CreateFile(log,0x40000000,3,ref sa,2,0,IntPtr.Zero);Check(output!=new IntPtr(-1));
            input=CreateFile("NUL",0x80000000,3,ref sa,3,0,IntPtr.Zero);Check(input!=new IntPtr(-1));
            SI si=new SI();si.size=Marshal.SizeOf(typeof(SI));si.flags=0x100;si.output=si.error=output;si.input=input;
            StringBuilder command=new StringBuilder(Quote(exe));foreach(string arg in args)command.Append(' ').Append(Quote(arg));
            Check(CreateProcess(exe,command,IntPtr.Zero,IntPtr.Zero,true,0x08000004,IntPtr.Zero,Path.GetDirectoryName(exe),ref si,out pi));
            Result result=new Result();result.ProcessId=pi.pid;result.MemoryCeilingBytes=memory;
            if(oneCore){UIntPtr allowed,system;Check(GetProcessAffinityMask(pi.process,out allowed,out system));ulong mask=allowed.ToUInt64();mask=mask&(~mask+1);Check(mask!=0);Check(SetProcessAffinityMask(pi.process,new UIntPtr(mask)));result.AffinityMask=mask;}
            if(memory>0){job=CreateJobObject(IntPtr.Zero,null);Check(job!=IntPtr.Zero);Extended limits=new Extended();limits.basic.flags=0x100;limits.processMemory=new UIntPtr(memory);Check(SetInformationJobObject(job,9,ref limits,(uint)Marshal.SizeOf(typeof(Extended))));Check(AssignProcessToJobObject(job,pi.process));}
            Check(ResumeThread(pi.thread)!=0xffffffff);resumed=true;
            Check(WaitForSingleObject(pi.process,0xffffffff)==0);uint exit;Check(GetExitCodeProcess(pi.process,out exit));result.ExitCode=exit;
            if(job!=IntPtr.Zero){Extended actual;Check(QueryInformationJobObject(job,9,out actual,(uint)Marshal.SizeOf(typeof(Extended)),IntPtr.Zero));result.PeakCommitBytes=actual.peakProcess.ToUInt64();}
            return result;
        }finally{if(pi.process!=IntPtr.Zero&&!resumed)TerminateProcess(pi.process,99);if(pi.thread!=IntPtr.Zero)CloseHandle(pi.thread);if(pi.process!=IntPtr.Zero)CloseHandle(pi.process);if(job!=IntPtr.Zero)CloseHandle(job);if(output!=IntPtr.Zero&&output!=new IntPtr(-1))CloseHandle(output);if(input!=IntPtr.Zero&&input!=new IntPtr(-1))CloseHandle(input);}
    }
}
'@
    [UInt64]$memoryLimit=0;if($Device -ne 'pc'){$memoryLimit=[UInt64]$deviceProfile.totalRamMiB*1048576}
    $result=[GunnyPcRunner]::Run($gameExe,[string[]]$gameArgs,"$runDir\console.log",$memoryLimit,($Device -ne 'pc'))
    @{device=$deviceProfile;sourceRepo=$SourceRepo;gameExe=$gameExe;pak=$pak;applied=$result;peakCommitMeasured=($Device -ne 'pc');effects=[bool]$Effects;legacyEffects=[bool]$LegacyEffects;hardwareEmulation=$false;limitations='PC CPU; E6 uses PC GPU, E72 uses CPU raster. MHz/GPU are reference metadata; Windows commit differs from phone RAM';arguments=$gameArgs} | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath "$runDir\launch.json" -Encoding UTF8
    $peakText=if($Device -eq 'pc'){'not measured (unrestricted)'}else{"$([math]::Round($result.PeakCommitBytes/1MB,1)) MiB"}
    Write-Host "Finished. Exit: $($result.ExitCode); peak Windows commit: $peakText."
    # Streaming histogram keeps long play sessions bounded; paint percentiles
    # have 0.1 ms buckets up to 10 seconds, with the exact maximum separately.
    $groups=@{};$culture=[Globalization.CultureInfo]::InvariantCulture
    if(!(Test-Path -LiteralPath "$runDir\frames.csv")){throw "Game did not produce frames.csv. Exit: $($result.ExitCode). See $runDir\console.log"}
    Import-Csv -LiteralPath "$runDir\frames.csv" | ForEach-Object {
        $key=[string]$_.effects
        if(!$groups.ContainsKey($key)){$groups[$key]=@{n=0;sum=0.0;max=0.0;over=0;uploads=[long]0;decodes=[long]0;first=[double]$_.elapsed_ms;last=0;hist=(New-Object 'long[]' 100001)}}
        $g=$groups[$key];$ms=[double]::Parse($_.paint_ms,$culture);$g.n++;$g.sum+=$ms;$g.max=[math]::Max($g.max,$ms);if($ms -gt $deviceProfile.frameBudgetMs){$g.over++}
        $g.hist[[math]::Min(100000,[int][math]::Ceiling($ms*10))]++;$g.uploads+=[long]$_.upload_bytes;$g.decodes+=[long]$_.decodes;$g.last=[double]$_.elapsed_ms
    }
    $stats=@(foreach($key in ($groups.Keys | Sort-Object {[int]$_})){
        $g=$groups[$key];$sum=0;$p95=0.0;$p99=0.0;$found95=$false
        for($i=0;$i -lt $g.hist.Length;$i++){$sum+=$g.hist[$i];if(!$found95 -and $sum -ge [math]::Ceiling($g.n*.95)){$p95=$i/10.0;$found95=$true};if($sum -ge [math]::Ceiling($g.n*.99)){$p99=$i/10.0;break}}
        [PSCustomObject]@{effects=[int]$key;frames=$g.n;observedPcFps=$(if($g.last -gt $g.first){[math]::Round(($g.n-1)*1000/($g.last-$g.first),2)}else{0});meanPaintMs=[math]::Round($g.sum/$g.n,3);p95PaintMs=$p95;p99PaintMs=$p99;maxPaintMs=$g.max;paintOver33ms=$g.over;decodes=$g.decodes;uploadMiB=[math]::Round($g.uploads/1MB,3)}
    })
    @{hardwareEmulation=$false;paintPercentileResolutionMs=0.1;paintPercentileCapMs=10000;stages=$stats} | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath "$runDir\summary.json" -Encoding UTF8
    $stats | Format-Table effects,frames,observedPcFps,meanPaintMs,p95PaintMs,p99PaintMs,decodes,uploadMiB -AutoSize | Out-Host
    Write-Host "Results: $runDir"
    if($result.ExitCode -ne 0){Get-Content -LiteralPath "$runDir\console.log" -Tail 15;exit 1}
}catch{Write-Host $_.Exception.Message -ForegroundColor Red;exit 1}
