# Turns off (disables, never uninstalls) the packages in a debloat list.
#   Lines starting with "?" are optional: you are asked about each one.
#   Packages in debloat-lists\_never-disable.txt are always refused.
# Usage: debloat.bat   or   powershell -ExecutionPolicy Bypass -File debloat.ps1 -Tv 192.168.1.20 -List xiaomi-mosr4-googletv.txt
# Undo:  restore.bat with the same list.
param([string]$Tv, [string]$List)
. "$PSScriptRoot\common.ps1"

function Resolve-List([string]$Name) {
    if (-not $Name) {
        Write-Host "Available lists:"
        Get-ChildItem "$RepoRoot\debloat-lists" -Filter *.txt | Where-Object { $_.Name -notlike "_*" } | ForEach-Object { Write-Host "  $($_.Name)" }
        $Name = (Read-Host "List file name").Trim()
    }
    foreach ($p in $Name, "$RepoRoot\debloat-lists\$Name") { if (Test-Path $p) { return (Resolve-Path $p).Path } }
    Write-Host "List not found: $Name" -ForegroundColor Red; exit 1
}

Accept-Risk
$listPath = Resolve-List $List
$t = Connect-Tv (Ask-TvIp $Tv)
$protected = Get-Protected

$entries = Get-Content $listPath | ForEach-Object {
    $line = $_.Trim()
    if (-not $line -or $line.StartsWith("#")) { return }
    $parts = $line -split '#', 2
    $pkg = $parts[0].Trim()
    $note = if ($parts.Count -gt 1) { $parts[1].Trim() } else { "" }
    [pscustomobject]@{ Package = $pkg.TrimStart('?'); Optional = $pkg.StartsWith('?'); Note = $note }
}

Write-Host ""
Write-Host "List: $(Split-Path $listPath -Leaf)"
$entries | Where-Object { -not $_.Optional } | ForEach-Object { Write-Host "  - $($_.Package)  $($_.Note)" }
if (-not (Confirm "Turn off these packages? (optional ones are asked next)")) { exit 0 }

foreach ($e in $entries) {
    if ($protected -contains $e.Package) { Write-Host "refused  $($e.Package) (on the never-disable list)" -ForegroundColor Red; continue }
    if (-not (Shell $t "pm path $($e.Package)")) { Write-Host "skip     $($e.Package) (not on this TV)"; continue }
    if ($e.Optional -and -not (Confirm "Optional: turn off $($e.Package)? $($e.Note)")) { Write-Host "kept     $($e.Package)"; continue }
    $out = (Shell $t "pm disable-user --user 0 $($e.Package)") -join " "
    if ($out -match "disabled-user") { Write-Host "off      $($e.Package)" -ForegroundColor Green }
    else { Write-Host "failed   $($e.Package)  $out" -ForegroundColor Yellow }
}
Write-Host ""
Write-Host "Done. Restart the TV once to free the memory. Undo with restore.bat and the same list."
