package com.nbansal.afterglow.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.nbansal.afterglow.home.rememberNow
import java.time.LocalTime

/** The one night phase, 21:00 to 05:00, shared by Home, the quick panel and both screensavers. */
object NightPhase {
    const val FROM_HOUR = 21
    const val UNTIL_HOUR = 5

    /** How much artwork is darkened at night. */
    const val ART_DIM = 0.4f

    /** App tiles at night: CSS brightness(.58) saturate(.8). */
    const val TILE_BRIGHTNESS = 0.58f
    const val TILE_SATURATION = 0.8f

    fun isNight(time: LocalTime) = time.hour >= FROM_HOUR || time.hour < UNTIL_HOUR
}

/** Keeps [Ag.night] (the colour tokens) in step with the clock; changes on the minute tick. Put once in every window. */
@Composable
fun NightSync() {
    val now = rememberNow()
    val night by remember(now) { derivedStateOf { NightPhase.isNight(now.value.toLocalTime()) } }
    SideEffect { Ag.night = night }
}
