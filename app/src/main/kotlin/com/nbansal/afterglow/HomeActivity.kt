package com.nbansal.afterglow

import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.nbansal.afterglow.core.Fix
import com.nbansal.afterglow.core.Status
import com.nbansal.afterglow.core.StatusReader
import com.nbansal.afterglow.settings.StatusPage
import com.nbansal.afterglow.takeover.AdbExplainer
import com.nbansal.afterglow.ui.ExplainerDialog
import kotlinx.coroutines.delay
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.nbansal.afterglow.apps.AppEntry
import com.nbansal.afterglow.apps.Banners
import com.nbansal.afterglow.core.AfterglowApp
import com.nbansal.afterglow.core.AppModel
import com.nbansal.afterglow.home.AllAppsScreen
import com.nbansal.afterglow.home.AppActions
import com.nbansal.afterglow.home.AppOptions
import com.nbansal.afterglow.home.HomeScreen
import com.nbansal.afterglow.home.HintLogic
import com.nbansal.afterglow.home.RemoteKeys
import com.nbansal.afterglow.home.ShowcaseUi
import com.nbansal.afterglow.home.openTvSettings
import com.nbansal.afterglow.keys.KeyWatch
import com.nbansal.afterglow.keys.KeyWatchService
import com.nbansal.afterglow.keys.QuickPanelController
import com.nbansal.afterglow.settings.QuickPanelPage
import com.nbansal.afterglow.onboarding.OnboardingScreen
import com.nbansal.afterglow.onboarding.OnboardingStep
import com.nbansal.afterglow.settings.AboutPage
import com.nbansal.afterglow.saver.Saver
import com.nbansal.afterglow.settings.AppOrderPage
import com.nbansal.afterglow.settings.AppsOnHomePage
import com.nbansal.afterglow.settings.ArtworkPage
import com.nbansal.afterglow.settings.DebugPage
import com.nbansal.afterglow.settings.ScreensaverPage
import com.nbansal.afterglow.settings.SettingsActions
import com.nbansal.afterglow.settings.SettingsValues
import com.nbansal.afterglow.settings.TunePicksPage
import com.nbansal.afterglow.settings.UpdatesPage
import com.nbansal.afterglow.settings.advancedRows
import com.nbansal.afterglow.settings.openAccessibilitySettings
import com.nbansal.afterglow.settings.settingsSections
import com.nbansal.afterglow.settings.versionName
import com.nbansal.afterglow.takeover.TakeoverStep
import com.nbansal.afterglow.settings.HiddenAppsPage
import com.nbansal.afterglow.settings.HomeButtonPage
import com.nbansal.afterglow.settings.OpenWithPage
import com.nbansal.afterglow.showcase.ShowTitle
import com.nbansal.afterglow.showcase.ShowcaseLogic
import com.nbansal.afterglow.takeover.FirmwareCheck
import com.nbansal.afterglow.takeover.Takeover
import com.nbansal.afterglow.ui.FirmwareDialog
import com.nbansal.afterglow.settings.PackagesPage
import com.nbansal.afterglow.settings.RemoteButtonsPage
import com.nbansal.afterglow.settings.SettingsPage
import com.nbansal.afterglow.settings.SpeedUpPage
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import com.nbansal.afterglow.settings.SettingsHub
import com.nbansal.afterglow.settings.SettingsHubState
import com.nbansal.afterglow.ui.AccentHolder
import com.nbansal.afterglow.ui.Ag
import com.nbansal.afterglow.ui.LocalAccent
import com.nbansal.afterglow.ui.AfterglowBackground
import com.nbansal.afterglow.ui.MenuRow
import com.nbansal.afterglow.ui.RenameDialog
import com.nbansal.afterglow.ui.TvCanvas
import com.nbansal.afterglow.ui.TvMenu
import com.nbansal.afterglow.ui.rememberGlowPhase

class HomeActivity : ComponentActivity() {
    private lateinit var model: AppModel
    private var screen by mutableStateOf(Screen.Home)
    private var homeSignal by mutableIntStateOf(0)
    private val homeFocus = mutableIntStateOf(0)
    private val allAppsFocus = mutableIntStateOf(0)
    private var optionsFor by mutableStateOf<AppEntry?>(null)
    private var renameFor by mutableStateOf<AppEntry?>(null)
    private var nameDialog by mutableStateOf(false)
    private var keyDialog by mutableStateOf(false)
    private var resumed by mutableStateOf(false)
    private var settingsMenu by mutableStateOf(false)
    private var firmwareHidden by mutableStateOf(false)
    private var learning by KeyWatch::learning
    private var learned by KeyWatch::learned

