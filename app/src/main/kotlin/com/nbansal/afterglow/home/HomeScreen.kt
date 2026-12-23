package com.nbansal.afterglow.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nbansal.afterglow.apps.AppEntry
import com.nbansal.afterglow.panel.SleepTimer
import com.nbansal.afterglow.ui.Ag
import com.nbansal.afterglow.ui.AppTile
import com.nbansal.afterglow.ui.IconSleep
import com.nbansal.afterglow.ui.LocalAccent
import com.nbansal.afterglow.ui.PathIcon
import com.nbansal.afterglow.ui.SunsetBackground
import com.nbansal.afterglow.ui.focusSoon
import com.nbansal.afterglow.ui.glass
import com.nbansal.afterglow.ui.rememberGlowPhase
import com.nbansal.afterglow.ui.tvFocus
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val TAG_ALL_APPS = "pill-all-apps"
const val TAG_PROBLEM = "home-problem"
const val TAG_HINT = "home-hint"
const val TAG_SLEEP = "home-sleep"
const val TAG_FAVOURITE = "home-favourite-"

private val PillShape = RoundedCornerShape(32.dp)
private val ChipShape = RoundedCornerShape(24.dp)
private val AppShape = RoundedCornerShape(22.dp)
private val AppWidth = 236.dp

/**
 * The one Home (docs/design/v3/home-day.png, home-night.png, home-nokey.png): logo and clock on top, the artwork hero (or the sunset
 * and greeting without a key), and one row of favourites with the "All apps" pill. The first favourite is focused on open.
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    favourites: List<AppEntry> = emptyList(),
    userName: String = "",
    focusIndex: MutableIntState = remember { mutableIntStateOf(0) },
    homeSignal: Int = 0,
    updateAvailable: Boolean = false,
    onOpen: (AppEntry) -> Unit = {},
    onOptions: (AppEntry) -> Unit = {},
    onAllApps: () -> Unit = {},
    showcase: ShowcaseUi? = null,
    problem: String? = null,
    onStatus: () -> Unit = {},
    sleepEndMs: Long = 0L,
    showHint: Boolean = false,
    onLongPress: () -> Unit = {},
) {
    val now by rememberNow()
    val allApps = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val requesters = remember(favourites.size) { List(favourites.size) { FocusRequester() } }
    val hasFavourites = favourites.isNotEmpty()

    // The first favourite (or the saved one) has focus; no favourites: "All apps". Home key again: back to the first tile.
    LaunchedEffect(hasFavourites, homeSignal) {
        if (hasFavourites) {
            val i = focusIndex.intValue.coerceIn(favourites.indices)
            listState.scrollToItem(i)
            requesters[i].focusSoon()
        } else {
            allApps.focusSoon()
        }
    }

    val accent = if (showcase != null && showcase.accent != 0) Color(showcase.accent) else LocalAccent.current
    CompositionLocalProvider(LocalAccent provides accent) {
        Box(modifier.fillMaxSize()) {
            if (showcase != null) ShowcaseHero(showcase, onLongPress)
            else SunsetBackground(rememberGlowPhase())

            Row(
                Modifier.align(Alignment.TopStart).fillMaxWidth().padding(start = Ag.MarginX, end = Ag.MarginX, top = Ag.MarginY).height(56.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LogoMark()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    // [now] changes on the minute, which is what moves the countdown.
                    SleepTimer.chip(sleepEndMs, maxOf(System.currentTimeMillis(), now.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()))
                        ?.let { Chip(it, IconSleep, Modifier.testTag(TAG_SLEEP)) }
                    Text(formatClock(now), style = Ag.Clock, maxLines = 1)
                }
            }

            if (problem != null) {
                Box(
                    Modifier.align(Alignment.TopCenter).padding(top = Ag.MarginY).widthIn(max = 1000.dp).testTag(TAG_PROBLEM)
                        .tvFocus(PillShape, onStatus, lift = 1.02f)
                        .background(Color(0xF01C1614), PillShape).glass(PillShape).padding(horizontal = 32.dp, vertical = 14.dp),
                ) { Text(problem, style = Ag.Label.copy(fontSize = 22.sp), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }

            if (showcase == null) Column(Modifier.align(Alignment.TopStart).padding(start = Ag.MarginX, top = 300.dp, end = Ag.MarginX)) {
                Text(
                    Greeting.at(now.toLocalTime()).line(userName),
                    style = Ag.Greeting.copy(fontSize = 150.sp, letterSpacing = (-1).sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
                    style = Ag.Date.copy(fontSize = 40.sp),
                    modifier = Modifier.padding(top = 18.dp),
                )
            }

            if (showHint) Chip("Hold OK for options", null, Modifier.align(Alignment.BottomStart).padding(start = Ag.MarginX, bottom = 262.dp).testTag(TAG_HINT))

            // Favourites and "All apps". The list reaches 40 dp into the margin and has room above and below, so no ring is clipped.
            Row(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = Ag.MarginX - GlowRoom, end = Ag.MarginX, bottom = 90.dp - GlowRoom),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (hasFavourites) {
                    LazyRow(
                        Modifier.weight(1f),
                        state = listState,
                        contentPadding = PaddingValues(start = GlowRoom, top = GlowRoom, end = EndRoom, bottom = GlowRoom),
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                    ) {
                        itemsIndexed(favourites, key = { _, app -> app.pkg }) { i, app ->
                            AppTile(
                                app,
                                Modifier.focusRequester(requesters[i]).testTag(TAG_FAVOURITE + i)
                                    .onFocusChanged { if (it.isFocused) focusIndex.intValue = i },
                                width = AppWidth,
                                shape = AppShape,
                                showLabel = false,
                                onClick = { onOpen(app) },
                                onLongClick = { onLongPress(); onOptions(app) },
                            )
                        }
                    }
                } else {
                    Text(
                        "No favourites yet. Open All apps, hold OK on an app and choose Add to favourites.",
                        style = Ag.Body.copy(color = Ag.Muted),
                        modifier = Modifier.weight(1f).padding(GlowRoom).height(AppWidth * 9 / 16).wrapContentHeight(),
                    )
                }
                Box(
                    Modifier.height(64.dp).focusRequester(allApps).testTag(TAG_ALL_APPS)
                        .tvFocus(PillShape, onAllApps)
                        .glass(PillShape)
                        .padding(horizontal = 34.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("All apps", style = Ag.Label.copy(fontWeight = FontWeight.Medium, color = Ag.Muted), maxLines = 1)
                    // A waiting update shows here; Settings is one step further in.
                    if (updateAvailable) Box(Modifier.align(Alignment.TopEnd).offset(x = 20.dp, y = 10.dp).size(12.dp).background(Ag.Amber, CircleShape))
                }
            }
        }
    }
}

/** Room the lifted tile's glow needs inside the clipping list; the right side only needs the gap to "All apps". */
private val GlowRoom = 40.dp
private val EndRoom = 24.dp

