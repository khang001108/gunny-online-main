param(
    [Parameter(Mandatory=$true)][string]$EmulatorRoot,
    [ValidateSet('e6','e72','both')][string]$Device='both',
    [string]$ReleaseDir=$PSScriptRoot,
    [string]$E6Rom='RM-609',
    [string]$E72Rom='RM-632',
    [switch]$CheckOnly
)
$ErrorActionPreference='Stop'
$emulatorFolder=[IO.Path]::GetFullPath($EmulatorRoot)
$releaseFolder=[IO.Path]::GetFullPath($ReleaseDir)
$emulatorExe=Join-Path $emulatorFolder 'eka2l1_qt.exe'
if(!(Test-Path -LiteralPath $emulatorExe)){throw 'Khong tim thay eka2l1_qt.exe trong thu muc da chon.'}
if(!$CheckOnly -and (Get-CimInstance Win32_Process -Filter "Name='eka2l1_qt.exe'" | Where-Object {$_.ExecutablePath -eq $emulatorExe})){
    throw 'Dong EKA2L1 truoc khi cap nhat bo cai.'
}
$devicesText=[IO.File]::ReadAllText((Join-Path $emulatorFolder 'data\devices.yml'))
function Device-Root([string]$rom){
    if($rom -notmatch '^RM-[0-9]+$'){throw 'Ma ROM khong hop le.'}
    $section=[regex]::Match($devicesText,'(?ms)^'+[regex]::Escape($rom)+':\s*\r?\n(.*?)(?=^\S|\z)')
    if(!$section.Success){throw "Chua cai ROM $rom trong EKA2L1."}
    $drives=Join-Path $emulatorFolder 'data\drives'
    if($section.Groups[1].Value -match 'isolated-drives:\s*true'){$drives=Join-Path $drives $rom.ToLowerInvariant()}
    return $drives
}
function Bytes-Hash([byte[]]$bytes){
    $hasher=[Security.Cryptography.SHA256]::Create()
    try{return ([BitConverter]::ToString($hasher.ComputeHash($bytes))).Replace('-','').ToLowerInvariant()}
    finally{$hasher.Dispose()}
}
$targets=if($Device -eq 'both'){@('e6','e72')}else{@($Device)}
$jobs=@()
foreach($targetDevice in $targets){
    $rom=if($targetDevice -eq 'e6'){$E6Rom}else{$E72Rom}
    $driveRoot=Device-Root $rom
    $sisName=if($targetDevice -eq 'e6'){'GunnyE6Offline.sisx'}else{'GunnyE72.sisx'}
    $exeName=if($targetDevice -eq 'e6'){'GunnyOffline.exe'}else{'GunnyE72.exe'}
    $manifestName=if($targetDevice -eq 'e6'){'manifest-native.json'}else{'manifest-native-e72.json'}
    $sis=Join-Path $releaseFolder $sisName
    if(!(Test-Path -LiteralPath $sis)){throw 'Thieu bo cai: '+$sis}
    $nativeInfo=Get-Content -LiteralPath (Join-Path $releaseFolder $manifestName) -Raw | ConvertFrom-Json
    if((Get-FileHash -LiteralPath $sis -Algorithm SHA256).Hash.ToLowerInvariant() -ne $nativeInfo.sisx_sha256){throw 'Sai checksum SISX.'}
    $externalPak=$null
    if($nativeInfo.pak_embedded -eq $false){
        $expectedFolder=if($targetDevice -eq 'e6'){'GunnyOffline'}else{'GunnyOfflineE72'}
        $expectedPath='data/'+$expectedFolder+'/game.pak'
        if($nativeInfo.pak_archive_path -ne $expectedPath){throw 'Sai duong dan PAK.'}
        $externalPak=Join-Path $releaseFolder ($expectedPath.Replace('/','\'))
        if(!(Test-Path -LiteralPath $externalPak)){throw 'Thieu PAK: '+$externalPak}
        if((Get-FileHash -LiteralPath $externalPak -Algorithm SHA256).Hash.ToLowerInvariant() -ne $nativeInfo.pak.sha256){throw 'Sai checksum PAK.'}
    }
    $jobs+=@{Device=$targetDevice;Rom=$rom;Root=$driveRoot;Sis=$sis;Exe=$exeName;Info=$nativeInfo;Pak=$externalPak}
}
if(($jobs | Where-Object {$_.Device -eq 'e72' -and $_.Info.qt_framework_required}).Count -gt 0){
    $driveRoot=Device-Root $E72Rom
    $cDrive=[IO.Path]::GetFullPath((Join-Path $driveRoot 'c'))
    $runtime=Join-Path $releaseFolder 'runtime\eka-qt463-fp2.zip'
    if(!(Test-Path -LiteralPath $runtime)){throw 'Thieu runtime\eka-qt463-fp2.zip. Hay giai nen day du e72-native.zip.'}
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $archive=[IO.Compression.ZipFile]::OpenRead($runtime)
    try{
        $manifestEntry=$archive.GetEntry('manifest.json');if(!$manifestEntry){throw 'Thieu chi muc Qt.'}
        $reader=New-Object IO.StreamReader($manifestEntry.Open())
        try{$manifest=$reader.ReadToEnd() | ConvertFrom-Json}finally{$reader.Dispose()}
        if($manifest.version -ne '4.6.3' -or $manifest.platform -ne 'S60 FP2' -or @($manifest.files.PSObject.Properties).Count -ne 38){throw 'Sai bo Qt FP2.'}
        $pending=@()
        foreach($property in $manifest.files.PSObject.Properties){
            $relative=$property.Name
            if($relative -notmatch '^(sys/bin/|resource/|private/)' -or $relative.Contains(':') -or $relative.Split('/') -contains '..'){throw 'Duong dan Qt khong hop le.'}
            $target=[IO.Path]::GetFullPath((Join-Path $cDrive $relative.Replace('/','\')))
            if(!$target.StartsWith($cDrive+'\',[StringComparison]::OrdinalIgnoreCase)){throw 'Duong dan Qt nam ngoai o C gia lap.'}
            $entry=$archive.GetEntry('files/'+$relative);if(!$entry){throw 'Thieu file Qt: '+$relative}
            $memory=New-Object IO.MemoryStream;$stream=$entry.Open()
            try{$stream.CopyTo($memory);$bytes=$memory.ToArray()}finally{$stream.Dispose();$memory.Dispose()}
            if((Bytes-Hash $bytes) -ne $property.Value){throw 'Sai checksum Qt: '+$relative}
            if(Test-Path -LiteralPath $target){
                if((Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash.ToLowerInvariant() -ne $property.Value){throw 'Da co Qt khac, khong ghi de thu vien: '+$target}
            }else{$pending+=@{Target=$target;Bytes=$bytes}}
        }
        if(!$CheckOnly){foreach($file in $pending){[IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($file.Target)) | Out-Null;[IO.File]::WriteAllBytes($file.Target,$file.Bytes)}}
        Write-Host ('Qt FP2: '+$pending.Count+' file can bo sung; thu vien goc duoc giu nguyen.')
    }finally{$archive.Dispose()}
}
foreach($job in $jobs){
    $targetDevice=$job.Device;$rom=$job.Rom;$driveRoot=$job.Root;$sis=$job.Sis;$exeName=$job.Exe;$nativeInfo=$job.Info
    if(!$CheckOnly){
        $process=Start-Process -FilePath $emulatorExe -WorkingDirectory $emulatorFolder -WindowStyle Hidden -Wait -PassThru -ArgumentList @('--device',$rom,'--install',('"'+$sis+'"'))
        $process.Refresh()
        $found=$false
        foreach($drive in @('e','c')){
            $installed=Join-Path $driveRoot ($drive+'\sys\bin\'+$exeName)
            $dataFolder=if($targetDevice -eq 'e6'){'GunnyOffline'}else{'GunnyOfflineE72'}
            $pak=Join-Path $driveRoot ($drive+'\data\'+$dataFolder+'\game.pak')
            $icon=Join-Path $driveRoot ($drive+'\resource\apps\'+[IO.Path]::GetFileNameWithoutExtension($exeName)+'.mif')
            $launcherOk=$true
            if($nativeInfo.launcher){
                if($nativeInfo.launcher.file -ne 'GunnyE72Start.exe'){throw 'Sai ten launcher E72.'}
                $launcher=Join-Path $driveRoot ($drive+'\sys\bin\'+$nativeInfo.launcher.file)
                $launcherOk=(Test-Path -LiteralPath $launcher) -and
                    (Get-FileHash -LiteralPath $launcher -Algorithm SHA256).Hash.ToLowerInvariant() -eq $nativeInfo.launcher.sha256
            }

            if($job.Pak -and (Test-Path -LiteralPath $installed) -and
                (Get-FileHash -LiteralPath $installed -Algorithm SHA256).Hash.ToLowerInvariant() -eq $nativeInfo.arm_exe_sha256){
                if(!(Test-Path -LiteralPath $pak) -or (Get-FileHash -LiteralPath $pak -Algorithm SHA256).Hash.ToLowerInvariant() -ne $nativeInfo.pak.sha256){
                    [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($pak)) | Out-Null
                    Copy-Item -LiteralPath $job.Pak -Destination $pak -Force
                }
            }
            if($launcherOk -and (Test-Path -LiteralPath $installed) -and (Test-Path -LiteralPath $pak) -and (Test-Path -LiteralPath $icon) -and
                (Get-FileHash -LiteralPath $installed -Algorithm SHA256).Hash.ToLowerInvariant() -eq $nativeInfo.arm_exe_sha256 -and
                (Get-FileHash -LiteralPath $pak -Algorithm SHA256).Hash.ToLowerInvariant() -eq $nativeInfo.pak.sha256 -and
                (Get-FileHash -LiteralPath $icon -Algorithm SHA256).Hash.ToLowerInvariant() -eq $nativeInfo.icon_mif_sha256){$found=$true}
        }
        # Some EKA CLI builds return a nonzero/null status after reporting
        # Installation done. Verify the deployed bytes rather than that status.
        if(!$found){throw ('Chua du file game/PAK/icon moi sau khi cai SISX (exit '+$process.ExitCode+'). Xem EKA2L1.log.')}
    }
    Write-Host ($targetDevice.ToUpperInvariant()+': '+$rom+' - '+$(if($CheckOnly){'kiem tra thanh cong'}else{'da cai bo moi'}))
}
