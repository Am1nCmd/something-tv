# Installs Something TV and makes it the screen you see when you press Home.
#   Android TV (e.g. TCL): turns off the stock launcher and sets Something TV as Home.
#   Google TV (e.g. Xiaomi): keeps Google TV (voice search needs it) and turns on the
#   "Something TV Home button" accessibility service, which sends Home to Something TV.
# Usage: setup.bat   or   powershell -ExecutionPolicy Bypass -File setup.ps1 -Tv 192.168.1.20 [-Apk path]
param([string]$Tv, [string]$Apk)
. "$PSScriptRoot\common.ps1"

Accept-Risk
$t = Connect-Tv (Ask-TvIp $Tv)

if (-not $Apk) {
    $found = @("$PSScriptRoot", "$RepoRoot", "$env:USERPROFILE\Downloads") |
        Where-Object { Test-Path $_ } |
        ForEach-Object { Get-ChildItem $_ -Filter "SomethingTV*.apk" -ErrorAction SilentlyContinue } |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $found) {
        Write-Host "SomethingTV-*.apk not found. Download it from the GitHub Releases page into this folder or Downloads." -ForegroundColor Red
        exit 1
    }
    $Apk = $found.FullName
}
Write-Host "Installing $Apk ..."
& $Adb -s $t install -r $Apk

$model = Shell $t "getprop ro.product.model"
$android = Shell $t "getprop ro.build.version.release"
Write-Host "TV: $model, Android $android"

if (Is-GoogleTv $t) {
    Write-Host ""
    Write-Host "This is Google TV. Google TV stays installed so voice search keeps working;"
    Write-Host "the 'Something TV Home button' accessibility service sends Home to Something TV."
    if (-not (Confirm "Turn on the Home button service now?")) { Write-Host "Skipped. You can turn it on later in Settings > System > Accessibility."; exit 0 }
    $current = Shell $t "settings get secure enabled_accessibility_services"
    if ($current -eq "null" -or -not $current) { $list = $HomeService }
    elseif ($current -split ':' -contains $HomeService) { $list = $current }
    else { $list = "${current}:$HomeService" } # keep any services the user already had
    Shell $t "settings put secure enabled_accessibility_services $list" | Out-Null
    Shell $t "settings put secure accessibility_enabled 1" | Out-Null
    Start-Sleep 2
    Shell $t "input keyevent KEYCODE_HOME" | Out-Null
    Write-Host "Done. Press Home on the remote: Something TV should open." -ForegroundColor Green
} else {
    $stock = @("com.google.android.tvlauncher", "com.google.android.leanbacklauncher") |
        Where-Object { (Shell $t "pm list packages -e $_") -match "package:$_$" }
    Write-Host ""
    Write-Host "This is Android TV. To make Something TV the Home screen, the stock launcher is turned off"
    Write-Host "(disabled, not deleted). restore-launcher.bat turns it back on at any time."
    if (-not (Confirm "Turn off the stock launcher ($($stock -join ', ')) now?")) { Write-Host "Skipped."; exit 0 }
    foreach ($p in $stock) { Shell $t "pm disable-user --user 0 $p" | Out-Null }
    Shell $t "cmd package set-home-activity $AppId/.MainActivity" | Out-Null
    $resolved = Shell $t "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME" | Select-Object -Last 1
    if ($resolved -notlike "$AppId/*") {
        Write-Host "Home still opens $resolved. Turning the stock launcher back on." -ForegroundColor Red
        foreach ($p in $stock) { Shell $t "pm enable $p" | Out-Null }
        exit 1
    }
    Shell $t "input keyevent KEYCODE_HOME" | Out-Null
    Write-Host "Done. Something TV is now the Home screen." -ForegroundColor Green
}
