package com.nbansal.afterglow.panel

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.nbansal.afterglow.HomeActivity
import com.nbansal.afterglow.core.AfterglowApp
import com.nbansal.afterglow.core.CrashGuard
import com.nbansal.afterglow.core.Notice
import com.nbansal.afterglow.keys.KeyWatch
import com.nbansal.afterglow.takeover.Adb
import com.nbansal.afterglow.takeover.AdbShell
import com.nbansal.afterglow.takeover.AdbWhitelist
import com.nbansal.afterglow.ui.Ag
import com.nbansal.afterglow.ui.NightSync
import com.nbansal.afterglow.ui.densityOf
import com.nbansal.afterglow.ui.focusSoon
import com.nbansal.afterglow.ui.tvFocus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Pure rules of the sleep timer (unit-tested). The clock side runs in [com.nbansal.afterglow.keys.KeyWatchService]. */
object SleepTimer {
    /** OK on the tile cycles through these; 0 = off. */
    val Steps = listOf(0, 15, 30, 45, 60, 90)
    const val WarnMs = 60_000L
    private const val MinuteMs = 60_000L

    fun next(minutes: Int): Int = Steps[(Steps.indexOf(minutes).coerceAtLeast(0) + 1) % Steps.size]

    /** The step a running timer counts as (after a restart only the end time is known): the smallest one that still covers it. */
    fun stepFor(remainingMs: Long): Int =
        if (remainingMs <= 0) 0 else Steps.firstOrNull { it > 0 && it * MinuteMs >= remainingMs } ?: Steps.last()

    fun endFor(minutes: Int, nowMs: Long): Long = if (minutes <= 0) 0L else nowMs + minutes * MinuteMs

    /** New end time after one OK press. */
    fun cycle(endMs: Long, nowMs: Long): Long = endFor(next(stepFor(endMs - nowMs)), nowMs)

    private fun minutesLeft(endMs: Long, nowMs: Long) = (endMs - nowMs + MinuteMs - 1) / MinuteMs

    fun subtitle(endMs: Long, nowMs: Long): String = if (endMs <= nowMs) "Off" else "${minutesLeft(endMs, nowMs)} min left"

    /** The chip by Home's clock, or null when no timer runs. */
    fun chip(endMs: Long, nowMs: Long): String? = if (endMs <= nowMs) null else "Sleep in ${minutesLeft(endMs, nowMs)} min"

    /** Countdown ring: what is left of the chosen step, 0 to 1. */
    fun fraction(endMs: Long, nowMs: Long): Float {
        val left = endMs - nowMs
        return if (left <= 0) 0f else (left.toFloat() / (stepFor(left) * MinuteMs)).coerceIn(0f, 1f)
    }

    /** A timer that ended less than this long ago still fires when the service restarts; an older one is dropped (never on boot). */
    const val GraceMs = 10 * MinuteMs

    /** Seconds the TV gets to react to each key before the next one is tried. */
    const val KeyWaitMs = 5_000L

    class Plan(val warnAfterMs: Long, val sleepAfterMs: Long)

    /**
     * What to wait for, also after a service restart: null when off or ended more than [GraceMs] ago.
     * One that ended within the grace time gets Plan(0, 0): turn off now (the off routine skips it if the screen is already off).
     */
    fun plan(endMs: Long, nowMs: Long): Plan? = when {
        endMs <= 0 || endMs < nowMs - GraceMs -> null
        endMs <= nowMs -> Plan(0, 0)
        else -> Plan((endMs - WarnMs - nowMs).coerceAtLeast(0), endMs - nowMs)
    }

    /**
     * The off routine: KEYCODE_SLEEP, then KEYCODE_POWER if the screen is still on after [KeyWaitMs]. True when the screen is off at the end
     * (or was already). [onError] gets each adb failure; a failed key does not stop the next one.
     */
    suspend fun turnOff(
        adb: Adb,
        interactive: () -> Boolean,
        wait: suspend (Long) -> Unit = { delay(it) },
        onError: (Exception) -> Unit = {},
    ): Boolean {
        if (!interactive()) return true
        for (key in listOf(AdbWhitelist.Sleep, AdbWhitelist.Power)) {
            try {
                adb.run(key)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e)
            }
            wait(KeyWaitMs)
            if (!interactive()) return true
        }
        return false
    }
}

/** Exact alarms for the sleep timer: the warning one minute before and the turn-off itself, delivered to [SleepReceiver]. */
object SleepAlarm {
    const val ActionWarn = "com.nbansal.afterglow.SLEEP_WARN"
    const val ActionOff = "com.nbansal.afterglow.SLEEP_OFF"

    private fun pending(context: Context, action: String, create: Boolean): PendingIntent? {
        val intent = Intent(context, SleepReceiver::class.java).setAction(action)
        val flags = PendingIntent.FLAG_IMMUTABLE or (if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE)
        return PendingIntent.getBroadcast(context, if (action == ActionWarn) 1 else 2, intent, flags)
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        for (a in listOf(ActionWarn, ActionOff)) pending(context, a, false)?.let { am.cancel(it); it.cancel() }
    }

