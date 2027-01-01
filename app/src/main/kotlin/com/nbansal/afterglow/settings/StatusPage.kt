package com.nbansal.afterglow.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nbansal.afterglow.core.AppModel
import com.nbansal.afterglow.core.Fix
import com.nbansal.afterglow.core.Health
import com.nbansal.afterglow.core.Status
import com.nbansal.afterglow.core.StatusEntry
import com.nbansal.afterglow.core.StatusReader
import com.nbansal.afterglow.ui.Ag
import com.nbansal.afterglow.ui.focusSoon
import com.nbansal.afterglow.ui.tvFocus
import kotlinx.coroutines.delay

private val Green = Color(0xFF8FD19E)
private val Red = Color(0xFFF08A7A)
private val RowRound = RoundedCornerShape(24.dp)

/** Status (docs/design/v3/status.png): one row per feature, a Fix button on the ones that need it; the first is focused. */
@Composable
fun StatusPage(model: AppModel, onFix: (Fix) -> Unit) {
    val context = LocalContext.current
    var adbOn by remember { mutableStateOf(StatusReader.adbOn(context)) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2_000)
            adbOn = StatusReader.adbOn(context)
            tick++
        }
    }
    val entries = remember(adbOn, tick, model.state, model.showcase.error, model.updateCheckFailed, model.updateAvailable) {
        StatusReader.read(context, model, adbOn)
    }
    StatusList(entries, onFix)
}

@Composable
fun StatusList(entries: List<StatusEntry>, onFix: (Fix) -> Unit) {
    val requesters = remember(entries.size) { List(entries.size) { FocusRequester() } }
    val target = entries.indexOfFirst { it.fix != null }.coerceAtLeast(0)
    LaunchedEffect(target, entries.getOrNull(target)?.fix) { requesters.getOrNull(target)?.focusSoon() }
    Column(Modifier.fillMaxSize().padding(start = Ag.MarginX, end = Ag.MarginX, top = Ag.MarginY)) {
        Text("About \u203a Status", style = Ag.Body.copy(color = Ag.Muted))
        Text(Status.headline(entries), style = Ag.Greeting.copy(fontSize = 64.sp), maxLines = 1, modifier = Modifier.padding(top = 16.dp))
        Text(Status.subtitle(entries), style = Ag.Body.copy(color = Ag.Muted, fontSize = 28.sp), modifier = Modifier.padding(top = 4.dp))
        LazyColumn(
            Modifier.fillMaxSize().padding(top = 20.dp),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(entries.size) { i -> StatusRow(entries[i], Modifier.focusRequester(requesters[i]), onFix) }
        }
    }
}

@Composable
private fun StatusRow(entry: StatusEntry, focus: Modifier, onFix: (Fix) -> Unit) {
    val fix = entry.fix
    var rowFocused: Modifier = Modifier
    if (fix == null) rowFocused = focus.tvFocus(RowRound, {}, lift = 1.01f)
    Row(
        rowFocused.fillMaxWidth().heightIn(min = 92.dp).background(Ag.PillFill, RowRound).padding(horizontal = 36.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val dot = when (entry.health) {
            Health.Ok -> Green
            is Health.Off -> Ag.Muted.copy(alpha = 0.5f)
            is Health.Problem -> Red
        }
        Box(Modifier.size(14.dp).background(dot, CircleShape))
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f)) {
            Text(entry.feature.label, style = Ag.Body.copy(fontSize = 28.sp), maxLines = 1)
            if (entry.health != Health.Ok) {
                Text(
                    entry.sentence,
                    style = Ag.Body.copy(color = if (entry.health is Health.Problem) Red else Ag.Muted, fontSize = 22.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (entry.health == Health.Ok) Text(entry.sentence, style = Ag.Body.copy(color = Ag.Muted), maxLines = 1)
        if (fix != null) {
            val pill = RoundedCornerShape(36.dp)
            Text(
                "Fix",
                style = Ag.Body.copy(color = Color(0xFF1A1210)),
                modifier = focus.tvFocus(pill, { onFix(fix) }).background(Ag.Ink, pill).padding(horizontal = 40.dp, vertical = 16.dp),
            )
        }
    }
}
