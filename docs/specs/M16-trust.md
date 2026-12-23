# M16 — Trust: Status screen, no silent failures, known remote keys (ROADMAP tasks 19 (+15), 24)

Read `CLAUDE.md`, ROADMAP tasks 15, 19, 24 and mockup `docs/design/v3/status.png` (+ `settings.png` for row style). Read only files you change. No new dependencies.

1. **Status model** (pure, unit-tested): one entry per feature — Quick panel, Settings key in other apps (key watcher running + source), Sleep timer,
   Artwork (TMDB key set + last refresh ok), Updates, Home takeover — each `Ok | Off(reason) | Problem(reason)` with one plain sentence and an optional Fix
   action. USB debugging off (`Settings.Global.ADB_ENABLED == 0`) while a feature needs it -> Problem "USB debugging is switched off", Fix opens Developer
   options (`Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS`, fallback device info).
2. **Status screen** (as `status.png`): headline "Everything works" / "Almost everything works" / "A few things need a fix", rows with dot + sentence, Fix
   button focused on the first problem. Reachable as a new page; M17 will place it under Settings -> TV -> Status (for now add it to the current Settings).
3. **No silent failures:** every place that today only calls `CrashGuard.record` for a user-visible action (adb commands, sleep, restore, speed up, TMDB refresh)
   also shows a short on-screen message once (a small shared toast/overlay helper; overlay type when outside our activity). Home shows a calm one-line banner
   when an important feature (Quick panel / Settings key) is in Problem state; OK on it opens Status.
4. **Task 15 parts:** one-time explainer before the first adb use ("Your TV will ask 'Allow USB debugging?'. That's Afterglow on this TV: tick Always allow.");
   key-watcher reconnect back-off 5 s -> 60 s max when the connection is refused.
5. **Task 24, known remote keys:** built-in table of TCL/Google remote key codes (Netflix 4062, Prime 4099, Settings 83, + any already known in code) so the
   default button actions work without Learn a button; Learn stays available.

Tests: `./gradlew :app:testDebugUnitTest :app:assembleDebug` pass. Commit locally, never push. ROADMAP 15/19/24 -> "BUILT (M16), awaiting TV test".
"## Not done" section at the end if anything is left.

## Not done
- Nothing checked on a TV yet (USB debugging detection, Developer options intent, overlay message).
- The crash-loop auto-restore shows no on-screen message (it runs inside the crash handler); Settings > About still reports it.
