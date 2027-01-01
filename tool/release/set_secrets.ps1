# Adds the four signing secrets to the GitHub repo. Run it yourself: you sign in to GitHub in the
# browser. No secret is printed or saved by this script.
param(
    [string]$Repo = 'worlon-code/passwordpdf-kotlin',
    [string]$KeyProperties = 'E:\Repo\secrets\passwordpdf-kotlin\key.properties',
    [string]$Keystore = 'E:\Repo\secrets\passwordpdf-kotlin\upload-keystore.jks',
    [string]$ToolDir = 'E:\Repo\passwordpdf-kotlin-build\gh'
)
$ErrorActionPreference = 'Stop'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$ProgressPreference = 'SilentlyContinue'

foreach ($file in $KeyProperties, $Keystore) { if (-not (Test-Path $file)) { throw "Not found: $file" } }

# GitHub's command line tool, kept on E: and checked against the checksum published with it.
$gh = "$ToolDir\bin\gh.exe"
if (-not (Test-Path $gh)) {
    Write-Host 'Downloading the GitHub CLI from github.com/cli/cli ...'
    New-Item -ItemType Directory -Force $ToolDir | Out-Null
    $release = Invoke-RestMethod 'https://api.github.com/repos/cli/cli/releases/latest'
    $zip = $release.assets | Where-Object { $_.name -like '*_windows_amd64.zip' }
    $sums = $release.assets | Where-Object { $_.name -like '*_checksums.txt' }
    Invoke-WebRequest $zip.browser_download_url -OutFile "$ToolDir\gh.zip" -UseBasicParsing
    Invoke-WebRequest $sums.browser_download_url -OutFile "$ToolDir\checksums.txt" -UseBasicParsing
    $line = Select-String -Path "$ToolDir\checksums.txt" -SimpleMatch $zip.name
    $wanted = ($line.Line -split '\s+')[0]
    if ((Get-FileHash "$ToolDir\gh.zip" -Algorithm SHA256).Hash -ne $wanted) { throw 'Download checksum does not match.' }
    Expand-Archive "$ToolDir\gh.zip" $ToolDir -Force
    Remove-Item "$ToolDir\gh.zip", "$ToolDir\checksums.txt"
}

$values = @{}
foreach ($line in Get-Content $KeyProperties) {
    if ($line -match '^\s*(\w+)\s*=(.*)$') { $values[$Matches[1]] = $Matches[2].Trim() }
}
foreach ($name in 'storePassword', 'keyPassword', 'keyAlias') {
    if (-not $values[$name]) { throw "$name is missing from $KeyProperties" }
}


# Nothing is uploaded unless the password opens the keystore and the certificate is the release one.
& "$PSScriptRoot\check_key.ps1" -KeyProperties $KeyProperties -Keystore $Keystore

$env:GH_CONFIG_DIR = "$ToolDir\config"
# Secrets go to gh on standard input, so they never appear in a command line.
$OutputEncoding = New-Object System.Text.UTF8Encoding $false

Write-Host 'Sign in to GitHub as the owner of the repo.'
& $gh auth login --hostname github.com --git-protocol https --web
if ($LASTEXITCODE -ne 0) { throw 'Sign-in did not finish.' }

try {
    $secrets = [ordered]@{
        ANDROID_STORE_PASSWORD  = $values['storePassword']
        ANDROID_KEY_PASSWORD    = $values['keyPassword']
        ANDROID_KEY_ALIAS       = $values['keyAlias']
        ANDROID_KEYSTORE_BASE64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($Keystore))
    }
    foreach ($name in $secrets.Keys) {
        $secrets[$name] | & $gh secret set $name --repo $Repo
        if ($LASTEXITCODE -ne 0) { throw "Could not set $name." }
    }
    Write-Host "`nSecrets now on ${Repo}:"
    & $gh secret list --repo $Repo
} finally {
    Write-Host "`nSigning this tool out of GitHub."
    & $gh auth logout --hostname github.com
}
