package com.nbansal.afterglow.core

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.nbansal.afterglow.keys.KeyWatch
import com.nbansal.afterglow.takeover.Takeover

/** The live values behind [Status]; [adbOn] is re-read by the screens (the setting is not observable). */
object StatusReader {
    fun adbOn(context: Context) = Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) != 0

    fun read(context: Context, model: AppModel, adbOn: Boolean = adbOn(context)): List<StatusEntry> = Status.entries(
        StatusInput(
            adbOn = adbOn,
            quickPanelOn = model.state.quickPanel,
            overlayAllowed = Settings.canDrawOverlays(context),
            watcherRunning = KeyWatch.running,
            watcherConnected = KeyWatch.connected,
            watcherFailures = KeyWatch.failures,
            sleepFailed = KeyWatch.sleepFailed,
            artworkOn = model.showcaseOn,
            tmdbKeySet = model.state.tmdbKey.isNotBlank(),
            artworkError = model.showcase.error,
            updateAvailable = model.updateAvailable,
            updateCheckFailed = model.updateCheckFailed,
            homesDisabled = model.state.disabledHomes.isNotEmpty(),
            isHome = Takeover.resolvedHome(context.packageManager) == context.packageName,
            takeoverUndone = model.state.firmwareFlag,
        ),
    )

    fun openDeveloperOptions(context: Context) {
        for (action in listOf(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, Settings.ACTION_DEVICE_INFO_SETTINGS, Settings.ACTION_SETTINGS)) {
            try {
                context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: ActivityNotFoundException) {
            } catch (_: SecurityException) {
            }
        }
        Notice.show(context, "Couldn't open the TV's settings.")
    }
}
