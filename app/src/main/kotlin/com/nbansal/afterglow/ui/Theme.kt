package com.nbansal.afterglow.ui

import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nbansal.afterglow.R
import java.time.LocalTime

/** Design tokens (docs/design/v3/base.css). Text, ring and glass colours change with [night]. */
@OptIn(ExperimentalTextApi::class)
object Ag {
    /** Set by [NightSync]; composables and draw blocks that read a token follow it. */
    var night by mutableStateOf(NightPhase.isNight(LocalTime.now()))

    val Base = Color(0xFF0B0908)
    val Ink: Color get() = if (night) Color(0xFF988D83) else Color(0xFFF3E9DF)
    val Muted: Color get() = if (night) Color(0xFF6F665E) else Color(0xFFB8ADA3)
    val Amber = Color(0xFFFFB070)
    val Rose = Color(0xFFE8607A)
    val Violet = Color(0xFF5B3F8C)
    val Ring: Color get() = if (night) Color(0xFFC9A98A) else Color(0xFFFFD9B0)

    /** The filled (main) button and the dark text on it. */
    val Button: Color get() = if (night) Color(0xFFB79F8B) else Color(0xFFF3E9DF)
    val OnButton = Color(0xFF1A1210)

    val PillFill: Color get() = Ink.copy(alpha = 0.08f)
    val PillLine: Color get() = if (night) Color(0x12FFECDC) else Color(0x1AFFF4EB)

    val MarginX = 96.dp
    val MarginY = 54.dp

    /** The one motion curve. */
    val Motion = spring<Float>(dampingRatio = 0.8f, stiffness = 400f)

    private fun outfit(weight: FontWeight) = androidx.compose.ui.text.font.Font(
        R.font.outfit,
        weight = weight,
        variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
    )

    /** Outfit 300 and 500 only. */
    val Font = FontFamily(outfit(FontWeight.Light), outfit(FontWeight.Medium))

    private fun style(size: Int, color: Color, weight: FontWeight = FontWeight.Light) =
        TextStyle(fontFamily = Font, fontWeight = weight, fontSize = size.sp, color = color)

    val Greeting: TextStyle get() = style(76, Ink)
    val Clock: TextStyle get() = style(44, Ink).copy(letterSpacing = 1.sp)
    val Date: TextStyle get() = style(28, Muted)
    val Label: TextStyle get() = style(24, Ink)
    val SectionCaps: TextStyle get() = style(26, Muted).copy(letterSpacing = 0.5.sp)
    val Title: TextStyle get() = style(40, Ink)
    val Body: TextStyle get() = style(24, Ink)
}

/** The one glass: a faint warm gradient with a hairline (no blur: low-end GPUs). */
fun Modifier.glass(shape: Shape): Modifier {
    val tint = if (Ag.night) Color(0xFFFFECDC) else Color(0xFFFFF4EB)
    val (top, bottom) = if (Ag.night) 0.055f to 0.025f else 0.09f to 0.04f
    return background(Brush.verticalGradient(listOf(tint.copy(alpha = top), tint.copy(alpha = bottom))), shape)
        .border(1.dp, Ag.PillLine, shape)
}
