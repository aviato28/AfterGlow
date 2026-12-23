package com.nbansal.afterglow.saver

import com.nbansal.afterglow.home.Greeting
import com.nbansal.afterglow.takeover.Adb
import com.nbansal.afterglow.takeover.AdbWhitelist
import com.nbansal.afterglow.ui.NightPhase
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.random.Random

/** Every number the owner may want to tune, in layout px on a 1920x1080 canvas. */
object SaverStyle {
    const val Width = 1920f
    const val Height = 1080f
    const val Background = 0xFF0B0908.toInt()
    const val Warm = 0xFFF3E9DF.toInt()
    const val Secondary = 0xFFB8ADA3.toInt()
    const val ClockSize = 330f
    const val ClockWeight = 300
    const val ClockSpacing = -6f
    const val TextSize = 38f
    const val TextGap = 40f
    const val HorizonWidth = 520f
    const val HorizonBelowText = 62f
    const val SunWidth = 64f
    const val SunHeight = 32f
    const val MaxShiftX = 60
    const val MaxShiftY = 40
    const val FadeMs = 1500L
}

/** The night clock (docs/design/v3/clock-night.html), layout px on the same canvas. */
object NightStyle {
    const val ClockSize = 260f
    const val ClockSpacing = 6f
    const val ClockColor = 0xFF9A8E84.toInt()
    const val DateColor = 0xFF6A625B.toInt()
    const val DateSize = 36f
    const val ClockTop = 300f
    const val HorizonY = 760f
    const val DriftMinutes = 3L
    const val GrainSize = 256
    const val GrainAlpha = 18
}

/** Pure rules of the clock screensaver (unit-tested). */
object Saver {
    const val Component = "com.nbansal.afterglow/com.nbansal.afterglow.saver.ClockDream"
    const val ArtComponent = "com.nbansal.afterglow/com.nbansal.afterglow.saver.ArtDream"
    const val DreamX = "com.google.android.apps.tv.dreamx"

    private val DateFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)

    fun isNight(time: LocalTime) = NightPhase.isNight(time)

    /** Night clock position: a few px further every [NightStyle.DriftMinutes] minutes, back and forth around the centre. */
    fun drift(epochMinute: Long): Pair<Float, Float> {
        val step = epochMinute / NightStyle.DriftMinutes
        return (triangle(step, 10) * 4).toFloat() to (triangle(step + 3, 6) * 3).toFloat()
    }

    /** 0, 1 .. amplitude .. -amplitude .. 0 */
    private fun triangle(step: Long, amplitude: Int): Long {
        val p = Math.floorMod(step + amplitude, 4L * amplitude)
        return if (p <= 2L * amplitude) p - amplitude else 3L * amplitude - p
    }

    /** Starts the TV's screensaver now; false when neither way worked. */
    suspend fun startNow(adb: Adb): Boolean = listOf(AdbWhitelist.StartDream, AdbWhitelist.StartDreamLauncher).any { command ->
        val r = runCatching { adb.run(command) }.getOrNull()
        r != null && r.exitCode == 0 && !r.output.contains("Error") && !r.output.contains("Unknown command")
    }

    /** The Screensaver tile's second line. */
    fun shortName(value: String?): String = when (val d = describe(value)) {
        "Afterglow clock" -> "Sunset clock"
        "Afterglow artwork" -> "Artwork"
        else -> d.replaceFirstChar { it.uppercase() }
    }

    /** Always 24-hour. */
    fun clockText(time: LocalTime) = "%02d:%02d".format(time.hour, time.minute)

    fun dateText(date: LocalDate): String = DateFormat.format(date)

    /** The greeting in front of the date, or null (hidden at night). */
    fun greeting(time: LocalTime): String? = if (isNight(time)) null else Greeting.at(time).text

    /** Random shift of the group so it never leaves the screen: [left, top, right, bottom] is the group's box before the shift. */
    fun shift(random: Random, left: Float, top: Float, right: Float, bottom: Float): Pair<Float, Float> {
        val dx = random.nextInt(maxOf(-SaverStyle.MaxShiftX, (-left).toInt()), minOf(SaverStyle.MaxShiftX, (SaverStyle.Width - right).toInt()) + 1)
        val dy = random.nextInt(maxOf(-SaverStyle.MaxShiftY, (-top).toInt()), minOf(SaverStyle.MaxShiftY, (SaverStyle.Height - bottom).toInt()) + 1)
        return dx.toFloat() to dy.toFloat()
    }

    /** Plain words for the value of `screensaver_components`. */
    fun describe(value: String?): String {
        val v = value.orEmpty().trim()
        return when {
            v.isEmpty() || v == "null" -> "off"
            v.contains("com.nbansal.afterglow") && v.contains("ArtDream") -> "Afterglow artwork"
            v.contains("com.nbansal.afterglow") -> "Afterglow clock"
            v.contains(DreamX) -> "Google TV ambient mode"
            else -> "something else"
        }
    }

    /** `settings get` prints "null" for nothing. */
    fun parse(output: String): String? = output.trim().takeIf { it.isNotEmpty() && it != "null" }
}

