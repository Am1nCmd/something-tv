# Turns every package in a debloat list back on (optional ones included).
# Usage: restore.bat   or   powershell -ExecutionPolicy Bypass -File restore.ps1 -Tv 192.168.1.20 -List xiaomi-mosr4-googletv.txt
param([string]$Tv, [string]$List)
. "$PSScriptRoot\common.ps1"

if (-not $List) {
    Get-ChildItem "$RepoRoot\debloat-lists" -Filter *.txt | Where-Object { $_.Name -notlike "_*" } | ForEach-Object { Write-Host "  $($_.Name)" }
    $List = (Read-Host "List file name").Trim()
}
$listPath = @($List, "$RepoRoot\debloat-lists\$List") | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $listPath) { Write-Host "List not found: $List" -ForegroundColor Red; exit 1 }
$t = Connect-Tv (Ask-TvIp $Tv)

Get-Content $listPath | ForEach-Object { (($_ -split '#')[0].Trim()).TrimStart('?') } | Where-Object { $_ } | ForEach-Object {
    if (Shell $t "pm path $_") { Shell $t "pm enable $_" | Out-Null; Write-Host "on       $_" -ForegroundColor Green }
}
Write-Host "Done. Restart the TV once."
