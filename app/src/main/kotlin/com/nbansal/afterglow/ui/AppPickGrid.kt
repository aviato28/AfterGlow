package com.nbansal.afterglow.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nbansal.afterglow.apps.AppEntry

const val TAG_PICK_PREFIX = "pick-"

/** Six tiles a row with a tick circle (docs/design/v3/setup-1.png): OK ticks or unticks. */
@Composable
fun AppPickGrid(apps: List<AppEntry>, ticked: List<String>, onToggle: (String) -> Unit, first: FocusRequester, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(6),
        modifier = modifier,
        contentPadding = PaddingValues(start = Ag.MarginX, end = Ag.MarginX, top = 24.dp, bottom = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(26.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        itemsIndexed(apps, key = { _, app -> app.pkg }) { i, app ->
            val on = app.pkg in ticked
            Box {
                AppTile(
                    app,
                    (if (i == 0) Modifier.focusRequester(first) else Modifier).testTag(TAG_PICK_PREFIX + app.pkg)
                        .semantics { contentDescription = app.label + if (on) ", on Home" else "" },
                    showLabel = false,
                    onClick = { onToggle(app.pkg) },
                    onLongClick = { onToggle(app.pkg) },
                )
                TickCircle(on, Modifier.align(Alignment.TopEnd).padding(12.dp))
            }
        }
    }
}

@Composable
private fun TickCircle(on: Boolean, modifier: Modifier) {
    Canvas(modifier.size(36.dp)) {
        drawCircle(if (on) Ag.Ring else Color(0x99000000))
        if (!on) {
            drawCircle(Ag.Ink.copy(alpha = 0.4f), style = Stroke(2.dp.toPx()))
        } else {
            val mid = Offset(size.width * 0.43f, size.height * 0.66f)
            drawLine(Ag.Base, Offset(size.width * 0.26f, size.height * 0.5f), mid, 4.dp.toPx(), StrokeCap.Round)
            drawLine(Ag.Base, mid, Offset(size.width * 0.74f, size.height * 0.34f), 4.dp.toPx(), StrokeCap.Round)
        }
    }
}
