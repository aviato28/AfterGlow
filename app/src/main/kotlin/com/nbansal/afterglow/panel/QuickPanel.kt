package com.nbansal.afterglow.panel

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.nbansal.afterglow.HomeActivity
import com.nbansal.afterglow.core.CrashGuard
import com.nbansal.afterglow.core.Notice
import com.nbansal.afterglow.keys.KeyWatch
import com.nbansal.afterglow.ui.Ag
import com.nbansal.afterglow.ui.TvCanvas
import com.nbansal.afterglow.ui.focusSoon
import com.nbansal.afterglow.ui.tvFocus
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.runtime.CompositionLocalProvider
import com.nbansal.afterglow.ui.IconSleep
import com.nbansal.afterglow.ui.IconSound
import com.nbansal.afterglow.ui.IconPicture
import com.nbansal.afterglow.ui.IconSettings
import com.nbansal.afterglow.ui.IconPlay
import com.nbansal.afterglow.ui.IconPause
import com.nbansal.afterglow.ui.PathIcon
import com.nbansal.afterglow.ui.AccentHolder
import com.nbansal.afterglow.ui.LocalAccent
import com.nbansal.afterglow.ui.accentColor
import com.nbansal.afterglow.ui.IconPower
import com.nbansal.afterglow.ui.IconSaver
import com.nbansal.afterglow.ui.glass
import com.nbansal.afterglow.saver.Saver
import com.nbansal.afterglow.takeover.AdbShell
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val PanelWidthDp = 640f
private const val EdgeDp = 54f
private const val IdleCloseMs = 10_000L
private const val SessionPollMs = 1_500L

/**
 * The Settings-key side panel (docs/design/v3/panel.png): a sheet on the right edge of a dimmed overlay, over whatever app is playing (the app keeps running behind).
 * Takes D-pad focus; Settings again, Back or 10 s without input closes it and focus goes back to the app. Main thread only.
 * Android hides overlays on its own Settings screens and system dialogs; that is by design and cannot be changed.
 */
object QuickPanel {
    private var view: ComposeView? = null
    private var owner: PanelOwner? = null

    val isOpen get() = view != null

    fun toggle(context: Context) = if (isOpen) hide() else show(context)

    fun show(context: Context) {
        if (isOpen) return
        try {
            val wm = context.getSystemService(WindowManager::class.java)
            val o = PanelOwner().also { it.start() }
            val v = ComposeView(context).apply {
                setViewTreeLifecycleOwner(o)
                setViewTreeSavedStateRegistryOwner(o)
                setViewTreeViewModelStoreOwner(o)
                setContent {
                    TvCanvas {
                        CompositionLocalProvider(LocalAccent provides AccentHolder.current) {
                            // Slides in from the right (200 ms); nothing animates afterwards.
                            AnimatedVisibility(
                                visibleState = remember { MutableTransitionState(false).apply { targetState = true } },
                                enter = slideInHorizontally(tween(200)) { it / 3 } + fadeIn(tween(200)),
                                exit = ExitTransition.None,
                            ) { PanelContent(context, ::hide) }
                        }
                    }
                }
            }
            val params = WindowManager.LayoutParams(
                // The whole screen: the app behind is dimmed.
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply { gravity = Gravity.END or Gravity.TOP }
            wm.addView(v, params)
            view = v
            owner = o
            KeyWatch.panelsShown++
            runCatching { context.getSystemService(AudioManager::class.java).playSoundEffect(AudioManager.FX_FOCUS_NAVIGATION_UP, 0.3f) }
        } catch (e: Exception) {
            KeyWatch.lastPanelError = "${e.javaClass.simpleName}: ${e.message ?: ""}".take(160)
            CrashGuard.record(context, e)
            Notice.show(context, "The quick panel couldn't open.")
            hide()
        }
    }

    fun hide() {
        val v = view ?: return
        view = null
        runCatching { v.context.getSystemService(WindowManager::class.java).removeViewImmediate(v) }
        owner?.stop()
        owner = null
    }
}

/** A Compose window outside an activity needs its own lifecycle, saved state and view-model store. */
internal class PanelOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val registry = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry
    override val viewModelStore = ViewModelStore()

