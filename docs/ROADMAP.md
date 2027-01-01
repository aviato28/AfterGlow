# Afterglow roadmap

Status: **0.12.0 released and LIVE on afterglow.nbansal28.com (13 Nov): download button -> newest GitHub release APK, install steps, disclaimers.**

**0.14.0 built (1 Jan 2027), not released, awaiting the owner's decision** (task 30). 0.13.0 is the latest release.

## What it is
A clean, fast home screen for Google TV / Android TV that replaces the stock Google TV launcher. Free, public, open
source, no ads, no tracking. Aimed especially at older and low-memory TVs where the stock home screen lags.
One look (no themes). Reference device: TCL 65Q6C.

## Decisions
| Topic | Decision |
|---|---|
| Distribution | GitHub Releases on this public repo (free CI minutes). Not Play Store (Play bans self-updating apps). Obtainium/F-Droid later maybe. |
| Updates of Afterglow | In-app: check GitHub Releases API (no token, public repo), download APK, install with PackageInstaller. Silent install when self-ADB is paired. |
| Updates of other apps | Left to the Play Store. Afterglow never installs other apps, so certified Netflix/Disney+/YouTube builds keep HDR, Dolby Vision, Atmos, 4K. Onboarding checks Play auto-update is on. |
| Replacing stock launcher | In-app wireless-debugging pairing ("self-ADB"), then `pm disable-user --user 0` the stock launcher. One-tap restore. Accessibility-service Home-button catcher as fallback for people who skip ADB. |
| Lost with stock launcher | Google's "Continue watching"/content rows and the Google TV notification panel. Owner OK with that. Settings and voice search stay; inputs via the remote's input key. |
| Settings | Stock Android TV settings (picture, sound, network). Afterglow only has its own small settings page (apps, takeover, updates, about). |
| Look | See Design below (Afterglow 2: `docs/design/v2/`). Clock + greeting. No weather. Lite (default) and Showcase (TMDB art, opt-in). |
| Android version | 11+ only (minSdk 30): one pairing path, less code. |
| Licence | MIT. |

## Milestones
Each milestone gets a spec in `docs/specs/` written by the planning chat before building. Model per milestone in brackets.

- **Design, M0 Foundation, M1 Launcher** [done]: look, project and CI, home screen, apps, favourites, All apps, options popup,
  settings, updater, Outfit font. Takeover verified by hand on the TCL (`docs/TAKEOVER-TCL.md`).
- **Chunk A: in-app takeover and Restore** [Sonnet, one session]: `docs/specs/M2-takeover-in-app.md`. Done, tested on the TCL (released in 0.3.0).
- **Chunk B: onboarding, "Speed up my TV", recents in All apps, clock screensaver, polish** [Sonnet, one session]: `docs/specs/M3-onboarding-speedup.md`.
- **Chunk C: speed pass and 1.0** [Sonnet]: baseline profile, cold start under 500 ms, memory check on a 2 GB TV, README with screenshots
  and the TCL recipe, v1.0 release.
- **Clock screensaver:** designed with the owner (centered thin clock on the sunset glow, tiny half-sun horizon, dim and small at night) and built as Phase 5 of Chunk B (done, awaiting CI and a TV check).

Decided NOT to build: HDMI inputs row, weather, themes, settings backup for a second TV, an accessibility Home-key catcher as the main path.

## Task list (open, do in this order)
3. **Speed and memory pass** [baseline profile + `docs/SPEED.md` built in M10; measurements on the TV pending]. Baseline profile for Home, cold start under 500 ms on the TCL, memory with Showcase images + glass + key-watch service,
   no leaks opening/closing apps, a 2 GB TV check; record numbers in the README.
