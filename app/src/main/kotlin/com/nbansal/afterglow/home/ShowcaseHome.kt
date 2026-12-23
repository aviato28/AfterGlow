package com.nbansal.afterglow.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nbansal.afterglow.showcase.ShowDetails
import com.nbansal.afterglow.showcase.ShowImage
import com.nbansal.afterglow.showcase.ShowTitle
import com.nbansal.afterglow.showcase.ShowcaseImages
import com.nbansal.afterglow.showcase.Tmdb
import com.nbansal.afterglow.showcase.ShowcaseLogic
import com.nbansal.afterglow.ui.Ag
import com.nbansal.afterglow.ui.MenuRow
import com.nbansal.afterglow.ui.NightPhase
import com.nbansal.afterglow.ui.TvMenu
import com.nbansal.afterglow.ui.tvFocus
import kotlinx.coroutines.delay

const val ROTATE_MS = 10_000L
const val FADE_MS = 700

/** What the Showcase hero needs. [resumed]: Home is in front (rotation stops otherwise). [onWatch] returns a message, or null when sent. */
class ShowcaseUi(
    val titles: List<ShowTitle>,
    val images: ShowcaseImages,
    val trim: Int,
    val resumed: Boolean,
    val onWatch: (ShowTitle) -> String?,
    /** Current accent (ARGB, 0 = none) and the setter the hero calls when a new backdrop is ready. */
    val accent: Int = 0,
    val onAccent: (Int) -> Unit = {},
    /** Details fetched so far (id -> logos, age rating...), and the call that fetches them for the next few titles. */
    val details: Map<Int, ShowDetails> = emptyMap(),
    val onNeedDetails: (List<ShowTitle>) -> Unit = {},
    /** The title came on screen (not picked again for 3 days) / was marked "Not interested" in the long-press menu. */
    val onShown: (ShowTitle) -> Unit = {},
    val onNotInterested: (ShowTitle) -> Unit = {},
)

private fun ShowTitle.with(details: Map<Int, ShowDetails>): ShowTitle = details[id]?.let { copy(details = it) } ?: this

private val ButtonShape = RoundedCornerShape(32.dp)

// Ken Burns: scale 1.04 -> 1.10 and a pan of about 40 dp over the drift time.
private const val KB_START = 1.04f
private const val KB_END = 1.10f
private const val KB_PAN_DP = 40

/** "2024  ·  Drama  ·  ★ 8.1  ·  On Netflix", missing parts left out. */
private fun metaLine(title: ShowTitle): String = (
    Tmdb.infoParts(title) + listOfNotNull(
        title.rating.takeIf { it.isNotEmpty() }?.let { "★ $it" },
        title.via.takeIf { it.isNotEmpty() }?.let { "On $it" },
    )
    ).joinToString("  ·  ")

/**
 * Backdrop, shades, title, meta, overview and Open (docs/design/v3/home-day.png). Rotates every 10 s
 * with a 700 ms crossfade whenever Home is in front (whatever has focus). Only the current and next bitmap are held. Long-press OK = "Not interested".
 */