    fun start() {
        saved.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun stop() {
        registry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }
}



private val PanelShape = RoundedCornerShape(36.dp)
private val TileShape = RoundedCornerShape(26.dp)

/** One media session, for the Now playing card. The controller itself is kept apart so the card does not redraw on every poll. */
private data class Playing(val pkg: String, val title: String, val app: String, val playing: Boolean)

private fun readSession(context: Context): Pair<Playing, MediaController>? {
    try {
        val manager = context.getSystemService(MediaSessionManager::class.java) ?: return null
        // Only allowed once the NowPlayingListener was enabled over adb (switch-on); otherwise a SecurityException = no card.
        val list = manager.getActiveSessions(ComponentName(context, NowPlayingListener::class.java))
        val c = list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list.firstOrNull() ?: return null
        val pm = context.packageManager
        val app = runCatching { pm.getApplicationInfo(c.packageName, 0).loadLabel(pm).toString() }.getOrDefault(c.packageName)
        val title = c.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() } ?: app
        return Playing(c.packageName, title, app, c.playbackState?.state == PlaybackState.STATE_PLAYING) to c
    } catch (_: SecurityException) {
        return null
    } catch (e: Exception) {
        return null
    }
}

private fun loadArt(context: Context, controller: MediaController?): ImageBitmap? {
    val md = controller?.metadata
    val art = md?.getBitmap(MediaMetadata.METADATA_KEY_ART) ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
    if (art != null) return runCatching { art.asImageBitmap() }.getOrNull()
    // No picture from the session: the app's own icon, drawn small.
    return runCatching {
        val d = context.packageManager.getApplicationIcon(controller?.packageName ?: return null)
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, 96, 96)
        d.draw(android.graphics.Canvas(bmp))
        bmp.asImageBitmap()
    }.getOrNull()
}

/** Picture and Sound tiles exist only when the TV has a screen for that action. */
private fun exists(context: Context, action: String): Boolean =
    runCatching { Intent(action).resolveActivity(context.packageManager) != null }.getOrDefault(false)

/** Pauses what plays (the screensaver yields to video), then asks the TV to start its screensaver. */
private fun startScreensaver(context: Context) {
    val app = context.applicationContext
    val audio = app.getSystemService(AudioManager::class.java)
    for (action in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
        runCatching { audio.dispatchMediaKeyEvent(KeyEvent(action, KeyEvent.KEYCODE_MEDIA_PAUSE)) }
    }
    CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
        delay(1_000)
        val started = runCatching { AdbShell(app).use { Saver.startNow(it) } }
            .onFailure { CrashGuard.record(app, it) }
            .getOrDefault(false)
        if (!started) Notice.show(app, "The screensaver couldn't be started.")
    }
}

private class PanelTile(val title: String, val value: String, val icon: String, val ring: Float? = null, val onClick: () -> Unit)

