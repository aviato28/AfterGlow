# M18 — Afterglow 3 look: night, Home details, Quick panel v3, design sheet (ROADMAP tasks 18, 21, 25, 26, 28)

Read `CLAUDE.md`, ROADMAP tasks 18, 21, 25, 26, 28 and all of `docs/design/v3/` (PNG + HTML/CSS: the target look). Read only files you change. No new deps.

1. **Design sheet (28):** `ui/Theme.kt` tokens match v3 `base.css` (colours, Outfit 300/500 only, one glass style, one motion spring, radii); remove extra
   borders/labels the mockups don't have. Update ROADMAP "## Design" to describe v3.
2. **Night phase (21, 18):** one shared `NightPhase` (21:00-05:00, pure + tested) used by Home (artwork dim ~40%, text ~60%, near-black base), Quick panel
   and both screensavers. Sunset clock night (18): near-black + fine grain (precomputed small noise bitmap, tiled), clock ~60%, dim crescent moon instead of
   sun, slow position drift (a few px every few minutes).
3. **Home details (25):** layout as `home-day.png`/`home-night.png`/`home-nokey.png`; first favourite focused on open; one favourites row + "All apps" pill;
   one-time "Hold OK for options" chip (dismissed forever after the first long-press or 3 Home visits); "Sleep in N min" chip by the clock while a timer runs.
4. **Quick panel v3 (26):** as `panel.png`: Now playing card, then tiles Sleep timer (countdown ring), Picture mode, Sound mode, Screensaver now, Turn off,
   All settings. Picture/Sound mode only if the TV exposes a way (TCL intents / settings activity); if not, leave those tiles out (note it under Not done).
   No Inputs tile. Optional soft open sound via `AudioManager.playSoundEffect` only.

Tests: unit tests for NightPhase, hint logic; existing tests updated. `./gradlew :app:testDebugUnitTest :app:assembleDebug` pass.
Commit locally, never push. ROADMAP 18/21/25/26/28 -> "BUILT (M18), awaiting TV test". "## Not done" at end.

## Not done
- Picture/Sound tiles can't show the current mode ("Cinema"): they read "TV settings" and open the TV's Display/Sound screen, only if one resolves.
  Where those land on the TCL is untested.
- "Screensaver now" (adb `cmd dreams start-dreaming`, else SystemUI's Somnambulator) is untested on a TV.
- Home has no Settings button (none in the mockup): a "Settings" pill on All apps opens the same menu; the quick panel's All settings does too.
- Gone with the mockups: volume bar, Wi-Fi tile, previous/next in Now playing, hero Next button, dots, score ring and badges.
- Only Home without a key was rendered and compared; hero, night, panel and night clock need the TV check.

