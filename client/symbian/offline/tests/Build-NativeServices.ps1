param([ValidateSet('e6','e72')][string]$Device='e72',[string]$Workspace='D:\gunny\e6-native')
$ErrorActionPreference='Stop'
$work=Join-Path $Workspace "work\native-services-$Device"
New-Item -ItemType Directory -Force -Path $work | Out-Null
$env:QTDIR=Join-Path $Workspace $(if($Device -eq 'e72'){'sdk112\Symbian\SDKs\Symbian1Qt463'}else{'sdk\Symbian\SDKs\Symbian3Qt474'})
$env:EPOCROOT=$env:QTDIR.Substring(2).Replace('/','\')+'\'
$sdkRoot=Join-Path $Workspace 'sdk'
$env:SBS_HOME=Join-Path $sdkRoot 'Symbian\tools\sbs'
$env:SBS_GCCE441BIN=Join-Path $sdkRoot 'Symbian\tools\gcce4\bin'
$env:SBS_CYGWIN17=Join-Path $env:SBS_HOME 'win32\cygwin'
$env:TEMP=Join-Path $Workspace 'tmp';$env:TMP=$env:TEMP;$env:SBS_CYGWIN_TMP=$env:TEMP
$env:PATH="$env:QTDIR\epoc32\tools;$sdkRoot\Symbian\tools\perl\bin;$env:SBS_HOME\bin;$env:SBS_GCCE441BIN;$sdkRoot\mingw\bin;$env:PATH"
Copy-Item "$PSScriptRoot\SymbianServicesCheck.cpp" $work -Force
foreach($name in @('symbian_file','symbian_clock','symbian_timer','symbian_tcp','symbian_audio')){
    Copy-Item "$PSScriptRoot\..\native\$name.cpp" $work -Force
    Copy-Item "$PSScriptRoot\..\native\$name.h" $work -Force
}
foreach($name in @('counter_math.h','native_keyboard.h','armv5_divide.c')){Copy-Item "$PSScriptRoot\..\native\$name" $work -Force}
$(if($Device -eq 'e72'){'#define GUNNY_WIDTH 320'}else{'#define GUNNY_WIDTH 640'}) | Set-Content "$work\gunny_profile.h" -Encoding Ascii
@'
TARGET GunnyPlatformProbe.exe
TARGETTYPE EXE
UID 0x1000007A 0xE1247930
SECUREID 0xE1247930
CAPABILITY ReadUserData WriteUserData NetworkServices
EPOCHEAPSIZE 0x100000 0x800000
EPOCSTACKSIZE 0x40000
SOURCEPATH .
SOURCE SymbianServicesCheck.cpp symbian_file.cpp symbian_clock.cpp symbian_timer.cpp symbian_tcp.cpp symbian_audio.cpp armv5_divide.c
USERINCLUDE .
SYSTEMINCLUDE /epoc32/include /epoc32/include/stdapis /epoc32/include/stdapis/stlport /epoc32/include/mw /epoc32/include/platform /epoc32/include/platform/mw
LIBRARY euser.lib efsrv.lib esock.lib insock.lib hal.lib mediaclientaudio.lib libc.lib libstdcppv5.lib libm.lib
LINKEROPTION GCCE --target1-abs
ARMFPU softvfp
'@ | Set-Content "$work\probe.mmp" -Encoding Ascii
$mmp=Get-Content "$work\probe.mmp" -Raw
if($Device -eq 'e72'){$mmp=$mmp.Replace('libstdcppv5.lib','libstdcpp.lib')}
else{$mmp=$mmp.Replace('LINKEROPTION GCCE --target1-abs','')}
if(Test-Path "$env:QTDIR\epoc32\include\stdapis\stlportv5"){$mmp=$mmp.Replace('/stdapis/stlport ','/stdapis/stlportv5 ')}
$mmp | Set-Content "$work\probe.mmp" -Encoding Ascii
"PRJ_MMPFILES`nprobe.mmp" | Set-Content "$work\bld.inf" -Encoding Ascii
$buildArgs=@('-b',"$work\bld.inf",'-c','arm.v5.urel.gcce4_4_1')
if($Device -eq 'e72'){
    @'
<build xmlns="http://symbian.com/xml/build"><var name="e72_runtime"><set name="USER_STATIC_RUNTIME_LIB" value="usrt2_2.lib"/><set name="USER_STATIC_RUNTIME_LIB_NESTED_EXCEPTIONS" value="usrt_nx_2_2.lib"/></var></build>
'@ | Set-Content "$work\runtime.xml" -Encoding Ascii
    $buildArgs=@('-b',"$work\bld.inf","--configpath=$work",'-c','arm.v5.urel.gcce4_4_1.e72_runtime')
}
$ErrorActionPreference='Continue'
& "$env:SBS_HOME\bin\sbs.bat" @buildArgs *> "$work\build.log"
$buildExit=$LASTEXITCODE
$ErrorActionPreference='Stop'
if($buildExit -ne 0){Get-Content "$work\build.log" -Tail 80;throw 'Native service probe build failed.'}
$exe=Join-Path $env:QTDIR 'epoc32\release\armv5\urel\GunnyPlatformProbe.exe'
$inspection=& "$env:QTDIR\epoc32\tools\elf2e32.exe" "--e32input=$exe" '--dump=hi'
$inspection | Set-Content "$work\arm-imports.txt"
if($inspection -match '(?i)Qt(Core|Gui|OpenGL)|phonon'){throw 'Qt import leaked into standalone service probe.'}
Write-Output "PASS: native service probe built with no Qt/Phonon imports: $exe"
