package com.nbansal.afterglow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** A short explanation with one focused Continue row; Back cancels. */
@Composable
fun ExplainerDialog(text: String, onContinue: () -> Unit, onDismiss: () -> Unit) {
    TvDialog(onDismiss) {
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) { first.focusSoon() }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
            Column(
                Modifier.width(900.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xFF17120F)).padding(40.dp),
                verticalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                Text(text, style = Ag.Body)
                ListRow("Continue", Modifier.focusRequester(first), onClick = onContinue)
            }
        }
    }
}
