# Instructions for AI coding agents

You are helping a person install **Something TV** (a Nothing-inspired Android TV launcher)
on their TV over ADB, and optionally debloat it. Many users are not technical: explain each
step in plain language, in the user's language (Indonesian if they write Indonesian).

## Before you start

Tell the user, in their language, before any change: this is a fan project provided as is,
**they use it at their own risk**, and their TV may not be on the tested list (README,
"Kompatibilitas"). Only continue after they agree. If their TV is not on the tested list,
say so and point out which parts are untested for it.

## Hard rules

1. **Ask before every change on the TV** (installing, disabling, enabling, changing a
   setting, restarting). Show exactly what will change and wait for a clear yes.
2. **Disable, never uninstall** system packages: `pm disable-user --user 0 <pkg>`.
   Never use `pm uninstall` on system apps, never `pm clear`, never root.
3. **Never disable** anything in `debloat-lists/_never-disable.txt`. If you think it should
   be disabled anyway, explain why it is risky and let the user decide; do not do it yourself.
4. **Never disable the Google TV launcher** (`com.google.android.apps.tv.launcherx`): voice
   search results are shown by it. On Google TV use the Home button accessibility service.
5. **Keep a record** of every package you disable, so it can be restored. Prefer adding
   them to a list file in `debloat-lists/` and running the scripts.
6. **Verify, then roll back on failure:** after changing Home, press Home
   (`input keyevent KEYCODE_HOME`) and check `dumpsys window | grep mCurrentFocus`.
   If Home does not open `com.somethingtv.launcher`, undo the change immediately.
7. Do not touch accounts, payments, parental controls, or factory settings. Do not
   change animation scales or other developer options unless asked.
8. The remote may be in use: tell the user before pressing keys on the TV over ADB.
9. Never put the user's IP, account names or screenshots of their account screens into
   files you commit.

## Workflow

### 1. Connect

- Ask the user to enable USB debugging and give you the TV's IP (see
  `docs/PANDUAN-MANUAL.md`, section 2).
- `adb connect <ip>:5555`, then poll `adb -s <ip>:5555 get-state` until `device`;
  tell the user to accept the "Allow USB debugging" prompt on the TV.
- If `adb` is missing, point to Platform-Tools (section 3 of the manual) or use the
  copy in `<repo>/platform-tools`.

### 2. Inspect (read-only, no confirmation needed)

```bash
adb -s <ip>:5555 shell getprop ro.product.brand
adb -s <ip>:5555 shell getprop ro.product.model
adb -s <ip>:5555 shell getprop ro.build.version.release
adb -s <ip>:5555 shell free -m
adb -s <ip>:5555 shell pm path com.google.android.apps.tv.launcherx   # non-empty => Google TV
adb -s <ip>:5555 shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
```

Something TV needs Android 9+. Report brand, model, Android version, RAM and TV type.

### 3. Install and make it Home

Easiest: run `scripts/windows/setup.ps1 -Tv <ip>` or `scripts/mac-linux/setup.sh <ip>`;
they implement the steps below and ask the user themselves. To do it by hand:

- Get the APK from the repo's Releases page, or build it (`docs/BUILD.md`).
  `adb install -r SomethingTV-x.y.z.apk`
- **Google TV:** enable the service, keeping any existing ones:
  ```bash
  adb shell settings get secure enabled_accessibility_services   # append, do not overwrite
  adb shell settings put secure enabled_accessibility_services <existing>:com.somethingtv.launcher/com.somethingtv.launcher.HomeButtonService
  adb shell settings put secure accessibility_enabled 1
  ```
- **Android TV:** the stock launcher (`com.google.android.tvlauncher` or
  `com.google.android.leanbacklauncher`) outranks any preferred Home, so disable it, then
  `cmd package set-home-activity com.somethingtv.launcher/.MainActivity` and verify (rule 6).
  The accessibility service also works on Android TV and avoids disabling anything, but
  is not yet tested there; offer it as the alternative.

### 4. Debloat (only if the user wants it)

1. If `debloat-lists/` has a file for this exact model, show it and run
   `scripts/*/debloat` with it.
2. Otherwise build a proposal, do not guess from other brands:
   - `pm list packages -s -e` (system), `pm list packages -3` (user-installed)
   - `dumpsys meminfo` → "Total PSS by process" to see what actually uses RAM.
   - Group candidates: telemetry/analytics, ads/"content" services, shop demo,
     brand app stores, unused bundled apps, auto-update services (optional).
   - For each package say what it is and what stops working. Mark anything uncertain
     as optional or leave it out. Check every package against `_never-disable.txt`.
3. Present the groups, let the user choose, then write
   `debloat-lists/<brand>-<model>-<os>.txt` (format in `docs/DEBLOAT.md`) and run the script.
4. Ask the user to restart the TV, then compare `free -m` / `dumpsys meminfo` with before.
5. Suggest they share the new list with the project (pull request) if it worked well.

### 5. Finish

- Remind the user to pick their city for prayer times (Home → Prayer times → Location).
- Tell them how to undo: `restore-launcher` for Home, `restore` for debloat.

## Known behaviour (not bugs)

- Xiaomi antenna TV keeps channels in its own app, so Live TV opens that app directly.
  Its BACK key switches to the previous channel; Home exits.
- On Google TV the stock home can flash for a moment at boot before Something TV opens.
- Prayer times are computed on the device and may differ 1–3 minutes from local tables.

## Working on the code

See `docs/BUILD.md`. Layout uses 1920x1080 design units (`ui/Design.kt`), scaled to the
screen, so 720p and 1080p TVs look the same. Keep the black/white/red style and the
Doto + Space Grotesk fonts.