    /** Replaces both alarms for [endMs]; none when off (0) or too old ([SleepTimer.plan] is null). Returns false when there is nothing to wait for. */
    fun schedule(context: Context, endMs: Long, nowMs: Long): Boolean {
        cancel(context)
        val plan = SleepTimer.plan(endMs, nowMs) ?: return false
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        val warnAt = nowMs + plan.warnAfterMs
        // Skip a warning that would only show for no time: with less than a minute left it comes at once anyway.
        pending(context, ActionWarn, true)?.let { setAt(context, am, warnAt, it) }
        pending(context, ActionOff, true)?.let { setAt(context, am, nowMs + plan.sleepAfterMs, it) }
        return true
    }

    /** Exact when allowed; otherwise an alarm-clock alarm (exact, needs no permission); last resort: inexact but still while idle. */
    private fun setAt(context: Context, am: AlarmManager, atMs: Long, pi: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, pi)
            } else {
                val show = PendingIntent.getActivity(
                    context, 3, Intent(context, HomeActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                am.setAlarmClock(AlarmManager.AlarmClockInfo(atMs, show), pi)
            }
        } catch (e: Exception) {
            CrashGuard.record(context, e)
            Notice.show(context, "The sleep timer may run late on this TV.")
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, pi) }
        }
    }
}

/** Receives the sleep alarms. The turn-off runs on the app's own scope under a wake lock: it takes longer than a receiver may. */
class SleepReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        when (intent.action) {
            SleepAlarm.ActionWarn -> SleepWarning.show(app)
            SleepAlarm.ActionOff -> {
                val lock = runCatching {
                    app.getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "afterglow:sleep")
                        .apply { acquire(60_000L) }
                }.getOrNull()
                CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
                    try {
                        SleepWarning.hide()
                        // Clear first: a restarted service must not run this timer a second time.
                        KeyWatch.setSleepEnd(0L)
                        runCatching { (app as AfterglowApp).model.prefs.setSleepEnd(0L) }
                        sleepTv(app)
                    } finally {
                        runCatching { lock?.release() }
                    }
                }
            }
        }
    }
}

/** Turns the TV off (standby): sleep key, then power key. When both fail, says so on screen and in the last-problem record. */
suspend fun sleepTv(context: Context): Boolean {
    val pm = context.getSystemService(PowerManager::class.java)
    var off = false
    try {
        off = AdbShell(context.applicationContext).use { adb ->
            SleepTimer.turnOff(adb, { pm?.isInteractive != false }, onError = { CrashGuard.record(context, it) })
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        CrashGuard.record(context, e)
    }
    KeyWatch.sleepFailed = !off
    if (!off) {
        CrashGuard.record(context, IllegalStateException("Couldn't turn the TV off: sleep and power keys did not switch the screen off"))
        SleepWarning.showFailure(context)
    }
    return off
}

fun sleepTvInBackground(context: Context) {
    CoroutineScope(SupervisorJob() + Dispatchers.Main).launch { sleepTv(context) }
}

/** "TV turns off in 1 minute" with a focused Cancel button, as a small overlay at the bottom centre. Main thread only. */
object SleepWarning {
    private var view: ComposeView? = null
    private var owner: PanelOwner? = null

    fun show(context: Context) = present(context) {
        WarningContent("TV turns off in 1 minute", "Cancel") { KeyWatch.setSleepEnd(0L); hide() }
    }

    /** "Couldn't turn the TV off", until OK is pressed. */
    fun showFailure(context: Context) = if (!android.provider.Settings.canDrawOverlays(context)) {
        Notice.show(context, "Couldn't turn the TV off")
    } else present(context) { WarningContent("Couldn't turn the TV off", "OK") { hide() } }

    private fun present(context: Context, content: @Composable () -> Unit) {
        hide()
        try {
            val wm = context.getSystemService(WindowManager::class.java)
            val o = PanelOwner().also { it.start() }
            val v = ComposeView(context).apply {
                setViewTreeLifecycleOwner(o)
                setViewTreeSavedStateRegistryOwner(o)
                setViewTreeViewModelStoreOwner(o)
                setContent {
                    NightSync()
                    CompositionLocalProvider(densityOf(LocalContext.current)) { content() }
                }
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; y = 80 }
            wm.addView(v, params)
            view = v
            owner = o
        } catch (e: Exception) {
            CrashGuard.record(context, e)
            Notice.show(context, "The sleep timer message couldn't be shown.")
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

@Composable
private fun WarningContent(message: String, button: String, onCancel: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.focusSoon() }
    val shape = RoundedCornerShape(36.dp)
    Column(
        Modifier.padding(24.dp).background(Color(0xE61C1614), shape).padding(horizontal = 48.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text(message, style = Ag.Label.copy(color = Ag.Ink))
        Text(
            button,
            style = Ag.Label.copy(color = Color(0xFF1A1210)),
            modifier = Modifier
                .width(260.dp)
                .focusRequester(focus)
                .tvFocus(RoundedCornerShape(30.dp), onCancel)
                .background(Ag.Ring, RoundedCornerShape(30.dp))
                .padding(vertical = 16.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}
