package com.nbansal.afterglow.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nbansal.afterglow.core.AppModel
import com.nbansal.afterglow.ui.Ag
import com.nbansal.afterglow.ui.AppPickGrid
import com.nbansal.afterglow.ui.ListRow
import com.nbansal.afterglow.ui.focusSoon

/** Settings > Home > Apps on Home: tick the apps that sit on Home. */
@Composable
fun AppsOnHomePage(model: AppModel) {
    val apps = model.visibleApps
    val first = remember { FocusRequester() }
    LaunchedEffect(apps.isNotEmpty()) { if (apps.isNotEmpty()) first.focusSoon() }
    Box(Modifier.fillMaxSize()) {
        Text("Apps on Home", style = Ag.Title, modifier = Modifier.padding(start = 100.dp, top = Ag.MarginY + 10.dp))
        AppPickGrid(apps, model.state.favourites.orEmpty(), { model.toggleFavourite(it) }, first, Modifier.padding(top = 140.dp))
    }
}

/** Settings > Home > App order: left and right move an app. */
@Composable
fun AppOrderPage(model: AppModel) {
    val apps = model.favourites
    if (apps.isEmpty()) {
        SettingsPage("App order", listOf(SettingsRow("No apps on Home yet", null) {}))
        return
    }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.focusSoon() }
    val start = remember { apps.first().pkg }
    Box(Modifier.fillMaxSize()) {
        Text("App order", style = Ag.Title, modifier = Modifier.padding(start = 100.dp, top = Ag.MarginY + 10.dp))
        Text("Press left or right on an app to move it earlier or later.", style = Ag.Body.copy(color = Ag.Muted, fontSize = 22.sp), modifier = Modifier.padding(start = 100.dp, top = 130.dp))
        LazyColumn(
            Modifier.padding(top = 180.dp).width(1100.dp),
            contentPadding = PaddingValues(start = Ag.MarginX, end = 24.dp, top = 20.dp, bottom = 60.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(apps, key = { it.pkg }) { app ->
                ListRow(
                    app.label,
                    Modifier.then(if (app.pkg == start) Modifier.focusRequester(first) else Modifier).onPreviewKeyEvent {
                        if (it.type != KeyEventType.KeyDown) false
                        else when (it.key) {
                            Key.DirectionLeft -> { model.moveEarlier(app.pkg); true }
                            Key.DirectionRight -> { model.moveLater(app.pkg); true }
                            else -> false
                        }
                    },
                    "\u25c0 \u25b6 ${apps.indexOf(app) + 1}",
                    onClick = {},
                )
            }
        }
    }
}
