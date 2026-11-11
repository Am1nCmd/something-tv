#!/usr/bin/env bash
# Shared helpers for the Something TV scripts. Source it: . "$(dirname "$0")/common.sh"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"
APP_ID="com.somethingtv.launcher"
HOME_SERVICE="$APP_ID/$APP_ID.HomeButtonService"

find_adb() {
  if command -v adb >/dev/null 2>&1; then command -v adb; return; fi
  for p in "$REPO_ROOT/platform-tools/adb" "$HOME/Downloads/platform-tools/adb" \
           "$HOME/Library/Android/sdk/platform-tools/adb" "$HOME/Android/Sdk/platform-tools/adb"; do
    [ -x "$p" ] && { echo "$p"; return; }
  done
  echo "adb was not found." >&2
  echo "Install it (macOS: brew install android-platform-tools, Linux: sudo apt install adb)" >&2
  echo "or unzip Platform-Tools into $REPO_ROOT/platform-tools" >&2
  echo "https://developer.android.com/tools/releases/platform-tools" >&2
  exit 1
}
ADB="$(find_adb)" || exit 1

ask_ip() {
  if [ -n "$1" ]; then echo "$1"; return; fi
  echo "Find the TV's IP address in: Settings > Network & Internet > (your Wi-Fi)." >&2
  read -r -p "TV IP address (for example 192.168.1.20): " ip
  echo "$ip"
}

# Connects over the network and waits until the TV accepts this computer. Sets TARGET.
connect_tv() {
  TARGET="$1:5555"
  "$ADB" connect "$TARGET" >/dev/null 2>&1
  for i in $(seq 1 60); do
    if [ "$("$ADB" -s "$TARGET" get-state 2>/dev/null)" = "device" ]; then echo "Connected to $TARGET"; return; fi
    [ "$i" = 1 ] && echo "On the TV: allow USB debugging (tick 'Always allow from this computer', then OK)..."
    sleep 2
    "$ADB" connect "$TARGET" >/dev/null 2>&1
  done
  echo "Could not connect to $TARGET. Check that USB debugging is on and the TV is on the same Wi-Fi." >&2
  exit 1
}

# </dev/null: otherwise adb shell swallows the rest of a `while read` loop's input.
tv() { "$ADB" -s "$TARGET" shell "$@" </dev/null 2>/dev/null | tr -d '\r'; }

confirm() {
  read -r -p "$1 [y/N] " a
  case "$(echo "$a" | tr '[:upper:]' '[:lower:]')" in y|yes|ya) return 0 ;; *) return 1 ;; esac
}

accept_risk() {
  echo
  echo "Something TV is a fan project, provided as is, without any warranty."
  echo "These steps change your TV's settings. You use it at your own risk."
  echo "Proyek penggemar, tanpa jaminan. Risiko sepenuhnya ditanggung sendiri."
  confirm "Continue / Lanjutkan?" || exit 0
}

is_google_tv() { [ -n "$(tv pm path com.google.android.apps.tv.launcherx)" ]; }

# Package names from a list file: comments and blank lines removed.
list_packages() { sed -e 's/#.*//' -e 's/[[:space:]]*$//' -e 's/^[[:space:]]*//' "$1" | grep -v '^$'; }

is_protected() { list_packages "$REPO_ROOT/debloat-lists/_never-disable.txt" | grep -qx "$1"; }

resolve_list() {
  local name="$1"
  if [ -z "$name" ]; then
    echo "Available lists:" >&2
    ls "$REPO_ROOT/debloat-lists" | grep -v '^_' | sed 's/^/  /' >&2
    read -r -p "List file name: " name
  fi
  for p in "$name" "$REPO_ROOT/debloat-lists/$name"; do [ -f "$p" ] && { echo "$p"; return; }; done
  echo "List not found: $name" >&2; exit 1
}
