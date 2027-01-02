# Unpacks the crates of a Cargo.lock into CARGO_HOME ahead of cargo.
# Only needed when CARGO_HOME is on a drive that cannot hold file dates before 1980 (exFAT):
# cargo fails there with "failed to set mtime". Cargo skips a crate that is already unpacked.
param(
    [Parameter(Mandatory)][string]$LockFile
)
$ErrorActionPreference = 'Stop'
if (-not $env:CARGO_HOME) { throw 'Set CARGO_HOME first (tool\env.ps1 does).' }
$registry = "$env:CARGO_HOME\registry"
$index = 'index.crates.io-1949cf8c6b5b557f'
$cache = "$registry\cache\$index"
$source = "$registry\src\$index"
New-Item -ItemType Directory -Force $cache, $source | Out-Null

$text = Get-Content -Raw $LockFile
$crates = foreach ($block in $text -split '\[\[package\]\]') {
    if ($block -match 'source = "registry\+' -and
        $block -match '(?m)^name = "([^"]+)"' ) {
        $name = $Matches[1]
        $null = $block -match '(?m)^version = "([^"]+)"'
        $version = $Matches[1]
        $null = $block -match '(?m)^checksum = "([^"]+)"'
        [pscustomobject]@{ Id = "$name-$version"; Name = $name; Sum = $Matches[1] }
    }
}

# Download what is missing, many at a time.
$missing = @($crates | Where-Object { -not (Test-Path "$cache\$($_.Id).crate") })
if ($missing.Count) {
    Write-Host "Downloading $($missing.Count) crates"
    $config = "$env:TEMP\crates.curl"
    $lines = foreach ($c in $missing) {
        "url = `"https://static.crates.io/crates/$($c.Name)/$($c.Id).crate`""
        "output = `"$("$cache\$($c.Id).crate" -replace '\\', '/')`""
    }
    [IO.File]::WriteAllLines($config, $lines)
    curl.exe --fail --silent --show-error --location --parallel --parallel-max 16 --retry 3 -K $config
    if ($LASTEXITCODE) { throw "curl failed with code $LASTEXITCODE" }
}

$done = 0
foreach ($c in $crates) {
    $target = "$source\$($c.Id)"
    $ok = "$target\.cargo-ok"
    if ((Test-Path $ok) -and (Get-Item $ok).Length -gt 0) { continue }
    $file = "$cache\$($c.Id).crate"
    if ((Get-FileHash $file -Algorithm SHA256).Hash -ne $c.Sum) { throw "Wrong checksum: $file" }
    if (Test-Path $target) { Remove-Item -Recurse -Force $target }
    # -m leaves the stored dates out.
    & "$env:SystemRoot\System32\tar.exe" -xmzf $file -C $source
    if ($LASTEXITCODE) { throw "Could not unpack $file" }
    [IO.File]::WriteAllText($ok, '{"v":1}')
    $done++
}
Write-Host "Unpacked $done of $($crates.Count) crates"
