# M17 — One Home, four Settings pages, tidy up, first run (ROADMAP tasks 20, 22, 23, 27)

Read `CLAUDE.md`, ROADMAP tasks 20, 22, 23, 27 and mockups `docs/design/v3/settings.png`, `home-day.png`, `home-nokey.png`, `setup-1..3.png`.
Read only files you change. No new dependencies. Don't restyle beyond what these screens need (M18 does the look pass).

1. **One Home (task 20):** remove the Lite/Showcase choice. Artwork Home when a TMDB key is set and Showcase is allowed by RAM (existing gate), else the
   gradient + greeting Home. Settings -> Home has "Artwork" on/off (on by default when a key exists). Migrate the old home-style pref silently.
2. **Four Settings sections (task 20):** left rail Home / Remote / Screensaver / TV. Home: apps, order, hidden apps, artwork + TMDB key. Remote: Quick panel,
   button actions. Screensaver: as today. TV: Status (M16 page), Tidy up my TV, Updates, About, Advanced. Advanced: Home-key catcher, Restore Google TV,
   Learn a button, Tune picks, debug info / last problem. Every existing function stays reachable.
3. **Tune picks (task 22):** More of/Less of, languages, genres, "Open titles with" move under Advanced -> Tune picks; default region from the TV locale.
4. **Tidy up my TV (task 23):** one button applying the verified-safe recommended preset (the existing list's default ticks, never `dreamx` or warned items),
   subtitle "Recommended · N apps switched off"; "Customise" opens today's list; Restore unchanged. Same safety checks as today.
5. **First run in three screens (task 27):** Your apps (most-used pre-ticked, using usage/recents if available, else today's defaults; ordering is done
   later on Home with left/right), Make Afterglow your Home (with the USB debugging "tick Always allow" line), All set. Other permissions are asked only when
   their feature is switched on. Existing users never see first run again.

Tests: update/replace affected screen tests; add a test that all old Settings functions are reachable in the new tree.
`./gradlew :app:testDebugUnitTest :app:assembleDebug` pass. Commit locally, never push. ROADMAP 20/22/23/27 -> "BUILT (M17), awaiting TV test". "## Not done" at end.

## Not done
- Nothing checked on a real TV.
- Home without artwork keeps today's layout (the `home-nokey.png` shelf/pill look is M18/task 25).
- Most-used pre-ticks use only Afterglow's own recents (no usage-access permission), so a new install gets the usual defaults.

Choices the spec left open:
- The shipped debloat list ticks nothing, so the preset is the 8 packages verified safe in ROADMAP task 9 (`Debloat.Recommended`). It still asks to confirm.
- Setup screen 2 has a "Not now" button, so nobody is forced into the takeover (which keeps both of its confirmations).
- The old "Keep apps updating" (Play Store) setup step is gone with the move to three screens.
- Settings > Home also holds "Your name"; Advanced also holds "Installed packages" and "Set up again".