/** Pure rules of the artwork screensaver (unit-tested). */
object ArtLogic {
    const val MIN_BACKDROPS = 3
    const val SLIDE_MS = 20_000L
    const val FADE_MS = 1_500L
    const val SCALE_FROM = 1.04f
    const val SCALE_TO = 1.10f

    /** A file in the Showcase image cache that is a backdrop (title logos and unfinished downloads are not). */
    fun isBackdropName(name: String) = !name.startsWith("logo_") && !name.endsWith(".part")

    fun available(count: Int) = count >= MIN_BACKDROPS

    /** Next picture, wrapping round. */
    fun next(index: Int, count: Int) = if (count <= 0) 0 else (index + 1) % count

    /** Drift scale after [elapsedMs] of a slide (it lasts the slide plus the fade-out); never leaves 1.04 to 1.10. */
    fun scale(elapsedMs: Long): Float {
        val p = (elapsedMs.toFloat() / (SLIDE_MS + FADE_MS)).coerceIn(0f, 1f)
        return SCALE_FROM + (SCALE_TO - SCALE_FROM) * p
    }

    /** Opacity of a slide that is fading in. */
    fun fadeIn(elapsedMs: Long): Float = (elapsedMs.toFloat() / FADE_MS).coerceIn(0f, 1f)
}

interface SaverStore {
    suspend fun previous(): String?
    suspend fun setPrevious(value: String?)
}

sealed class SaverResult(val message: String) {
    class Ok(message: String) : SaverResult(message)
    class Failed(message: String) : SaverResult(message)
}

/** Switch the TV's screensaver to the Afterglow clock or artwork and back. The old value is saved BEFORE anything is changed. */
class SaverFlow(private val adb: Adb, private val store: SaverStore) {
    private suspend fun components() = Saver.parse(adb.run(AdbWhitelist.GetScreensaver).output)

    private suspend fun put(value: String) = adb.run(AdbWhitelist.putScreensaver(value)).exitCode == 0

    suspend fun use(component: String = Saver.Component): SaverResult {
        val old = components()
        if (old != Saver.Component && old != Saver.ArtComponent) store.setPrevious(old ?: "null")
        val ok = put(component) && adb.run(AdbWhitelist.putScreensaverEnabled(true)).exitCode == 0 && components() == component
        if (ok) return SaverResult.Ok("${Saver.describe(component)} is now your screensaver. It starts after the TV's own timeout.")
        if (old != null && old != component) runCatching { put(old) }
        return SaverResult.Failed("The TV did not accept the change, so nothing was changed. Use the TV's own Screen saver page instead.")
    }

    suspend fun undo(): SaverResult {
        val old = store.previous()
            ?: return SaverResult.Failed("Nothing to undo: no earlier screensaver was saved. Choose one on the TV's own Screen saver page.")
        if (!put(old) || components() != Saver.parse(old)) return SaverResult.Failed("The TV did not accept the change. Use the TV's own Screen saver page.")
        store.setPrevious(null)
        return SaverResult.Ok("Your earlier screensaver is back: ${Saver.describe(old)}.")
    }
}