@Composable
private fun Chip(text: String, icon: String?, modifier: Modifier) {
    Row(
        modifier.height(48.dp).glass(ChipShape).padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) PathIcon(icon, 24.dp, Ag.Muted)
        Text(text, style = Ag.Body.copy(fontSize = 22.sp, color = Ag.Muted), maxLines = 1)
    }
}

/** Half sun on a horizon line plus the lowercase wordmark. */
@Composable
private fun LogoMark() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Canvas(Modifier.size(width = 40.dp, height = 26.dp)) {
            val sun = Path().apply {
                arcTo(Rect(6.dp.toPx(), 6.dp.toPx(), 34.dp.toPx(), 34.dp.toPx()), 180f, 180f, true)
                close()
            }
            drawPath(sun, Brush.verticalGradient(listOf(Ag.Amber, Ag.Rose), startY = 6.dp.toPx(), endY = 20.dp.toPx()))
            drawRoundRect(Ag.Amber.copy(alpha = 0.6f), Offset(0f, 22.dp.toPx()), Size(40.dp.toPx(), 2.dp.toPx()), CornerRadius(1.dp.toPx()))
        }
        Text("afterglow", style = Ag.Label.copy(fontSize = 26.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp))
    }
}

/** Always 24-hour, whatever the TV's own setting says. */
private fun formatClock(now: java.time.LocalDateTime): String = now.format(DateTimeFormatter.ofPattern("HH:mm"))

fun openTvSettings(context: Context) {
    val intent = Intent("android.settings.SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            // No settings app on this device: nothing to open.
        }
    }
}
