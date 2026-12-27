# Afterglow handover (27 Dec 2026)

Short brief for a fresh chat. Detail lives in `CLAUDE.md` (rules), `docs/ROADMAP.md` (tasks), `docs/specs/` (one per build), `docs/RELEASING.md`.

## What it is
Free, MIT, ad-free Google TV / Android TV launcher (`com.nbansal.afterglow`), Kotlin + Compose, single `:app` module. Owner tests on a TCL 65Q6C
(3 GB RAM, Google TV, Android 14). Public repo `aviato28/AfterGlow`. Website: afterglow.nbansal28.com (repo `aviato28/nbansal28-site`,
`afterglow/index.html`; Cloudflare `worker.js` serves `/download/apk` -> latest GitHub release APK).

## How we work (owner's standing rules)
- **Default is discussion only.** Build only when the owner says "build" or "go". Discussion = edit docs, commit `[skip ci]`, push.
- Opus master chat plans, writes specs, reviews, merges (merge commit, not squash) and releases. Builds go to Sonnet subagents (Haiku for tiny fixes),
  one spec each, one at a time. Use Opus only for key decisions/planning.
- Branch: `claude/afterglow-tv-launcher-g6ow3l` -> PR into `main`. No PRs unless building/asked. Replies short and token-cheap.
- Never put secrets in the repo (the owner's TMDB key/token live only on the TV). Release key: GitHub secrets, never replace it.

## Build, test, release
- Local: Android SDK at `/opt/android-sdk` + `local.properties` (gitignored; recreate in a new container). Maven Central often returns 429: use a
  Gradle init script pointing at Google's Maven mirror (it lived in the scratchpad; recreate it). Check: `./gradlew testDebugUnitTest assembleRelease lintVitalRelease`.
- CI: `build.yml` on push/PR (skipped by `[skip ci]`). Release: run workflow `release.yml` with input `version` (e.g. 0.13.0) on `main`; it builds,
  signs and publishes `afterglow-X.Y.Z.apk`. The app updates itself from GitHub Releases. Then bump the "vX.Y.Z" label in the website's `afterglow/index.html`.
- Owner installs/debugs from a Windows laptop: `.\adb connect 10.84.160.118:5555` (IP/port change; ask).

## Where things live (`app/src/main/kotlin/com/nbansal/afterglow/`)
`home/` Home (artwork or gradient), `settings/` four sections Home/Remote/Screensaver/TV (+ Status, Advanced), `panel/` Quick panel overlay + sleep
timer (`SleepTimer`, `SleepReceiver`), `keys/` key watcher (reads logcat over loopback adb via dadb; `KeyWatchService`), `takeover/` adb shell +
whitelist (`AdbShell`), Home takeover, Tidy up/Speed up, auto-restore, `showcase/` TMDB picks + logos, `saver/` screensavers, `onboarding/` first run,
`update/` self-update, `core/CrashGuard`. Mockups: `docs/design/v3/` (current look).

## Key facts / gotchas
- Many features need **USB debugging on** (Afterglow talks to the TV's own adb at 127.0.0.1:5555). The TV asks "Allow USB debugging?" once: tick
  **Always allow**. If debugging is turned off, the Quick panel over apps, the Settings key, sleep and Tidy up stop (Status screen shows it).
- TCL: Settings key 83, Netflix 4062, Prime 4099; the TCL Settings side bar can't coexist with the takeover. Backlight isn't in `settings` (brightness parked).
- Kotlin trap: `var x … private set` + `fun setX()` clash on the JVM; name the function `updateX`.

## Done (latest release v0.13.0, 23 Dec: "Afterglow 3", specs M15-M18)
Companion removed; stricter boxed-logo check; sleep timer on exact alarms + power-key fallback + on-screen failure; Status screen, failure toasts,
Home problem banner, USB-debugging explainer + reconnect back-off, built-in remote keys; one Home; four Settings sections; Tidy up preset (8 verified
apps); Tune picks under Advanced; 3-screen first run; v3 look; night phase 21-05 across Home/panel/screensavers; night sunset clock; Quick panel v3.

## Open
- **Owner TV test of 0.13.0** (none of it tested on the TV yet): sleep timer (15 min), Status all green, Home + night dimming, panel Picture/Sound/
  "Screensaver now" tiles, night clock, boxed logos. Also older "Built, awaiting a TV test" items in the roadmap.
- ROADMAP: 3 speed numbers (`docs/SPEED.md`), 8 README screenshots, 13 other brands/Fire TV, 29 ship 1.0 (website video + screenshots).
- Waiting on owner: brightness bar, YouTube key code, Penumbra+ accepting TMDB links.

## Known bugs / risks
- Sleep timer failed to turn the TV off before 0.13.0 (fix untested). KEYCODE_SLEEP may be ignored by the TCL; fallback is KEYCODE_POWER.
- Very rounded (pill) logo boxes may still show. Picture/Sound tiles can't show the current mode.
- 0.13.0 removed Home's Settings button (now in All apps + panel), the panel's volume bar, Wi-Fi tile and prev/next: owner may want some back.
- PR #20 merged without GitHub CI (last commit was `[skip ci]`); checks passed locally and the release build passed.
