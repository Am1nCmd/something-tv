# Debloat

Debloat turns off bundled apps you do not use so the TV has more free memory, which helps
most on TVs with 1–2 GB of RAM. Apps are **disabled, not uninstalled**: `restore` turns them
back on, and a factory reset also brings everything back.

## Why only per-model lists

The same package name can be harmless on one TV and needed on another (for example the
Xiaomi antenna app also shows the HDMI input picker). Only use a list made for **your exact
model**. If there is none, make one as below, or ask an AI agent to follow AGENTS.md.

## List format

```text
# comment
com.example.analytics          # plain line: turned off after one confirmation
?com.example.assistant         # "?" = optional: asked one by one, with this note shown
```

`_never-disable.txt` holds packages the scripts always refuse. Add to it, never remove.

## Making a list for a new TV

1. Connect with adb (see the manual) and save what is installed:
   ```bash
   adb shell pm list packages -s -e
   ```
   ```bash
   adb shell dumpsys meminfo
   ```
2. Good candidates: analytics/statistics/telemetry, ad or "web content" services, shop
   demo apps, the brand's own app store or "free channels" app if unused, Play Games,
   Play Movies, Feedback, Print spooler, TalkBack (if nobody needs it).
3. Make optional (`?`): voice assistant, update services, phone-remote apps, and anything
   you are not sure about.
4. Never include: anything in `_never-disable.txt`, the launcher, input/HDMI/antenna apps,
   remote or Bluetooth services, keyboards, setup wizards, Play Services, Play Store.
5. Name it `brand-model-os.txt` (e.g. `sharp-2tc42-androidtv11.txt`), start with a comment
   saying it is tested, and share it with a pull request.

## Restricting a single app without disabling it

Some apps (for example Spotify) start in the background when the TV turns on. You can stop
that without disabling the app:

```bash
adb shell cmd appops set com.spotify.tv.android RUN_ANY_IN_BACKGROUND ignore
```

Undo with `allow` instead of `ignore`.