@Composable
fun ShowcaseHero(ui: ShowcaseUi, onLongPress: () -> Unit = {}) {
    val titles = ui.titles
    var index by remember(titles) { mutableIntStateOf(0) }
    val safe = index.coerceIn(titles.indices)
    val title = titles[safe].with(ui.details)
    val next = titles[(safe + 1) % titles.size].with(ui.details)
    var menuFor by remember { mutableStateOf<ShowTitle?>(null) }
    // Where the old art's drift stopped, so it holds that pose while the new one fades in.
    var leavingPose by remember { mutableFloatStateOf(1f) }
    var notice by remember(safe) { mutableStateOf("") }
    var current by remember { mutableStateOf<ShowImage?>(null) }
    var previous by remember { mutableStateOf<ShowImage?>(null) }
    var seenTrim by remember { mutableIntStateOf(ui.trim) }
    val fade = remember { Animatable(1f) }
    var logo by remember(safe) { mutableStateOf<ImageBitmap?>(null) }
    val night = Ag.night
    val accent = Color(current?.accent ?: ShowcaseLogic.DEFAULT_ACCENT)
    // Ken Burns: one Animatable (0 -> 1) per title; it only runs while Home is in front.
    val drift = remember(safe) { Animatable(0f) }
    val drifting = ui.resumed
    val driftMs = ShowcaseLogic.driftMs(night)

    LaunchedEffect(safe, titles, ui.trim) {
        if (seenTrim != ui.trim) {
            seenTrim = ui.trim
            current = null
            previous = null
        }
        val keep = setOf(title.id, next.id)
        val loaded = ui.images.load(title, keep)
        if (loaded != null && loaded !== current) {
            previous = current
            current = loaded
            if (previous != null) {
                fade.snapTo(0f)
                fade.animateTo(1f, tween(FADE_MS))
                previous = null
            } else {
                fade.snapTo(1f)
            }
        }
        if (next.id != title.id) ui.images.load(next, keep)
    }

    LaunchedEffect(safe, titles, ui.trim, title.details) {
        val keep = setOf(title.id, next.id)
        logo = ui.images.loadLogo(title, keep)?.asImageBitmap()
    }

    // The next logo is ready before the switch.
    LaunchedEffect(next.id, next.details, ui.trim) {
        if (next.id != title.id) ui.images.loadLogo(next, setOf(title.id, next.id))
    }

    // Details (logos...) only for this title and the two after it.
    LaunchedEffect(safe, titles) {
        ui.onNeedDetails(List(minOf(3, titles.size)) { titles[(safe + it) % titles.size] })
    }

    LaunchedEffect(title.id, ui.resumed) { if (ui.resumed) ui.onShown(titles[safe]) }

    LaunchedEffect(current) { current?.let { ui.onAccent(it.accent) } }

    LaunchedEffect(drift, drifting, driftMs) {
        if (drifting) drift.animateTo(1f, tween(((1f - drift.value) * driftMs).toInt().coerceAtLeast(1), easing = LinearEasing))
    }

    LaunchedEffect(ui.resumed, safe, titles.size, menuFor) {
        if (ui.resumed && titles.size > 1 && menuFor == null) {
            delay(ROTATE_MS)
            leavingPose = drift.value
            index = (safe + 1) % titles.size
        }
    }

    Box(Modifier.fillMaxSize()) {
        val now = current
        if (now != null) {
            previous?.let { p ->
                val bmp = remember(p) { p.bitmap.asImageBitmap() }
                // The old art holds the pose where its drift ended while the new one fades in.
                Image(
                    bmp, null,
                    Modifier.fillMaxSize().graphicsLayer {
                        val z = KB_START + (KB_END - KB_START) * leavingPose
                        scaleX = z
                        scaleY = z
                        translationX = -KB_PAN_DP.dp.toPx() * leavingPose
                        translationY = -KB_PAN_DP.dp.toPx() * 0.4f * leavingPose
                    },
                    contentScale = ContentScale.Crop,
                )
            }
            val bmp = remember(now) { now.bitmap.asImageBitmap() }
            Image(
                bmp, null,
                Modifier.fillMaxSize().graphicsLayer {
                    alpha = fade.value
                    val p = drift.value
                    val z = KB_START + (KB_END - KB_START) * p
                    scaleX = z
                    scaleY = z
                    translationX = -KB_PAN_DP.dp.toPx() * p
                    translationY = -KB_PAN_DP.dp.toPx() * 0.4f * p
                },
                contentScale = ContentScale.Crop,
            )
            // Night: the artwork is about 40% darker.
            if (night) Box(Modifier.fillMaxSize().background(Ag.Base.copy(alpha = NightPhase.ART_DIM)))
            // Shades from base.css: dark on the left and at the bottom.
            val left = if (night) floatArrayOf(0.95f, 0.75f, 0.25f, 0.1f) else floatArrayOf(0.92f, 0.7f, 0.1f, 0f)
            Box(
                Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(
                        0f to Ag.Base.copy(alpha = left[0]), 0.34f to Ag.Base.copy(alpha = left[1]),
                        0.62f to Ag.Base.copy(alpha = left[2]), 1f to Ag.Base.copy(alpha = left[3]),
                    ),
                ),
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Ag.Base.copy(alpha = 0f), (if (night) 0.55f else 0.58f) to Ag.Base.copy(alpha = 0f),
                        1f to Ag.Base.copy(alpha = if (night) 0.95f else 0.9f),
                    ),
                ),
            )
        }

        Column(Modifier.padding(start = 96.dp, top = 230.dp).width(1100.dp)) {
            val logoImage = logo
            if (logoImage != null) {
                Image(logoImage, title.title, Modifier.size(860.dp, 190.dp), contentScale = ContentScale.Fit, alignment = Alignment.CenterStart)
            } else {
                val size = Tmdb.titleSizeSp(title.title) * 1.29f
                Text(
                    title.title.uppercase(),
                    style = Ag.Greeting.copy(fontSize = size.sp, lineHeight = size.sp, letterSpacing = 14.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                metaLine(title),
                style = Ag.Body.copy(fontSize = 26.sp, color = Ag.Muted),
                maxLines = 1,
                modifier = Modifier.padding(top = 26.dp),
            )
            if (title.overview.isNotEmpty()) {
                Text(
                    title.overview,
                    style = Ag.Body.copy(fontSize = 28.sp, color = Ag.Ink.copy(alpha = 0.88f), lineHeight = 42.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 22.dp).width(700.dp),
                )
            }
            Row(Modifier.padding(top = 38.dp), horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .height(64.dp)
                        .tvFocus(ButtonShape, { notice = ui.onWatch(title).orEmpty() }, { onLongPress(); menuFor = titles[safe] })
                        .clip(ButtonShape)
                        .background(Ag.Button)
                        .padding(horizontal = 44.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Open", style = Ag.Label.copy(fontWeight = FontWeight.Medium, color = Ag.OnButton), maxLines = 1) }
                if (notice.isNotEmpty()) Text(notice, style = Ag.Body.copy(fontSize = 22.sp, color = Ag.Amber), maxLines = 1)
            }
        }
        menuFor?.let { m ->
            TvMenu(
                m.title,
                listOf(MenuRow("Not interested") { ui.onNotInterested(m) }, MenuRow("Cancel") {}),
                onDismiss = { menuFor = null },
            )
        }
    }
}
