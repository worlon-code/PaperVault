# Build environment. Dot-source in PowerShell from your own checkout:
#   . D:\Repo\PaperVault-<track>\tool\env.ps1
# Each checkout gets its own build, Gradle and temp folders on E:, so agents can build at the
# same time. The JDK, SDK and NDK are shared with another project and only read.
$repo = Split-Path $PSScriptRoot
$track = if ((Split-Path $repo -Leaf) -match '^PaperVault-(.+)$') { $Matches[1] } else { 'main' }
$root = "E:\Repo\PaperVault-build\$track"
$common = 'E:\Repo\PaperVault-build\common'
$shared = 'E:\Repo\flutter'

$env:PPV_TRACK = $track
$env:PPV_BUILD = $root
$env:JAVA_HOME = "$shared\jdk"
$env:ANDROID_HOME = $env:ANDROID_SDK_ROOT = "$shared\android"
$env:ANDROID_NDK_HOME = "$shared\android\ndk\28.2.13676358"
$env:ANDROID_USER_HOME = "$root\android-user"
$env:GRADLE_USER_HOME = "$root\gradle"
# Rust is installed once for all tracks; each builds into its own folder.
$env:RUSTUP_HOME = "$common\rustup"
$env:CARGO_HOME = "$common\cargo"
$env:CARGO_TARGET_DIR = "$root\cargo-target"
$env:TEMP = $env:TMP = "$root\tmp"
$env:APPDATA = "$root\appdata\Roaming"
$env:LOCALAPPDATA = "$root\appdata\Local"
foreach ($d in $env:ANDROID_USER_HOME, $env:GRADLE_USER_HOME, $env:RUSTUP_HOME, $env:CARGO_HOME, $env:TEMP, $env:APPDATA, $env:LOCALAPPDATA, "$root\home") {
    New-Item -ItemType Directory -Force $d | Out-Null
}
# One debug key for all tracks, so that Google sign-in needs only one debug client.
if ((Test-Path "$common\debug.keystore") -and -not (Test-Path "$env:ANDROID_USER_HOME\debug.keystore")) {
    Copy-Item "$common\debug.keystore" "$env:ANDROID_USER_HOME\debug.keystore"
}
# Java ignores TEMP for some files, so point it at E: too.
$env:JAVA_TOOL_OPTIONS = "-Djava.io.tmpdir=$root\tmp -Duser.home=$root\home"

$env:PPDF_KEY_PROPERTIES = 'E:\Repo\secrets\PaperVault\key.properties'
$env:Path = "$env:CARGO_HOME\bin;$shared\jdk\bin;$shared\android\platform-tools;$env:Path"
Write-Host "PaperVault track '$track', building in $root"