4. **Showcase v2** [built, awaiting test] (owner loved the mockups, 1 Nov): `docs/design/v2/showcase2-dune.png`, `showcase2-batman.png`, `showcase2-kenburns.gif` (+ HTML).
   a. **Title logos:** TMDB `/3/{movie|tv}/{id}/images?include_image_language=en,null`, best English PNG logo (`w500`), cached with the backdrop; no logo ->
      styled text title. Logo max ~860x260 dp, soft glow behind.
   b. **Ken Burns drift:** backdrop scales 1.04 -> 1.10 and pans ~40 dp over the 15 s, GPU transform only (graphicsLayer), stops when Home isn't resumed or focus leaves the hero.
   c. **Colour matched to the artwork:** one accent per backdrop (downscale to 16x9, most saturated mid-bright color) -> focus ring/glow, score ring, dots, shelf tint,
      bottom glow. Fallback amber.
   d. **Details:** score ring (vote_average x10), age certification for India (`/release_dates` movies, `/content_ratings` tv, region IN, fall back to US), runtime,
      up to 2 genres, "New on streaming" badge (released within 60 days). One details call per title, cached with the 6 h refresh. NO 4K/Dolby Vision badges.
5. **Showcase night mode** [built, awaiting test]: in the Night glow phase (21-05) the artwork dims ~40% and the drift slows; matches the Lite glow phases.
6. **Artwork screensaver** [built, awaiting test]: a second screensaver choice next to the sunset clock: cached Showcase backdrops (no extra network), slow crossfade + drift, small clock.
   Only offered when Showcase has a working key. Same "don't start while video plays" rule.
7. **Dead code clean-up** [built, M10]: remove what M4/M5/M7 left behind (old list panel, unused icons, Local logcat reader and `GrantLogs` remnants, old Learn paths). No behaviour change.
8. **README + website for the v2 look:** real screenshots (`adb exec-out screencap -p > home.png` from the laptop -> `docs/screenshots/`), and a download button on
   afterglow.nbansal28.com linking to the latest release APK.
