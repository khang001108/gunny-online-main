param(
    [ValidateSet('desktop','symbian')][string]$Platform='symbian',
    [ValidateSet('e6','e72')][string]$Device='e6',
    [string]$Workspace='D:\gunny\e6-native',
    [string]$Python='python',
    [string]$Seed='',
    [string]$DesktopWorkRoot='',
    [switch]$BuildOnly,
    [switch]$Launch,
    [switch]$NoCache,
    [switch]$VerboseBuild,
    [switch]$LegacyQt
)
$ErrorActionPreference='Stop'
$nativeWorkspace=[IO.Path]::GetFullPath($Workspace)
$repoRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..\..'))
$env:TEMP=Join-Path $nativeWorkspace 'tmp'
$env:TMP=$env:TEMP
New-Item -ItemType Directory -Force -Path $env:TEMP | Out-Null
$sdkRoot=Join-Path $nativeWorkspace 'sdk'
$make=Join-Path $sdkRoot 'mingw\bin\mingw32-make.exe'
if($Platform -eq 'symbian'){
    if($Device -eq 'e72'){
        & $Python "$PSScriptRoot\prepare_e72_sdk.py" --workspace $nativeWorkspace
        if($LASTEXITCODE -ne 0){throw 'Không chuẩn bị được SDK Qt 4.6.3 cho E72.'}
    }
    $env:QTDIR=if($Device -eq 'e72'){Join-Path $nativeWorkspace 'sdk112\Symbian\SDKs\Symbian1Qt463'}else{Join-Path $sdkRoot 'Symbian\SDKs\Symbian3Qt474'}
    $env:EPOCROOT=$env:QTDIR.Substring(2).Replace('/','\')+'\'
    $env:SBS_HOME=Join-Path $sdkRoot 'Symbian\tools\sbs'
    $env:SBS_GCCE441BIN=Join-Path $sdkRoot 'Symbian\tools\gcce4\bin'
    $env:SBS_CYGWIN17=Join-Path $env:SBS_HOME 'win32\cygwin'
    $env:SBS_CYGWIN_TMP=$env:TEMP
    $env:PATH="$env:QTDIR\bin;$env:QTDIR\epoc32\tools;$sdkRoot\Symbian\tools\perl\bin;$env:SBS_HOME\bin;$env:SBS_GCCE441BIN;$sdkRoot\mingw\bin;$env:PATH"
}else{
    $env:QTDIR=Join-Path $sdkRoot 'Desktop\Qt\4.8.1\mingw'
    $env:QT_PLUGIN_PATH=Join-Path $env:QTDIR 'plugins'
    $env:PATH="$env:QTDIR\bin;$sdkRoot\mingw\bin;$env:PATH"
}
$qmake=Join-Path $env:QTDIR 'bin\qmake.exe'
if(!(Test-Path -LiteralPath $qmake)){throw "Chưa có SDK Qt4 tương ứng trong $sdkRoot"}
$jcgo=Join-Path $nativeWorkspace 'tools\aot\JCGO-master'
$tinygc=Join-Path $nativeWorkspace 'tools\aot\tinygc-master'
if(!(Test-Path -LiteralPath "$jcgo\jcgo.jar")){
    & $Python "$PSScriptRoot\bootstrap_tools.py" --workspace $nativeWorkspace
    if($LASTEXITCODE -ne 0){throw 'Không chuẩn bị được bộ biên dịch AOT.'}
}
if(!$Seed){$Seed=Join-Path $repoRoot "public\downloads\$Device.zip"}
$workName=if($Device -eq 'e72'){'offline-e72'}else{'offline'}
if($DesktopWorkRoot -and $Platform -ne 'desktop'){throw '-DesktopWorkRoot is desktop only.'}
$assetsWork=if($DesktopWorkRoot){Join-Path ([IO.Path]::GetFullPath($DesktopWorkRoot)) $workName}else{Join-Path $nativeWorkspace "work\$workName"}
$work=if($Platform -eq 'symbian'){Join-Path $nativeWorkspace "work\$workName-symbian"}else{$assetsWork}
$buildArgs=@("$PSScriptRoot\build_offline.py",'--device',$Device,'--work-dir',$work,'--jcgo',$jcgo,'--tinygc',$tinygc,'--qmake',$qmake,'--make',$make,'--seed',$Seed,'--asset-dir',"$assetsWork\assets")
if($Platform -eq 'symbian'){$buildArgs+='--symbian'}
if($NoCache){$buildArgs+='--no-cache'}
if($VerboseBuild){$buildArgs+='--verbose'}
if($LegacyQt){$buildArgs+='--legacy-qt'}
& $Python @buildArgs
if($LASTEXITCODE -ne 0){throw 'Build native thất bại.'}
if($Platform -eq 'symbian' -and !$BuildOnly){
    $packageArgs=@("$PSScriptRoot\package_offline.py",'--workspace',$nativeWorkspace,'--device',$Device)
    if($NoCache){$packageArgs+='--no-cache'}
    & $Python @packageArgs
    if($LASTEXITCODE -ne 0){throw 'Không đóng gói được bản native.'}
}elseif($Launch -and $Platform -eq 'desktop'){$binary=if($Device -eq 'e72'){'GunnyE72.exe'}else{'GunnyOffline.exe'};& "$work\$binary" --pak "$work\game.pak" --profile "$work\profile"}
