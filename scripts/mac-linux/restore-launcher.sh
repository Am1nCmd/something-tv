#!/usr/bin/env bash
# Puts the TV back to its original Home screen: turns the stock launcher back on,
# turns off the Home button service, and (if you agree) uninstalls Something TV.
# Usage: ./restore-launcher.sh [TV_IP]
. "$(dirname "$0")/common.sh"

connect_tv "$(ask_ip "$1")"

for p in com.google.android.tvlauncher com.google.android.leanbacklauncher com.google.android.apps.tv.launcherx; do
  [ -n "$(tv pm path "$p")" ] && tv pm enable "$p" >/dev/null && echo "enabled $p"
done

current="$(tv settings get secure enabled_accessibility_services)"
if [ -n "$current" ] && [ "$current" != "null" ]; then
  rest="$(echo "$current" | tr ':' '\n' | grep -vx "$HOME_SERVICE" | grep -v '^$' | paste -sd: -)"
  if [ -n "$rest" ]; then tv settings put secure enabled_accessibility_services "$rest"
  else tv settings delete secure enabled_accessibility_services; fi
  echo "Home button service turned off"
fi

confirm "Also uninstall Something TV?" && "$ADB" -s "$TARGET" uninstall "$APP_ID"
tv input keyevent KEYCODE_HOME
echo "Done. Pressing Home now opens the TV's original home screen."
