#!/usr/bin/env bash
# Turns every package in a debloat list back on (optional ones included).
# Usage: ./restore.sh [TV_IP] [list file]
. "$(dirname "$0")/common.sh"

LIST="$(resolve_list "$2")" || exit 1
connect_tv "$(ask_ip "$1")"

list_packages "$LIST" | sed 's/^?//' | while read -r pkg; do
  [ -n "$(tv pm path "$pkg")" ] && tv pm enable "$pkg" >/dev/null && echo "on       $pkg"
done
echo "Done. Restart the TV once."
