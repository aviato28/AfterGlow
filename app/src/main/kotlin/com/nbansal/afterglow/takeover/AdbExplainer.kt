package com.nbansal.afterglow.takeover

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/** Once, before Afterglow first talks to the TV's debugging port: says what the "Allow USB debugging?" question is. */
object AdbExplainer {
    const val Text = "Your TV will ask 'Allow USB debugging?'. That's Afterglow on this TV: tick Always allow."

    /** The action waiting behind the explainer; HomeActivity shows the popup while this is set. */
    var pending by mutableStateOf<(() -> Unit)?>(null); private set

    fun gate(context: Context, action: () -> Unit) {
        if (marker(context).exists() || AdbShell(context).hasKey()) action() else pending = action
    }

    fun accept(context: Context) {
        val action = pending ?: return
        pending = null
        runCatching { marker(context).createNewFile() }
        action()
    }

    fun dismiss() { pending = null }

    private fun marker(context: Context) = File(context.filesDir, "adb-explained")
}
