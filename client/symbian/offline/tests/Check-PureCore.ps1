param([string]$Workspace='D:\gunny\e6-native')
$ErrorActionPreference='Stop'
$qt=Join-Path $Workspace 'sdk/Desktop/Qt/4.8.1/mingw'
$compiler=Join-Path $Workspace 'sdk/mingw/bin/g++.exe'
$native=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../native'))
$out=Join-Path $Workspace 'tmp/pure-core-check';New-Item -ItemType Directory -Force $out | Out-Null
$env:PATH="$qt/bin;$Workspace/sdk/mingw/bin;$env:PATH"
foreach($name in @('NativeKeyboardCheck','RawKeyBridgeCheck','CounterMathCheck','CpuBlitCheck')){
    & $compiler -O2 '-I' $native '-I' "$qt/include" '-L' "$qt/lib" (Join-Path $PSScriptRoot "$name.cpp") -lQtGui4 -lQtCore4 -o "$out/$name.exe"
    if($LASTEXITCODE -ne 0){throw "Compile failed: $name"}
    & "$out/$name.exe"
    if($LASTEXITCODE -ne 0){throw "Failed: $name"}
}
& $compiler -O2 '-I' $native '-I' "$qt/include" "$PSScriptRoot/PureCoreCheck.cpp" "$native/pure/pure_types.cpp" "$native/pure/pure_png.cpp" '-L' "$qt/lib" -lQtGui4 -lQtCore4 -o "$out/PureCoreCheck.exe"
if($LASTEXITCODE -ne 0){throw 'Compile failed: PureCoreCheck'}
foreach($device in @('offline','offline-e72')){
    $assets=Join-Path $Workspace "work/$device/assets"
    if(!(Test-Path -LiteralPath $assets)){throw "Build assets first: $assets"}
    & "$out/PureCoreCheck.exe" $assets
    if($LASTEXITCODE -ne 0){throw "Pixel comparison failed: $device"}
}
