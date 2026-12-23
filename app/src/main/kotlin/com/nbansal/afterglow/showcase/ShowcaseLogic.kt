package com.nbansal.afterglow.showcase

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Small pure helpers for Showcase (unit-tested). */
object ShowcaseLogic {
    const val MIN_RAM_BYTES = 2_300_000_000L
    const val REFRESH_MS = 6 * 60 * 60 * 1000L
    const val GENRES_MS = 30L * 24 * 60 * 60 * 1000L
    /** 10 backdrops + 10 logos + a little room. */
    const val MAX_IMAGE_FILES = 24
    const val DEFAULT_ACCENT = 0xFFFFB070.toInt()
    const val DRIFT_MS = 15_000
    const val NIGHT_DIM = 0.4f

    /** Ken Burns duration: doubled in the Night glow phase. */
    fun driftMs(night: Boolean): Int = if (night) DRIFT_MS * 2 else DRIFT_MS

    /**
     * One accent per backdrop: among [pixels] (ARGB, from a 16x9 downscale) with value 0.35-0.95, the one with the highest
     * saturation, as opaque ARGB. The first one wins a tie. [DEFAULT_ACCENT] when none qualifies.
     */
    fun pickAccent(pixels: IntArray): Int {
        var best = DEFAULT_ACCENT
        var bestSat = -1f
        for (p in pixels) {
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            val max = maxOf(r, g, b)
            val min = minOf(r, g, b)
            val v = max / 255f
            if (v < 0.35f || v > 0.95f) continue
            val s = (max - min) / max.toFloat()
            if (s > bestSat) {
                bestSat = s
                best = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return best
    }

    /**
     * True when a decoded logo sits on a box. [pixels] are ARGB, row by row, [width] x [height].
     * 1. Trim the transparent margin: the bounding box of pixels with alpha > 24 (so a box inset from the image edge still counts).
     * 2. In that box, take the edge band (4% of its size, at least 1 px). A pixel is "solid" when alpha > 120 (catches semi-transparent boxes).
     * 3. Boxed when the top and bottom strips are each more than 60% solid and the left and right ones more than 40% (rounded corners),
     *    each mostly one colour (dominant colour >= 60% of its solid pixels); or when top and bottom are both over 85% (bars).
     * The sides alone never count: letters like H or E at both ends of a clean logo fill them.
     */
    fun logoIsBoxed(pixels: IntArray, width: Int, height: Int): Boolean {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return false
        var x0 = width; var y0 = height; var x1 = -1; var y1 = -1
        for (y in 0 until height) for (x in 0 until width) {
            if ((pixels[y * width + x] ushr 24) > 24) {
                if (x < x0) x0 = x
                if (x > x1) x1 = x
                if (y < y0) y0 = y
                if (y > y1) y1 = y
            }
        }
        val cw = x1 - x0 + 1
        val ch = y1 - y0 + 1
        if (x1 < 0 || cw < 16 || ch < 8) return false // nothing there, or too small to judge
        val bx = maxOf(1, cw * 4 / 100)
        val by = maxOf(1, ch * 4 / 100)
        val top = Strip(); val bottom = Strip(); val left = Strip(); val right = Strip()
        for (y in y0..y1) for (x in x0..x1) {
            val inTop = y < y0 + by
            val inBottom = y > y1 - by
            val inLeft = x < x0 + bx
            val inRight = x > x1 - bx
            if (!inTop && !inBottom && !inLeft && !inRight) continue
            val p = pixels[y * width + x]
            val solid = (p ushr 24) > 120
            if (inTop) top.add(p, solid)
            if (inBottom) bottom.add(p, solid)
            if (inLeft) left.add(p, solid)
            if (inRight) right.add(p, solid)
        }
        val box = top.boxy(60) && bottom.boxy(60) && left.boxy(40) && right.boxy(40)
        return box || (top.boxy(85) && bottom.boxy(85))
    }

    /** Counts of one strip of the edge band: pixels, solid pixels, and solid pixels per coarse colour. */
    private class Strip {
        var total = 0
        var solid = 0
        private val colours = HashMap<Int, Int>()

        fun add(argb: Int, isSolid: Boolean) {
            total++
            if (!isSolid) return
            solid++
            val key = ((argb shr 21) and 7 shl 6) or ((argb shr 13) and 7 shl 3) or ((argb shr 5) and 7)
            colours[key] = (colours[key] ?: 0) + 1
        }

        /** More than [percent]% solid, and one colour is at least 60% of the solid pixels. */
        fun boxy(percent: Int): Boolean =
            total > 0 && solid * 100 > total * percent && (colours.values.maxOrNull() ?: 0) * 100 >= solid * 60
    }

    /** TMDB region: the TV locale's country, India when the locale has none. */
    fun region(locale: java.util.Locale = java.util.Locale.getDefault()): String =
        locale.country.takeIf { c -> c.length == 2 && c.all { it in 'A'..'Z' } } ?: DEFAULT_REGION

    const val DEFAULT_REGION = "IN"

    /** Showcase is offered from 2.3 GB of total RAM (a "3 GB" TV reports about 2.5-2.9 GB). */
    fun ramOk(totalBytes: Long): Boolean = totalBytes >= MIN_RAM_BYTES

    /** Saved key shown safely: first 4 + "…" + last 4 + " (N characters)". Never the full key. */
    fun maskKey(key: String): String {
        val k = key.trim()
        if (k.isEmpty()) return "Not set"
        val n = k.length
        return if (n <= 8) "Set ($n characters)" else k.take(4) + "…" + k.takeLast(4) + " ($n characters)"
    }

    /** Message for a key that fails the format check; shows only its length. */
    fun badKeyMessage(key: String): String =
        "That does not look like a TMDB key (32 letters/digits, or a token starting eyJ) (got ${key.trim().length} characters)"

    fun totalRam(context: Context): Long {
        val info = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(info)
        return info.totalMem
    }

    /** True when the cache written at [writtenMs] is still fresh at [nowMs] (a clock that went backwards counts as stale). */
    fun fresh(writtenMs: Long, nowMs: Long, maxAgeMs: Long): Boolean = writtenMs > 0 && nowMs >= writtenMs && nowMs - writtenMs < maxAgeMs

    /** Power-of-two `inSampleSize` that keeps the decoded width at or above [targetWidth]. */
    fun sampleSize(srcWidth: Int, targetWidth: Int): Int {
        if (srcWidth <= 0 || targetWidth <= 0) return 1
        var s = 1
        while (srcWidth / (s * 2) >= targetWidth) s *= 2
        return s
    }

    /** Average colour of ARGB [pixels] as opaque ARGB; dark neutral when empty. */
    fun averageColor(pixels: IntArray): Int {
        if (pixels.isEmpty()) return 0xFF201814.toInt()
        var r = 0L; var g = 0L; var b = 0L
        for (p in pixels) {
            r += (p shr 16) and 0xFF
            g += (p shr 8) and 0xFF
            b += p and 0xFF
        }
        val n = pixels.size
        return (0xFF shl 24) or ((r / n).toInt() shl 16) or ((g / n).toInt() shl 8) or (b / n).toInt()
    }

    private fun tmdbLink(): Intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.themoviedb.org/movie/1")).addCategory(Intent.CATEGORY_BROWSABLE)

    /** Installed apps that open TMDB links: (package, label), sorted by label. */
    fun openers(context: Context): List<Pair<String, String>> {
        val pm = context.packageManager
        return runCatching {
            pm.queryIntentActivities(tmdbLink(), 0)
                .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .distinctBy { it.first }
                .filter { it.first != context.packageName }
                .sortedBy { it.second.lowercase() }
        }.getOrDefault(emptyList())
    }

    /** Watch: sends the TMDB link to [pkg]. Returns null when it was sent, else the message to show. */
    fun watch(context: Context, title: ShowTitle, pkg: String): String? {
        val openers = openers(context)
        if (openers.isEmpty()) return "No app on this TV opens TMDB links"
        if (pkg.isEmpty() || openers.none { it.first == pkg }) return "Choose an app in Settings > TV > Advanced > Tune picks"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(Tmdb.watchUrl(title))).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            null
        } catch (_: Exception) {
            "That app could not open the link"
        }
    }
}
