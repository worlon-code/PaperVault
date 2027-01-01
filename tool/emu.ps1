# Starts this track's own emulator (creating it the first time) and points adb at it.
#   D:\Repo\PaperVault-<track>\tool\emu.ps1          start
#   D:\Repo\PaperVault-<track>\tool\emu.ps1 -Create  only create it
# Never use the physical phone, or ports 5570, 5580 and 5590: other work uses them.
param([switch]$Create, [int]$Memory = 3072)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\env.ps1"
$sdk = 'E:\Repo\passwordpdf-build\emu\sdk'   # emulator and system image, only read
$number = if ($env:PPV_TRACK -match '^(\d+)') { [int]$Matches[1] } else { 20 }
$port = 5600 + 2 * $number
$name = "ppv-$env:PPV_TRACK"
$env:ANDROID_HOME = $env:ANDROID_SDK_ROOT = $sdk
$env:ANDROID_EMULATOR_HOME = $env:ANDROID_USER_HOME
$env:ANDROID_AVD_HOME = "$env:PPV_BUILD\avd"
New-Item -ItemType Directory -Force $env:ANDROID_AVD_HOME | Out-Null

if (-not (Test-Path "$env:ANDROID_AVD_HOME\$name.ini")) {
    # Java writes notes to stderr, which must not count as a failure.
    $ErrorActionPreference = 'Continue'
    'no' | & "$sdk\cmdline-tools\latest\bin\avdmanager.bat" create avd -n $name -k 'system-images;android-36;google_apis;x86_64' -d pixel_6
    $code = $LASTEXITCODE
    $ErrorActionPreference = 'Stop'
    if ($code) { throw 'Could not create the emulator.' }
}
if ($Create) { Write-Host "Created $name; it will use port $port."; return }

$free = (Get-CimInstance Win32_OperatingSystem).FreePhysicalMemory / 1MB
if ($free -lt $Memory / 1024 + 1) { throw "Only $([math]::Round($free,1)) GB of memory is free. Wait for another emulator or build to finish." }
Start-Process "$sdk\emulator\emulator.exe" -ArgumentList '-avd', $name, '-port', $port, '-no-snapshot-save', '-memory', $Memory
$env:ANDROID_SERIAL = "emulator-$port"
Write-Host "Starting $name on $env:ANDROID_SERIAL. Build for x86_64."
