# Shared helpers for the Something TV scripts. Dot-source it: . "$PSScriptRoot\common.ps1"
# "Continue", not "Stop": in Windows PowerShell 5.1 adb's normal stderr messages would abort the script.
$ErrorActionPreference = "Continue"
$RepoRoot = (Resolve-Path "$PSScriptRoot\..\..").Path
$AppId = "com.somethingtv.launcher"
$HomeService = "$AppId/$AppId.HomeButtonService"

function Find-Adb {
    $cmd = Get-Command adb -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $candidates = @(
        "$PSScriptRoot\platform-tools\adb.exe",
        "$RepoRoot\platform-tools\adb.exe",
        "$env:USERPROFILE\Downloads\platform-tools\adb.exe",
        "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
    )
    foreach ($p in $candidates) { if (Test-Path $p) { return (Resolve-Path $p).Path } }
    Write-Host ""
    Write-Host "adb was not found." -ForegroundColor Red
    Write-Host "Download 'SDK Platform-Tools for Windows' from:"
    Write-Host "  https://developer.android.com/tools/releases/platform-tools"
    Write-Host "and unzip it so this folder exists: $RepoRoot\platform-tools"
    exit 1
}

$Adb = Find-Adb

function Ask-TvIp([string]$Tv) {
    if ($Tv) { return $Tv }
    Write-Host "Find the TV's IP address in: Settings > Network & Internet > (your Wi-Fi)."
    return (Read-Host "TV IP address (for example 192.168.1.20)").Trim()
}

# Connects over the network and waits until the TV accepts this computer.
function Connect-Tv([string]$Ip) {
    $target = "${Ip}:5555"
    & $Adb connect $target | Out-Null
    for ($i = 0; $i -lt 60; $i++) {
        $state = (& $Adb -s $target get-state 2>$null)
        if ($state -eq "device") { Write-Host "Connected to $target" -ForegroundColor Green; return $target }
        if ($i -eq 0) { Write-Host "On the TV: allow USB debugging (tick 'Always allow from this computer', then OK)..." -ForegroundColor Yellow }
        Start-Sleep 2
        & $Adb connect $target | Out-Null
    }
    Write-Host "Could not connect to $target. Check that USB debugging is on and the TV is on the same Wi-Fi." -ForegroundColor Red
    exit 1
}

function Shell([string]$Target, [string]$Command) {
    return (& $Adb -s $Target shell $Command 2>$null)
}

function Confirm([string]$Question) {
    return ((Read-Host "$Question [y/N]").Trim().ToLower() -in @("y", "yes", "ya"))
}

function Accept-Risk {
    Write-Host ""
    Write-Host "Something TV is a fan project, provided as is, without any warranty." -ForegroundColor Yellow
    Write-Host "These steps change your TV's settings. You use it at your own risk." -ForegroundColor Yellow
    Write-Host "Proyek penggemar, tanpa jaminan. Risiko sepenuhnya ditanggung sendiri." -ForegroundColor Yellow
    if (-not (Confirm "Continue / Lanjutkan?")) { exit 0 }
}

function Is-GoogleTv([string]$Target) {
    return [bool](Shell $Target "pm path com.google.android.apps.tv.launcherx")
}

# Packages that must never be disabled; disabling them can break the TV.
function Get-Protected {
    return Get-Content "$RepoRoot\debloat-lists\_never-disable.txt" |
        ForEach-Object { ($_ -split '#')[0].Trim() } | Where-Object { $_ }
}
