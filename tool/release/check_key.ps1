# Checks that the password in key.properties opens the keystore and that it holds the release
# certificate. Prints the fingerprint, never the password.
param(
    [string]$KeyProperties = 'E:\Repo\secrets\passwordpdf-kotlin\key.properties',
    [string]$Keystore = 'E:\Repo\secrets\passwordpdf-kotlin\upload-keystore.jks',
    [string]$Sha1 = '2C:69:F0:BA:8B:93:06:C5:1D:0F:0E:2A:66:DE:33:8F:E7:3C:83:17',
    [string]$Keytool = 'E:\Repo\flutter\jdk\bin\keytool.exe'
)
$ErrorActionPreference = 'Stop'

$values = @{}
foreach ($line in Get-Content $KeyProperties) {
    if ($line -match '^\s*(\w+)\s*=(.*)$') { $values[$Matches[1]] = $Matches[2].Trim() }
}

# The password is passed in the environment, so it never appears in a command line.
$env:PPDF_STORE_PASSWORD = $values['storePassword']
# Java writes notes to stderr, which must not count as a failure.
$ErrorActionPreference = 'Continue'
try {
    $listing = & $Keytool -list -v -keystore $Keystore -alias $values['keyAlias'] -storepass:env PPDF_STORE_PASSWORD
    $code = $LASTEXITCODE
    $ErrorActionPreference = 'Stop'
} finally {
    Remove-Item Env:PPDF_STORE_PASSWORD -ErrorAction SilentlyContinue
}
if ($code -ne 0) { throw 'The keystore did not open: wrong password or alias.' }

$found = ($listing | Select-String 'SHA1:\s*([0-9A-F:]{59})').Matches
if (-not $found) { throw 'No certificate fingerprint found.' }
$found = $found[0].Groups[1].Value
if ($found -ne $Sha1) { throw "Different certificate: $found" }
Write-Host "Password and certificate are correct ($found)."
