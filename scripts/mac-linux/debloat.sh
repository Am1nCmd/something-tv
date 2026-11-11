#!/usr/bin/env bash
# Turns off (disables, never uninstalls) the packages in a debloat list.
#   Lines starting with "?" are optional: you are asked about each one.
#   Packages in debloat-lists/_never-disable.txt are always refused.
# Usage: ./debloat.sh [TV_IP] [list file]     Undo: ./restore.sh with the same list.
. "$(dirname "$0")/common.sh"

accept_risk
LIST="$(resolve_list "$2")" || exit 1
connect_tv "$(ask_ip "$1")"

echo
echo "List: $(basename "$LIST")"
list_packages "$LIST" | grep -v '^?' | sed 's/^/  - /'
confirm "Turn off these packages? (optional ones are asked next)" || exit 0

list_packages "$LIST" | while read -r entry; do
  pkg="${entry#\?}"
  if is_protected "$pkg"; then echo "refused  $pkg (on the never-disable list)"; continue; fi
  if [ -z "$(tv pm path "$pkg")" ]; then echo "skip     $pkg (not on this TV)"; continue; fi
  if [ "$entry" != "$pkg" ]; then
    note="$(grep -F "?$pkg" "$LIST" | sed -n 's/.*# *//p' | head -1)"
    confirm "Optional: turn off $pkg? $note" < /dev/tty || { echo "kept     $pkg"; continue; }
  fi
  if tv pm disable-user --user 0 "$pkg" | grep -q disabled-user; then echo "off      $pkg"; else echo "failed   $pkg"; fi
done
echo
echo "Done. Restart the TV once to free the memory. Undo with ./restore.sh and the same list."
