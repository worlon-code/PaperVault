# Copies this checkout to its own folder on E: for building. The destination mirrors the source,
# so files removed from the source are removed there too. Build folders are left alone.
$ErrorActionPreference = 'Stop'
$source = Split-Path $PSScriptRoot
$track = if ((Split-Path $source -Leaf) -match '^PaperVault-(.+)$') { $Matches[1] } else { 'main' }
$target = "E:\Repo\PaperVault-build\$track\src"

robocopy $source $target /MIR /XD .git .gradle .kotlin .idea build /XF .git local.properties key.properties *.jks /NFL /NDL /NJH /NP
# Robocopy uses 0 to 7 for success.
if ($LASTEXITCODE -ge 8) { throw "Copy failed with code $LASTEXITCODE" }
$global:LASTEXITCODE = 0