@Composable
private fun PanelContent(context: Context, close: () -> Unit) {
    var lastInput by remember { mutableLongStateOf(0L) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var session by remember { mutableStateOf<Playing?>(null) }
    val controller = remember { arrayOfNulls<MediaController>(1) }
    val first = remember { FocusRequester() }
    val picture = remember { exists(context, Settings.ACTION_DISPLAY_SETTINGS) }
    val sound = remember { exists(context, Settings.ACTION_SOUND_SETTINGS) }
    val saverName = remember { Saver.shortName(Settings.Secure.getString(context.contentResolver, "screensaver_components")) }

    LaunchedEffect(Unit) { first.focusSoon() }
    LaunchedEffect(lastInput) {
        delay(IdleCloseMs)
        close()
    }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            val found = withContext(Dispatchers.Default) { readSession(context) }
            controller[0] = found?.second
            session = found?.first
            delay(SessionPollMs)
        }
    }

    fun open(intent: Intent) {
        close()
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            CrashGuard.record(context, e)
            Notice.show(context, "Couldn't open that screen.")
        }
    }

    val end = KeyWatch.sleepEndMs
    val tiles = listOfNotNull(
        PanelTile("Sleep timer", SleepTimer.subtitle(end, nowMs), IconSleep, SleepTimer.fraction(end, nowMs)) {
            val now = System.currentTimeMillis()
            nowMs = now
            KeyWatch.setSleepEnd(SleepTimer.cycle(KeyWatch.sleepEndMs, now))
        },
        if (picture) PanelTile("Picture", "TV settings", IconPicture) { open(Intent(Settings.ACTION_DISPLAY_SETTINGS)) } else null,
        if (sound) PanelTile("Sound", "TV settings", IconSound) { open(Intent(Settings.ACTION_SOUND_SETTINGS)) } else null,
        PanelTile("Screensaver now", saverName, IconSaver) {
            close()
            startScreensaver(context)
        },
        PanelTile("Turn off", "Standby", IconPower) {
            close()
            sleepTvInBackground(context)
        },
        PanelTile("All settings", "TV and Afterglow", IconSettings) {
            open(Intent(context, HomeActivity::class.java).putExtra(HomeActivity.ExtraOpen, HomeActivity.OpenSettingsMenu))
        },
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.8f))))
            .onPreviewKeyEvent { e ->
                lastInput = System.nanoTime()
                val code = e.nativeKeyEvent.keyCode
                when {
                    code == KeyEvent.KEYCODE_BACK -> { if (e.type == KeyEventType.KeyUp) close(); true }
                    // Settings again: same gate as the log watcher, so a press seen twice toggles only once.
                    (code == KeyEvent.KEYCODE_NOTIFICATION || code == KeyEvent.KEYCODE_SETTINGS) -> {
                        if (e.type == KeyEventType.KeyDown && e.nativeKeyEvent.repeatCount == 0) KeyWatch.handle(context, code)
                        true
                    }
                    else -> false
                }
            },
    ) {
        // Solid enough to read over any app (no real blur: low-end GPUs), with the one glass on top.
        Column(
            Modifier
                .padding(top = EdgeDp.dp, bottom = EdgeDp.dp, end = EdgeDp.dp)
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(PanelWidthDp.dp)
                .clip(PanelShape)
                .background(Color(0xF0181413))
                .glass(PanelShape)
                .padding(44.dp),
            verticalArrangement = Arrangement.spacedBy(30.dp),
        ) {
            session?.let { s ->
                val art = remember(s.pkg, s.title) { loadArt(context, controller[0]) }
                NowPlayingCard(s, art, controller)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(22.dp)) {
                for (row in tiles.chunked(2)) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        for (t in row) {
                            Tile(t, Modifier.weight(1f).fillMaxHeight().then(if (t === tiles[0]) Modifier.focusRequester(first) else Modifier))
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun Tile(tile: PanelTile, modifier: Modifier) {
    Box(
        modifier
            .tvFocus(TileShape, tile.onClick)
            .clip(TileShape)
            .background(Ag.Ink.copy(alpha = 0.06f))
            .padding(26.dp),
    ) {
        PathIcon(tile.icon, 44.dp, Ag.Ink, stroke = 1.6f)
        // The countdown ring, only while a timer runs.
        val ring = tile.ring
        if (ring != null && ring > 0f) {
            val accent = accentColor()
            val track = Ag.Ink.copy(alpha = 0.14f)
            Canvas(Modifier.align(Alignment.TopEnd).size(64.dp)) {
                val w = 4.dp.toPx()
                val inset = 6.dp.toPx()
                val arc = Size(size.width - 2 * inset, size.height - 2 * inset)
                drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(w))
                drawArc(accent, -90f, 360f * ring, false, Offset(inset, inset), arc, style = Stroke(w, cap = StrokeCap.Round))
            }
        }
        Column(Modifier.align(Alignment.BottomStart)) {
            Text(tile.title, style = Ag.Body.copy(fontSize = 28.sp, fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(tile.value, style = Ag.Body.copy(fontSize = 22.sp, color = Ag.Muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NowPlayingCard(s: Playing, art: ImageBitmap?, controller: Array<MediaController?>) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(TileShape)
            .background(Ag.Ink.copy(alpha = 0.05f))
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Box(Modifier.size(132.dp).clip(RoundedCornerShape(18.dp)).background(Ag.Violet.copy(alpha = 0.6f))) {
            if (art != null) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Column(Modifier.weight(1f)) {
            Text(s.title, style = Ag.Body.copy(fontSize = 30.sp, fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(s.app, style = Ag.Body.copy(fontSize = 22.sp, color = Ag.Muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            Modifier
                .size(72.dp)
                .tvFocus(CircleShape, onClick = {
                    runCatching { if (s.playing) controller[0]?.transportControls?.pause() else controller[0]?.transportControls?.play() }
                })
                .clip(CircleShape)
                .background(Ag.Ink.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            PathIcon(if (s.playing) IconPause else IconPlay, 30.dp, Ag.Ink)
        }
    }
}
