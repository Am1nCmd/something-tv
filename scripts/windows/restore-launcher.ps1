# Puts the TV back to its original Home screen: turns the stock launcher back on,
# turns off the Home button service, and (if you agree) uninstalls Something TV.
# Usage: restore-launcher.bat   or   powershell -ExecutionPolicy Bypass -File restore-launcher.ps1 -Tv 192.168.1.20
param([string]$Tv)
. "$PSScriptRoot\common.ps1"

$t = Connect-Tv (Ask-TvIp $Tv)

foreach ($p in "com.google.android.tvlauncher", "com.google.android.leanbacklauncher", "com.google.android.apps.tv.launcherx") {
    if (Shell $t "pm path $p") { Shell $t "pm enable $p" | Out-Null; Write-Host "enabled $p" }
}

$current = Shell $t "settings get secure enabled_accessibility_services"
if ($current -and $current -ne "null") {
    $rest = ($current -split ':' | Where-Object { $_ -and $_ -ne $HomeService }) -join ':'
    if ($rest) { Shell $t "settings put secure enabled_accessibility_services $rest" | Out-Null }
    else { Shell $t "settings delete secure enabled_accessibility_services" | Out-Null }
    Write-Host "Home button service turned off"
}

if (Confirm "Also uninstall Something TV?") { & $Adb -s $t uninstall $AppId }
Shell $t "input keyevent KEYCODE_HOME" | Out-Null
Write-Host "Done. Pressing Home now opens the TV's original home screen." -ForegroundColor Green
