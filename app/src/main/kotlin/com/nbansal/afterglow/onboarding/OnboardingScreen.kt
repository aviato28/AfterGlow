package com.nbansal.afterglow.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nbansal.afterglow.core.AppModel
import com.nbansal.afterglow.settings.HomeButtonPage
import com.nbansal.afterglow.takeover.Takeover
import com.nbansal.afterglow.takeover.TakeoverStep
import com.nbansal.afterglow.ui.Ag
import com.nbansal.afterglow.ui.AppPickGrid
import com.nbansal.afterglow.ui.focusSoon
import com.nbansal.afterglow.ui.tvFocus

const val TAG_CONTINUE = "setup-continue"

private val Pill = RoundedCornerShape(36.dp)

/** First run in three screens (docs/design/v3/setup-1..3): Your apps, Make Afterglow your Home, All set. */
@Composable
fun OnboardingScreen(model: AppModel, onFinish: () -> Unit) {
    val o = model.onboarding
    LaunchedEffect(model.state.favourites) {
        if (o.step == OnboardingStep.Apps && o.ticked.isEmpty()) o.restart(model.initialPicks())
    }
    when (o.step) {
        OnboardingStep.Apps -> AppsStep(model, o)
        OnboardingStep.Home -> HomeStep(model, o)
        OnboardingStep.Done -> DoneStep(model, onFinish)
    }
}

@Composable
private fun AppsStep(model: AppModel, o: OnboardingState) {
    val apps = model.visibleApps
    val first = remember { FocusRequester() }
    val next = remember { FocusRequester() }
    LaunchedEffect(apps.isNotEmpty()) { (if (apps.isNotEmpty()) first else next).focusSoon() }
    val usedMost = !model.state.onboarded && model.recentApps.isNotEmpty()
    Step(1) {
        Text("Your apps", style = Ag.Greeting.copy(fontSize = 72.sp), modifier = Modifier.padding(start = Ag.MarginX, top = 120.dp))
        Text(
            (if (usedMost) "We ticked the ones you use most." else "We ticked the usual ones.") + " Change anything you like.",
            style = Ag.Body.copy(color = Ag.Muted, fontSize = 28.sp),
            modifier = Modifier.padding(start = Ag.MarginX, top = 230.dp),
        )
        AppPickGrid(apps, o.ticked, { o.toggle(it) }, first, Modifier.padding(top = 300.dp, bottom = 150.dp))
        Buttons { PillButton("Continue", true, Modifier.focusRequester(next).testTag(TAG_CONTINUE)) { o.next() } }
    }
}

@Composable
private fun HomeStep(model: AppModel, o: OnboardingState) {
    val context = LocalContext.current
    val t = model.takeover
    LaunchedEffect(Unit) { t.cancel() }
    fun isHome() = Takeover.resolvedHome(context.packageManager) == context.packageName
    // The takeover itself keeps every confirmation and check it has in Settings.
    if (t.step != TakeoverStep.Idle) {
        HomeButtonPage(model, onResultOk = { if (isHome()) o.next() })
        return
    }
    val next = remember { FocusRequester() }
    LaunchedEffect(Unit) { next.focusSoon() }
    Step(2) {
        Column(Modifier.align(Alignment.CenterStart).padding(start = Ag.MarginX).width(800.dp)) {
            Text("Make Afterglow your Home", style = Ag.Greeting.copy(fontSize = 72.sp, lineHeight = 92.sp))
            Text(
                "One tap and your Home button opens Afterglow.",
                style = Ag.Body.copy(color = Ag.Muted, fontSize = 28.sp), modifier = Modifier.padding(top = 24.dp),
            )
        }
        Column(Modifier.align(Alignment.CenterEnd).padding(end = Ag.MarginX).width(660.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // A picture of the TV's own question, so it is recognised when it appears.
            Column(Modifier.width(660.dp).background(Color(0xFF2B2A31), RoundedCornerShape(28.dp)).padding(44.dp)) {
                Text("Allow USB debugging?", style = Ag.Body.copy(fontSize = 34.sp, fontWeight = FontWeight.Medium))
                Text("\u2611  Always allow from this device", style = Ag.Body, modifier = Modifier.padding(top = 36.dp))
                Text(
                    "Cancel     Allow", style = Ag.Body.copy(color = Color(0xFF8AB4F8)),
                    textAlign = TextAlign.End, modifier = Modifier.align(Alignment.End).padding(top = 28.dp),
                )
            }
            Text(
                buildAnnotatedString {
                    append("Your TV asks once. Tick ")
                    withStyle(SpanStyle(color = Ag.Ink, fontWeight = FontWeight.SemiBold)) { append("Always allow") }
                    append(".")
                },
                style = Ag.Body.copy(color = Ag.Muted, fontSize = 28.sp), modifier = Modifier.padding(top = 36.dp),
            )
        }
        Buttons {
            PillButton("Not now", false) { o.next() }
            PillButton("Back", false) { o.back() }
            PillButton("Continue", true, Modifier.focusRequester(next).testTag(TAG_CONTINUE)) {
                if (isHome()) o.next() else t.begin()
            }
        }
    }
}

@Composable
private fun DoneStep(model: AppModel, onFinish: () -> Unit) {
    val next = remember { FocusRequester() }
    LaunchedEffect(Unit) { next.focusSoon() }
    Step(3) {
        Column(Modifier.align(Alignment.CenterStart).padding(start = Ag.MarginX).width(800.dp)) {
            Text("All set", style = Ag.Greeting.copy(fontSize = 72.sp))
            Text(
                "Press Home any time to come back here. Hold OK on anything for options.",
                style = Ag.Body.copy(color = Ag.Muted, fontSize = 28.sp, lineHeight = 44.sp), modifier = Modifier.padding(top = 24.dp),
            )
        }
        Buttons { PillButton("Go to Home", true, Modifier.focusRequester(next).testTag(TAG_CONTINUE), onFinish) }
    }
}

/** The progress dashes at the top left. */
@Composable
private fun Step(number: Int, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = Ag.MarginX, top = Ag.MarginY), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (i in 1..3) Box(Modifier.size(44.dp, 6.dp).background(if (i <= number) Ag.Amber else Ag.PillLine, RoundedCornerShape(3.dp)))
        }
        content()
    }
}

@Composable
private fun BoxScope.Buttons(content: @Composable () -> Unit) {
    Row(
        Modifier.align(Alignment.BottomEnd).padding(end = Ag.MarginX, bottom = Ag.MarginY),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) { content() }
}

@Composable
private fun PillButton(label: String, primary: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(72.dp).tvFocus(Pill, onClick)
            .background(if (primary) Ag.Ink else Ag.PillFill, Pill)
            .border(1.dp, if (primary) Color.Transparent else Ag.PillLine, Pill)
            .padding(horizontal = 44.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = Ag.Label.copy(fontWeight = FontWeight.Medium, color = if (primary) Ag.Base else Ag.Ink), maxLines = 1) }
}
