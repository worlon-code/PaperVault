# Build environment. Dot-source in PowerShell: . D:\Repo\PaperVault\tool\env.ps1
# The JDK and Android SDK are shared with another project and only read.
$root = 'E:\Repo\PaperVault-build'
$shared = 'E:\Repo\flutter'

$env:JAVA_HOME = "$shared\jdk"
$env:ANDROID_HOME = $env:ANDROID_SDK_ROOT = "$shared\android"
$env:ANDROID_USER_HOME = "$root\android-user"
$env:GRADLE_USER_HOME = "$root\gradle"
$env:RUSTUP_HOME = "$root\rustup"
$env:CARGO_HOME = "$root\cargo"
$env:CARGO_TARGET_DIR = "$root\cargo-target"
$env:TEMP = $env:TMP = "$root\tmp"
$env:APPDATA = "$root\appdata\Roaming"
$env:LOCALAPPDATA = "$root\appdata\Local"
foreach ($d in $env:ANDROID_USER_HOME, $env:GRADLE_USER_HOME, $env:TEMP, $env:APPDATA, $env:LOCALAPPDATA) {
    New-Item -ItemType Directory -Force $d | Out-Null
}
# Java ignores TEMP for some files, so point it at E: too.
$env:JAVA_TOOL_OPTIONS = "-Djava.io.tmpdir=$root\tmp -Duser.home=$root\home"
New-Item -ItemType Directory -Force "$root\home" | Out-Null

$env:PPDF_KEY_PROPERTIES = 'E:\Repo\secrets\PaperVault\key.properties'
$env:Path = "$shared\jdk\bin;$shared\android\platform-tools;$env:Path"
