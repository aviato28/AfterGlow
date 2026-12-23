# M15 — Clean-up and fixes (ROADMAP tasks 11, 16, 17)

Read `CLAUDE.md` and ROADMAP tasks 11, 16, 17 (they are the spec; follow them exactly). Read only the files you change and their tests.
No new dependencies (task 11 removes one).

1. **Task 11, remove the phone companion** completely as listed (package `companion/`, `settings/CompanionPage.kt` + its Settings entry, service + manifest
   entries, prefs keys cleared once on upgrade, `qrcodegen` dependency, the companion-only `input keyevent`/`input text` whitelist patterns, M11 spec marked
   "Removed", `docs/design/v2/companion-*`). Keep INTERNET (TMDB/updates). Update CLAUDE.md "Never": drop the phone-companion sentence. Do NOT touch the website.
   Backup/restore goes with it.
2. **Task 16, boxed logos:** new `logoIsBoxed` as described (trim alpha > 24 margin, edge band alpha > 120, mostly-one-colour check), unit tests with synthetic
   boxed / inset / rounded / semi-transparent / top-bottom-bars / clean-with-outline logos.
3. **Task 17, sleep timer:** exact AlarmManager alarm (`setExactAndAllowWhileIdle`, or `setAlarmClock` if exact alarms need a permission we can't get; add
   `USE_EXACT_ALARM` only if allowed for this app type, else `SCHEDULE_EXACT_ALARM` with fallback to `setAndAllowWhileIdle`) delivered to a receiver that
   turns the TV off; the 1-minute warning keeps working (second alarm). Off path: KEYCODE_SLEEP, then KEYCODE_POWER if `PowerManager.isInteractive` is still
   true after 5 s (add KEYCODE_POWER to the whitelist for this only). If both fail: an on-screen overlay "Couldn't turn the TV off" (and CrashGuard record).
   A timer that passed < 10 min ago while the screen stayed on still fires on service restart; older ones are dropped. Keep `SleepTimer` pure + unit-tested.

Tests: `./gradlew :app:testDebugUnitTest :app:assembleDebug` must pass locally (SDK at /opt/android-sdk; `local.properties` exists, gitignored).
Acceptance: commit locally on the current branch (one commit per task is fine), never push; ROADMAP tasks 11/16/17 -> "BUILT (M15), awaiting TV test".
List anything not done in a "## Not done" section at the end of this spec.

## Not done
- Website (`nbansal28-site`) not touched, as instructed: its "Phone companion" card and FAQ/privacy mention still need removing.
- Not tested on a TV: exact alarm behaviour, KEYCODE_SLEEP/POWER, the failure overlay, logo check on real TMDB logos.
- Logo check is stricter than "edge band > 120" alone: all four sides must be solid (or top and bottom bars), otherwise clean logos with
  vertical strokes at both ends were rejected. Pill-shaped boxes with very round ends may slip through.

