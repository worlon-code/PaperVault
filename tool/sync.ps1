# Copies the source to E: for building. The destination mirrors the source, so files
# removed from the source are removed there too. Build folders are left alone.
$ErrorActionPreference = 'Stop'
$source = Split-Path $PSScriptRoot
$target = 'E:\Repo\passwordpdf-kotlin-build\src'

robocopy $source $target /MIR /XD .git .gradle .kotlin .idea build /XF local.properties key.properties *.jks /NFL /NDL /NJH /NP
# Robocopy uses 0 to 7 for success.
if ($LASTEXITCODE -ge 8) { throw "Copy failed with code $LASTEXITCODE" }
$global:LASTEXITCODE = 0