    private var adbOn by mutableStateOf(true)

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = model.refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        model = (application as AfterglowApp).model
        // A launcher must never exit on Back: go up one screen, and on Home do nothing.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (inOnboarding()) {
                    if (model.takeover.step != TakeoverStep.Idle) model.takeover.cancel()
                    else if (model.onboarding.step == OnboardingStep.Apps) { if (screen == Screen.Onboarding) screen = Screen.Settings }
                    else model.onboarding.back()
                    return
                }
                if (learning || learned != null) { learning = false; learned = null; return }
                if (screen == Screen.Settings) hubState.inContent = false
                screen.parent?.let { screen = it }
            }
        })
        openFrom(intent)
        // Restarted in the middle of switching Quick panel on or off (revoking READ_LOGS can kill the app): continue on that page.
        if (QuickPanelController.reopenMarker(this).delete()) screen = Screen.QuickPanel
        setContent {
            TvCanvas {
                val phase = rememberGlowPhase()
                // One accent everywhere: the Showcase artwork colour, else the time-of-day glow (null = the default amber and cream).
                val accent = if (model.showcaseOn && model.showcase.accent != 0) Color(model.showcase.accent) else phase.warm.takeIf { it != Ag.Amber }
                SideEffect { AccentHolder.current = accent }
                CompositionLocalProvider(LocalAccent provides accent) {
                    Box(Modifier.fillMaxSize()) {
                        AfterglowBackground(phase)
                        Content()
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        registerReceiver(packageReceiver, filter)
        model.refresh()
        model.checkIfDue()
        model.checkFirmware()
        model.showcase.refreshIfDue()
        KeyWatchService.startIfOn(this)
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        adbOn = StatusReader.adbOn(this)
        // The system may have stopped the key-watch service (low memory, an update): bring it back when the switch is on.
        if (!KeyWatch.running) KeyWatchService.startIfOn(this)
    }

    override fun onPause() {
        resumed = false
        super.onPause()
    }

    override fun onStop() {
        unregisterReceiver(packageReceiver)
        learning = false
        super.onStop()
    }

    /** Settings > Remote buttons is waiting for a press: the learner gets every key before Compose, [onKeyDown], mappings or the service. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (KeyWatch.learnerTakes(event.keyCode, event.action, event.repeatCount)) return true
        return super.dispatchKeyEvent(event)
    }

    /**
     * Learned buttons, then the ones Google TV home used to handle (Settings opens the quick panel, Netflix, Prime Video); see
     * [com.nbansal.afterglow.home.RemoteKeys.resolve]. The key watcher may see the same press in the log: [KeyWatch] runs it once.
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (event.repeatCount > 0) return RemoteKeys.resolve(keyCode, model.state.buttons, learning) != null || super.onKeyDown(keyCode, event)
        return KeyWatch.handle(this, keyCode) || super.onKeyDown(keyCode, event)
    }

    /** Quick panel > All settings (the TV's or Afterglow's). */
    private fun openFrom(intent: Intent?) {
        if (intent?.getStringExtra(ExtraOpen) == OpenSettingsMenu) {
            intent.removeExtra(ExtraOpen)
            screen = Screen.Home
            settingsMenu = true
        }
        if (intent?.getStringExtra(ExtraOpen) == OpenSettings) {
            intent.removeExtra(ExtraOpen)
            hubState.inContent = false
            screen = Screen.Settings
        }
    }

    /** Home pressed while Afterglow is already on top: back to the first tile. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            screen = Screen.Home
            optionsFor = null
            renameFor = null
            nameDialog = false
            keyDialog = false
            settingsMenu = false
            learning = false
            learned = null
            homeFocus.intValue = 0
            homeSignal++
        }
        openFrom(intent)
    }

    private fun inOnboarding() = (model.state.loaded && !model.state.onboarded) || screen == Screen.Onboarding

    private fun finishOnboarding() {
        model.finishOnboarding()
        screen = Screen.Home
    }

    private val hubState = SettingsHubState()

    private val advancedFocus = mutableIntStateOf(0)

    private fun settingsValues() = SettingsValues(
        userName = model.state.userName,
        appsOnHome = model.favourites.size,
        hidden = model.hiddenApps.size,
        artwork = when {
            !model.showcaseAllowed -> "Not on this TV"
            !model.state.artwork -> "Off"
            model.state.tmdbKey.isBlank() -> "Add a key"
            else -> "On"
        },
        tmdbKey = ShowcaseLogic.maskKey(model.state.tmdbKey),
        buttons = model.state.buttons.size,
        quickPanel = model.state.quickPanel,
        saver = Saver.describe(android.provider.Settings.Secure.getString(contentResolver, "screensaver_components")),
        status = statusSummary(),
        switchedOff = model.state.disabledExtras.size,
        updates = when {
            model.updateAvailable -> "Update available"
            model.latest != null -> "Up to date"
            else -> "Not checked yet"
        },
        version = versionName(this),
        home = Takeover.homeLabel(this),
        catcherOn = Takeover.accessibilityOn(this),
    )

    private fun settingsActions() = SettingsActions(
        open = {
            if (it == Screen.Advanced) advancedFocus.intValue = 0
            screen = it
        },
        editName = { nameDialog = true },
        toggleArtwork = {
            if (model.showcaseAllowed && model.state.tmdbKey.isNotBlank()) model.setArtwork(!model.state.artwork) else screen = Screen.Artwork
        },
        catcher = { openAccessibilitySettings(this) },
        learn = { learning = true; screen = Screen.LearnButton },
        setUpAgain = { model.restartOnboarding(); screen = Screen.Onboarding },
    )

    private fun statusSummary(): String {
        val n = Status.problems(StatusReader.read(this, model, adbOn))
        return if (n == 0) "All good" else "$n to fix"
    }

    private fun fix(f: Fix) {
        when (f) {
            Fix.DeveloperOptions -> StatusReader.openDeveloperOptions(this)
            Fix.QuickPanelPage -> { KeyWatch.sleepFailed = false; screen = Screen.QuickPanel }
            Fix.RestartWatcher -> KeyWatchService.startIfOn(this)
            Fix.ArtworkPage -> screen = Screen.Artwork
            Fix.CheckUpdates -> model.checkForUpdates()
            Fix.HomeButtonPage -> screen = Screen.HomeButton
        }
    }

    /** The calm Home line: only after the problem has lasted a few seconds (the watcher needs a moment to start). */
    @Composable
    private fun homeProblem(): String? {
        val now = if (model.loaded) Status.homeBanner(StatusReader.read(this, model, adbOn)) else null
        var shown by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(now) {
            if (now != null) delay(4_000)
            shown = now
        }
        return shown
    }

    @Composable
    private fun Content() {
        AdbExplainer.pending?.let { ExplainerDialog(AdbExplainer.Text, { AdbExplainer.accept(this) }, { AdbExplainer.dismiss() }) }
        if (inOnboarding()) {
            OnboardingScreen(model, ::finishOnboarding)
            return
        }
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                // Forward (into a child) slides in from the right, Back from the left: 180 ms slide + fade.
                val dir = if (targetState.parent == initialState) 1 else -1
                (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { dir * it / 14 }) togetherWith fadeOut(tween(90))
            },
            label = "screen",
        ) { current ->
        // Each time Home comes to the front counts towards the one-time hint.
        if (current == Screen.Home) LaunchedEffect(resumed, model.state.loaded) { if (resumed && model.state.loaded) model.countHomeVisit() }
        when (current) {
            Screen.Home -> HomeScreen(
                favourites = model.favourites,
                sleepEndMs = KeyWatch.sleepEndMs,
                showHint = model.state.loaded && HintLogic.visible(model.state.hintVisits, model.state.hintDone),
                onLongPress = { model.dismissHint() },
                userName = model.state.userName,
                focusIndex = homeFocus,
                homeSignal = homeSignal,
                updateAvailable = model.updateAvailable,
                problem = homeProblem(),
                onStatus = { screen = Screen.Status },
                onOpen = { model.launch(it.pkg) },
                onOptions = { optionsFor = it },
                onAllApps = { screen = Screen.AllApps },
                showcase = model.showcase.titles.takeIf { model.showcaseOn && it.isNotEmpty() }?.let {
                    ShowcaseUi(
                        titles = it,
                        images = model.showcase.images,
                        trim = model.showcase.trim,
                        resumed = resumed,
                        onWatch = { title -> watch(title) },
                        accent = model.showcase.accent,
                        onAccent = { c -> model.showcase.updateAccent(c) },
                        details = model.showcase.details,
                        onNeedDetails = { list -> model.showcase.ensureDetails(list) },
                        onShown = { t -> model.showcase.markShown(t) },
                        onNotInterested = { t -> model.showcase.notInterested(t) },
                    )
                },
            )
            Screen.AllApps -> AllAppsScreen(
                apps = model.visibleApps,
                recents = model.recentApps,
                refocus = homeSignal,
                focusIndex = allAppsFocus,
                onOpen = { model.launch(it.pkg) },
                onOptions = { optionsFor = it },
                onSettings = { settingsMenu = true },
                updateAvailable = model.updateAvailable,
            )
            Screen.Settings -> SettingsHub(settingsSections(settingsValues(), settingsActions()), hubState)
            Screen.Onboarding -> Unit
            Screen.AppsOnHome -> AppsOnHomePage(model)
            Screen.AppOrder -> AppOrderPage(model)
            Screen.Hidden -> HiddenAppsPage(model)
            Screen.Artwork -> ArtworkPage(model, onEditKey = { keyDialog = true })
            Screen.QuickPanel -> QuickPanelPage(model)
            Screen.RemoteButtons, Screen.LearnButton -> RemoteButtonsPage(
                model, learning, learned, canLearn = current == Screen.LearnButton,
                onLearn = { learning = true }, onPicked = { learned = null },
            )
            Screen.Screensaver -> ScreensaverPage(model)
            Screen.Status -> StatusPage(model, ::fix)
            Screen.SpeedUp -> SpeedUpPage(model)
            Screen.Updates -> UpdatesPage(model)
            Screen.About -> AboutPage(model)
            Screen.Advanced -> SettingsPage("Advanced", advancedRows(settingsValues(), settingsActions()), focus = advancedFocus)
            Screen.HomeButton -> HomeButtonPage(model)
            Screen.TunePicks -> TunePicksPage(model, onPickApp = { screen = Screen.OpenWith })
            Screen.OpenWith -> OpenWithPage(model, onPicked = { screen = Screen.TunePicks })
            Screen.Debug -> DebugPage()
            Screen.Packages -> PackagesPage()
        }
        }

        // When the last popup closes, focus goes back to the item that opened it (the screens remember their index).
        val popupOpen = optionsFor != null || renameFor != null || nameDialog || keyDialog || settingsMenu
        LaunchedEffect(popupOpen) { if (!popupOpen) homeSignal++ }

        if (!firmwareHidden && FirmwareCheck.promptDue(model.state.firmwareFlag, model.state.firmwarePromptMs, System.currentTimeMillis())) {
            // A TV update brought Google TV back: ask, never re-apply silently. Re-apply opens the normal verified flow (with its confirmations).
            FirmwareDialog(
                onReapply = { firmwareHidden = true; model.firmwareNotNow(); model.takeover.begin(); screen = Screen.HomeButton },
                onNotNow = { firmwareHidden = true; model.firmwareNotNow() },
            )
        }
        if (settingsMenu) {
            TvMenu(
                "Settings",
                listOf(
                    MenuRow("TV settings") { openTvSettings(this) },
                    MenuRow("Afterglow settings") { hubState.inContent = false; screen = Screen.Settings },
                ),
            ) { settingsMenu = false }
        }
        optionsFor?.let { app ->
            AppOptions(
                app,
                AppActions(
                    isFavourite = model.isFavourite(app.pkg),
                    onToggleFavourite = { model.toggleFavourite(app.pkg) },
                    onMoveEarlier = { model.moveEarlier(app.pkg) },
                    onMoveLater = { model.moveLater(app.pkg) },
                    onHide = { model.hide(app.pkg) },
                    onRename = { renameFor = app },
                    onInfo = { model.repo.appInfo(app.pkg) },
                    onUninstall = { model.repo.uninstall(app.pkg) },
                ),
            ) { optionsFor = null }
        }
        renameFor?.let { app ->
            RenameDialog(app.label, { model.rename(app.pkg, it) }, onDismiss = { renameFor = null })
        }
        if (nameDialog) {
            RenameDialog(
                model.state.userName, { model.setUserName(it) }, { nameDialog = false },
                title = "Your name for the greeting (optional, 20 letters at most)", maxLength = com.nbansal.afterglow.home.NAME_MAX,
            )
        }
        if (keyDialog) {
            RenameDialog(
                model.state.tmdbKey, { model.setTmdbKey(it) }, { keyDialog = false },
                title = "TMDB key (v3 key, or a v4 token starting eyJ)", maxLength = 600,
            )
        }
    }

    /** Showcase Watch: null when the TMDB link was sent, else the message to show under the buttons. */
    private fun watch(title: ShowTitle): String? = ShowcaseLogic.watch(this, title, model.state.openWith)

    companion object {
        const val ExtraOpen = "com.nbansal.afterglow.OPEN"
        const val OpenSettings = "settings"
        const val OpenSettingsMenu = "settings-menu"
    }

    @Deprecated("Deprecated in Java")
    override fun onTrimMemory(level: Int) {
        @Suppress("DEPRECATION")
        super.onTrimMemory(level)
        @Suppress("DEPRECATION")
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            Banners.clear()
            model.showcase.trimMemory()
        }
    }
}
