# Building from source

## Requirements

- Android Studio (latest), which includes JDK and Android SDK.
- Or command line only: JDK 17–25 and the Android SDK (platform 36).

## Build

```bash
./gradlew assembleRelease
```

On Windows use `gradlew.bat assembleRelease`. The APK is
`app/build/outputs/apk/release/app-release.apk`.

## Signing

- Without any setup, release builds are signed with **your own debug key**. That is fine
  for your TV, but you cannot install it over the official release (different signature):
  uninstall the official app first.
- Official releases use a private key. The maintainer keeps a `keystore.properties` file
  (git-ignored) in the repo root:
  ```properties
  storeFile=/absolute/path/to/release.jks
  storePassword=...
  keyAlias=...
  keyPassword=...
  ```
  Never commit the key or this file.

## Install on a TV

```bash
adb connect <tv-ip>:5555
```

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

Then follow `docs/PANDUAN-MANUAL.md` from step 4, or run the setup script with `-Apk`.

## Project layout

| Path | What |
|---|---|
| `app/src/main/java/.../ui/Design.kt` | 1920x1080 design units, scaled to any screen |
| `app/src/main/java/.../ui/Theme.kt` | Colours, Doto and Space Grotesk |
| `app/src/main/java/.../ui/*Screen.kt` | One file per screen |
| `app/src/main/java/.../Apps.kt` | Installed apps and the monochrome logo map |
| `app/src/main/java/.../Prayer.kt` | Offline prayer time calculation and city list |
| `app/src/main/java/.../Actions.kt` | Hand-offs to the TV's own menus (TCL, Xiaomi) |
| `app/src/main/java/.../HomeButtonService.kt` | Accessibility service that redirects Home |
| `app/src/main/res/drawable-nodpi` | Monochrome app logos (`app_*`) and icons (`ic_*`) |

Comments mention "artboard" numbers: these refer to the original design boards, which are
not part of this repo. Screens are already built to match them.

## Adding a logo for another app

1. Make a white-on-transparent PNG, 192x192, of the logo inside a circle area.
2. Save it as `app/src/main/res/drawable-nodpi/app_<name>.png`.
3. Add `R.drawable.app_<name> to listOf("<package.name>")` to `MARKS` in `Apps.kt`.

## Adding support for another TV brand's menus

`Actions.kt` tries TCL first, then Xiaomi, then standard Android settings. Add your brand's
package (antenna app, media player, picture menu) to the same chains.