9. **"Speed up my TV" list update** [built, M10; `youtube.tvmusic` taken off the never-offered list] (owner's package lists, 1 Nov; folded into M10). Verified safe (already off on the owner's TV, TV fine): tclhome_passive,
   channelplus, partnercustomizer, interactive, exhibit, esticker, ocean.instructions, repairguide. REMOVE `com.google.android.tv.remote.service` (owner uses the
   phone remote). `dreamx`: reason says "only if you use Afterglow's screensaver (also holds the TV's screensaver settings)". ADD (owner doesn't use them):
   `com.tcl.smartalexa` (Alexa), `com.tcl.magiconnectfree` (TCL phone app), `com.google.android.youtube.tvmusic` (YouTube Music), `com.google.android.play.games`,
   `com.tcl.usercenter` (TCL account), `com.tcl.hotelmenu` (hotel mode), `com.tcl.logkit` (TCL log collector), `tv.mopa.ginga` (Brazil broadcast extras).
   NOT added: AirPlay (`com.tcl.airplay2`, `com.mediatek.AirplayAPK`, `com.mediatek.airplaydaemon`) and `com.tcl.miracast` (owner uses them sometimes).
   Never listed: mediashell (Chromecast), katniss (voice), netflix.tokenmanager, ui_mediaCenter, gamebar, factory.view. All stay unticked by default.
10. Release 1.0 after 1-3 and 9.
11. **Remove the phone companion** [BUILT (M15), awaiting TV test] (owner, 6 Dec: "doesn't work, useless, not needed"; replaces the M11 companion). Delete it completely, no setting left behind:
    `companion/` package (Controller, Store, Server, Service, Logic, Api, Backup), `settings/CompanionPage.kt` and its Settings entry, the companion
    foreground service + manifest entries (and INTERNET use only if TMDB/updates don't need it: they do, keep it), prefs keys (clear them once on upgrade),
    the `qrcodegen` dependency, the `input keyevent` / `input text` whitelist patterns in `AdbShell` (only the companion used them), the M11 spec ->
    mark "Removed", `docs/design/v2/companion-*`. Check nothing else (key watcher, Home button) imports from `companion/`.
    Also: CLAUDE.md "Never" line drops the local-network-server sentence; website (`nbansal28-site/afterglow/index.html`) drops the "Phone companion"
    feature card and the FAQ/privacy mention. Backup/restore goes with it (revisit later only if the owner asks).
12. **Feel and polish pass** [BUILT (M12), awaiting owner test on the TV]**:** spring-physics focus movement, screens slide instead of cutting, shared-element transitions (tile/poster grows into its page),
    all under 200 ms; one accent everywhere (Lite time-of-day glow / Showcase artwork colour tints Settings and the panel too); a consistent icon set;
    v2 typography and glass on every Settings page (they still look v1). Mockups first.
13. **Beyond the TCL:** takeover recipes + checks for Chromecast with Google TV, Sony, Xiaomi; Fire TV "watcher" mode (cover Amazon's home, which can't be
    replaced); testers with other TVs; 1.0 launch (website, screenshots, Obtainium/F-Droid listing).
14. **Showcase fixes + better picks** [BUILT, awaiting owner test] (owner, 12 Nov; how it works today: TMDB trending/all/week, top 10, 6 h refresh -> same titles for days; it only
    rotates while focus is in the hero, so it sticks while you're on Favourites).
    a. **Logo box:** some TMDB logos have a solid background. Reject a logo whose border pixels are mostly opaque (sample the edges after decode); try the next
       logo, else the styled text title.
    b. **Smoother rotation:** rotate every 10 s always while Home is in front (also when focus is on Favourites); preload the next backdrop + logo before the switch;
       700 ms crossfade; drift continues across the switch.
    c. **Bigger, fresher pool (~50):** trending day + week, popular movies/tv, now playing in India, top rated; shuffle; don't repeat titles shown in the last 3 days.
    d. **Only what you can watch:** read the installed streaming apps (Netflix, Prime Video, Hotstar, SonyLIV, Zee5, ...) and use TMDB `discover` with
       `watch_region=IN&with_watch_providers=<ids>` for most of the pool; small "On Netflix" badge.
    e. **Your taste (optional):** genres more/less, languages (English, Hindi, Korean...) in Settings > Look; long-press OK on a title = "Not interested" (never shown again).
Mockups 12 Nov (owner asked for basic ones): `docs/design/v2/companion-tv.png`, `companion-phone.png` (task 11, now being removed), `settings-v2.png` (task 12: Settings with a left
rail of icon sections and glass rows).
15. **Explain USB debugging in the app** [BUILT (M16), awaiting TV test] (owner, 14 Nov): the owner switched USB debugging off because of repeated "Allow USB debugging?" prompts, which
    silently broke the quick panel over other apps (key watcher reads the log over loopback adb) and also disables Restore, auto-restore, companion typing and Speed up.
    Root cause of the prompts: Afterglow's own loopback connection (key watcher reconnects regularly) without "Always allow" ticked; the key is stable in filesDir.
    a. Before the first adb use (and on the Quick panel / Home button pages): one-time explainer "The TV will ask 'Allow USB debugging?'. That's Afterglow on this TV:
       tick Always allow." b. If debugging is off (`Settings.Global.ADB_ENABLED == 0`) while a feature needs it: a calm banner on Home and the Quick panel page naming
       what stopped working and how to turn it back on. c. Key watcher: back off reconnects (5 s -> 60 s max) when the connection is refused, so it never spams prompts.
16. **Boxed title logos in the Showcase carousel** [BUILT (M15), awaiting TV test] (owner, 3 Dec): some titles still show a box around the logo. Today's check (`ShowcaseLogic.logoIsBoxed`)
    only catches a box that fills the image's outer 4% edge with alpha > 200, so it misses: a box inset from the edge (transparent margin, then the box),
    rounded corners, semi-transparent boxes (alpha 100-200) and top/bottom bars only. Fix: trim the transparent margin first (bounding box of alpha > 24),
    then test that box's edge band with a lower alpha bar (> 120) and a "mostly one colour" check, so real logos with a thick outline aren't rejected.
    (It already tries up to 5 English/no-language logos, then the text title.) Unit tests with synthetic boxed/inset/rounded/clean logos.
    Owner to send 1-2 photos and the titles, to confirm it's the logo image and not our own card border.
17. **Sleep timer didn't turn the TV off** [BUILT (M15), awaiting TV test] (owner, 20 Dec: 45 min set, TV still on 5 h later). Suspects: (a) `input keyevent KEYCODE_SLEEP` over loopback adb is
    ignored by the TCL or the adb call failed (error only goes to CrashGuard, silently); (b) the KeyWatchService was killed and restarted after the end time, and
    `SleepTimer.plan` drops a passed timer. Owner checks: Quick panel "Turn off now", About -> last problem, a 15-min timer (does the 1-min warning show?).
    Fix: exact `AlarmManager` alarm (setExactAndAllowWhileIdle) as the clock instead of a coroutine delay; on firing try KEYCODE_SLEEP, then KEYCODE_POWER if the
    screen is still on after 5 s; if both fail show "Couldn't turn the TV off" on screen. A timer that passed less than 10 min ago while the TV stayed on still fires.
18. **Sunset clock night version** [BUILT (M18), awaiting TV test] (owner, 10 Dec): 21-05 near-black background (LCD backlight), clock ~60% brightness, a dim crescent moon instead of the sun,
    fine grain to hide banding; slow position drift every few minutes (OLED-safe for other TVs).

**Afterglow 3: "one product" pass** (owner, 23 Dec: "all your suggestions"; mockups in `docs/design/v3/`). Promise: turn on the TV -> your apps instantly, beautiful.
Most people never open Settings. Order: 19 -> 20 -> 21 first (trust, complexity, identity), then the rest.
19. **Status screen + no silent failures.** [BUILT (M16), awaiting TV test] Settings -> TV -> Status: one row per feature (Quick panel, Settings key in other apps, sleep timer, artwork/TMDB,
    updates, Home takeover) with a green/red dot, one plain sentence, and one Fix button when red (e.g. "USB debugging is off" -> opens Developer options).
    Any feature that fails says so on screen once (toast/banner), never only in CrashGuard. Small banner on Home when something important is off. Folds in task 15.
20. **One Home, four Settings pages.** [BUILT (M17), awaiting TV test] Drop the Lite/Showcase choice: artwork when a TMDB key is set, the warm gradient + greeting when not (`home-day/-night/-nokey`).
    Settings left rail: **Home** (apps, order, hidden apps, artwork on/off + key), **Remote** (Quick panel, button actions), **Screensaver**, **TV** (Status,
    Tidy up, Updates, About, Advanced). Advanced holds: Home-key catcher, Restore Google TV, Learn a button, Tune picks, debug info. Migrate existing prefs silently.
21. **Night across the whole app (21:00-05:00).** [BUILT (M18), awaiting TV test] One night phase shared by Home, Quick panel and screensavers: near-black backgrounds, text ~60%, artwork dimmed
    ~40%, no bright whites. Includes task 18. This is Afterglow's signature: a TV home that knows it's night.
22. **Hide the taste knobs.** [BUILT (M17), awaiting TV test] More of/Less of, languages, genres, "Open titles with" move to Advanced -> Tune picks with good defaults (region from the TV locale).
23. **Tidy up my TV, one button.** [BUILT (M17), awaiting TV test] Speed up becomes "Tidy up my TV (recommended)" applying the verified-safe preset; "Customise" opens today's list. Restore stays.
24. **Remote keys just work.** [BUILT (M16), awaiting TV test] Ship known key codes for TCL and Google remotes (Netflix 4062, Prime 4099, Settings 83, YouTube when learned) so mapping needs no
    learning; Learn a button moves to Advanced.
25. **Home details.** [BUILT (M18), awaiting TV test] First favourite focused on open (one press to the top app); one row of favourites + "All apps"; a one-time "Hold OK for options" hint;
    sleep-timer chip near the clock while a timer runs; no boxed logos ever (task 16, else clean text title).
26. **Quick panel as the star** [BUILT (M18), awaiting TV test] (`panel.png`): Now playing on top, then big tiles: Sleep timer (countdown ring), Picture mode, Sound mode, Screensaver now,
    Turn off, All settings. Fewer, bigger tiles; soft open sound. Picture/Sound mode only if the TV exposes them (check TCL intents; else leave out).
27. **First run in three screens** [BUILT (M17), awaiting TV test] (`setup-1..3`): Your apps (most-used pre-ticked) -> Make Afterglow your Home (with the one-time "Your TV asks once. Tick
    Always allow." USB debugging explainer) -> All set. Every other permission is asked only when its feature is switched on.
28. **One design sheet.** [BUILT (M18), awaiting TV test] One font (Outfit 300/500), one glass style, one motion curve, fewer borders/labels, more empty space; check every screen against
    `docs/design/v3/`. Update the Design section below when v3 is approved.
29. **Ship 1.0 properly:** after 17-28 + the pending TV tests: README + website with real screenshots, a 20-s video, one line: "The calm, fast home for your
    Google TV." Gates: cold start < 0.5 s, one press to the top app, no feature can fail silently.
30. **Old quick panel and Settings back** [BUILT, not released, awaiting TV test] (owner, on 0.13.0: the new quick settings look bad and lost useful things).
    Quick panel as in 0.12.0 (`docs/design/v2/quick-panel.png`) plus a "Screensaver now" tile and on-screen failure messages; replaces task 26.
    Settings as in 0.12.0 (`docs/design/v2/settings-v2.png`), replacing the four sections of task 20, without Phone companion. Home & look: name, apps,
    order, hidden, artwork, TMDB key, Tune picks, Home button. Remote & panel: buttons, Quick panel, Learn a button, Home-key catcher. Screensaver.
    Speed up my TV: Tidy up, Installed packages. About: Status, Updates, About, Set up again, Debug info. The Advanced page is gone.
    Home, artwork, night look, screensaver clock and first run stay as in 0.13.0.

Decided NOT to add (owner, 12 Nov): universal search, "Jump back in"/where to watch/watchlist (the owner's movie app does that), kids/guest mode, bedtime,
movie-night, inputs tile.

## Waiting for the owner
- **Brightness bar** instead of volume in the quick panel: TCL keeps Backlight outside `settings` (discovery 1 Nov). Next if resumed: `adb logcat` while changing Backlight.
- **QR code key entry** (phone page on the local network to paste the TMDB key): owner to decide.
- **YouTube remote button:** learn it with Learn a button; a built-in mapping needs its key code from the Quick panel diagnostics.
- **Penumbra+ accepts TMDB links** (change in that app; note given to the owner 1 Nov) -> then pick it in Look > Open titles with.

## Built, awaiting a TV test
- Safety (M8): auto-restore of Google TV after 3 crashes in 2 min (note in Settings > About), and the firmware check ("A TV update brought Google TV back. Re-apply takeover?").
- Quick panel v2 (M4, M4.2, M5, M7.1): overlay over any app via the Adb log reader, heartbeat, no boot popup, Now playing, Sleep, Sleep timer, 6 tiles
  (Bluetooth/Accessibility removed). Owner confirmed the panel works in YouTube and Penumbra+.
- Remote buttons: Settings/Netflix/Prime built-ins, Learn a button (also from the log), "Stop TCL Channel opening too".
- Lite home v2 (M6) and Showcase (M7, M7.1; TMDB key works, 1 Nov).
- Screensaver yields while video plays (HDMI input not checked).

## Parked / decided
- **TCL Settings side bar:** lives in the Google TV launcher (`launcherx/.dashboard.DashboardHandler`), which the takeover disables, and Afterglow can't win Home
  any other way (priority 0 vs 2). Can't coexist; the Afterglow quick panel replaces it.
- Only the TCL 65Q6C has been tested; other brands and Fire TV untested.

## Later (not v1)
Folders, remote-button remapping, Obtainium listing.

## Design
Afterglow 3: the mockups in `docs/design/v3/` (`base.css` holds the tokens). Exception (task 30): the quick panel and Settings follow
`docs/design/v2/quick-panel.png` and `settings-v2.png` (solid warm fill on the focused tile or section, ring on its edge).
- Mood: the sky just after sunset. Near-black base `#0B0908`; warm white text `#F3E9DF`, secondary `#B8ADA3`; amber `#FFB070`, rose `#E8607A`, violet `#5B3F8C`.
- One font (Outfit, weights 300 and 500 only), one glass (faint gradient + hairline), one motion spring. Few borders and labels, lots of empty space.
- Home: logo top-left, clock top-right (sleep chip beside it), artwork hero with one Open button, or a big greeting over the sunset without a key;
  one row of favourites + "All apps". Settings is on the All apps screen; the quick panel links to Afterglow settings.
- Focus: 6% lift, 3 dp cream ring `#FFD9B0` standing 4 dp off, amber glow. Tiles 22 dp, panel tiles 26 dp, sheet 36 dp, pills 32 dp.
- Night (21:00-05:00) is one phase for Home, quick panel and screensavers: text `#988D83` / `#6F665E`, artwork about 40% darker, app tiles dimmed, no bright whites.
  The night clock is near-black with fine grain, a crescent moon and a slow drift.
- Glow strength follows the time of day. No animation loops on Home besides the artwork drift and short fades.
