#!/usr/bin/env bash
# Installs Something TV and makes it the screen you see when you press Home.
#   Android TV (e.g. TCL): turns off the stock launcher and sets Something TV as Home.
#   Google TV (e.g. Xiaomi): keeps Google TV (voice search needs it) and turns on the
#   "Something TV Home button" accessibility service, which sends Home to Something TV.
# Usage: ./setup.sh [TV_IP] [path/to/SomethingTV.apk]
. "$(dirname "$0")/common.sh"

accept_risk
connect_tv "$(ask_ip "$1")"

APK="$2"
if [ -z "$APK" ]; then
  APK="$(ls -t "$SCRIPT_DIR"/SomethingTV*.apk "$REPO_ROOT"/SomethingTV*.apk "$HOME"/Downloads/SomethingTV*.apk 2>/dev/null | head -1)"
fi
[ -f "$APK" ] || { echo "SomethingTV-*.apk not found. Download it from the GitHub Releases page into Downloads." >&2; exit 1; }
echo "Installing $APK ..."
"$ADB" -s "$TARGET" install -r "$APK"

echo "TV: $(tv getprop ro.product.model), Android $(tv getprop ro.build.version.release)"

if is_google_tv; then
  echo
  echo "This is Google TV. Google TV stays installed so voice search keeps working;"
  echo "the 'Something TV Home button' accessibility service sends Home to Something TV."
  confirm "Turn on the Home button service now?" || { echo "Skipped. Turn it on later in Settings > System > Accessibility."; exit 0; }
  current="$(tv settings get secure enabled_accessibility_services)"
  if [ -z "$current" ] || [ "$current" = "null" ]; then list="$HOME_SERVICE"
  elif echo "$current" | tr ':' '\n' | grep -qx "$HOME_SERVICE"; then list="$current"
  else list="$current:$HOME_SERVICE"; fi # keep services the user already had
  tv settings put secure enabled_accessibility_services "$list"
  tv settings put secure accessibility_enabled 1
  sleep 2
  tv input keyevent KEYCODE_HOME
  echo "Done. Press Home on the remote: Something TV should open."
else
  stock=""
  for p in com.google.android.tvlauncher com.google.android.leanbacklauncher; do
    tv pm list packages -e "$p" | grep -qx "package:$p" && stock="$stock $p"
  done
  echo
  echo "This is Android TV. To make Something TV the Home screen, the stock launcher is turned off"
  echo "(disabled, not deleted). restore-launcher.sh turns it back on at any time."
  confirm "Turn off the stock launcher ($stock ) now?" || { echo "Skipped."; exit 0; }
  for p in $stock; do tv pm disable-user --user 0 "$p" >/dev/null; done
  tv cmd package set-home-activity "$APP_ID/.MainActivity" >/dev/null
  resolved="$(tv cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -1)"
  case "$resolved" in
    "$APP_ID"/*) tv input keyevent KEYCODE_HOME; echo "Done. Something TV is now the Home screen." ;;
    *) echo "Home still opens $resolved. Turning the stock launcher back on." >&2
       for p in $stock; do tv pm enable "$p" >/dev/null; done; exit 1 ;;
  esac
fi
