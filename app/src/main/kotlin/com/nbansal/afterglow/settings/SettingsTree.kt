package com.nbansal.afterglow.settings

import com.nbansal.afterglow.Screen
import com.nbansal.afterglow.ui.IconHome
import com.nbansal.afterglow.ui.IconInfo
import com.nbansal.afterglow.ui.IconPicture
import com.nbansal.afterglow.ui.IconRemote

/** The live texts shown next to the rows. */
data class SettingsValues(
    val userName: String = "",
    val appsOnHome: Int = 0,
    val hidden: Int = 0,
    val artwork: String = "",
    val tmdbKey: String = "",
    val buttons: Int = 0,
    val quickPanel: Boolean = false,
    val saver: String = "",
    val status: String = "",
    val switchedOff: Int = 0,
    val updates: String = "",
    val version: String = "",
    val home: String = "",
    val catcherOn: Boolean = false,
)

/** What a row can do besides opening a page. */
class SettingsActions(
    val open: (Screen) -> Unit,
    val editName: () -> Unit = {},
    val toggleArtwork: () -> Unit = {},
    val catcher: () -> Unit = {},
    val learn: () -> Unit = {},
    val setUpAgain: () -> Unit = {},
)

/** The four Settings sections (docs/design/v3/settings.png). */
fun settingsSections(v: SettingsValues, a: SettingsActions): List<SettingsSection> {
    fun row(label: String, screen: Screen, value: String? = null) = SettingsRow(label, value) { a.open(screen) }
    return listOf(
        SettingsSection(
            "Home", "Your apps and the artwork", IconHome,
            listOf(
                row("Apps on Home", Screen.AppsOnHome, "${v.appsOnHome}"),
                row("App order", Screen.AppOrder),
                row("Hidden apps", Screen.Hidden, "${v.hidden}"),
                SettingsRow("Artwork", v.artwork, a.toggleArtwork),
                row("TMDB key", Screen.Artwork, v.tmdbKey),
                SettingsRow("Your name", v.userName.ifEmpty { "Not set" }, a.editName),
            ),
        ),
        SettingsSection(
            "Remote", "Quick panel and buttons", IconRemote,
            listOf(
                row("Quick panel", Screen.QuickPanel, if (v.quickPanel) "On" else "Off"),
                row("Button actions", Screen.RemoteButtons, "${v.buttons}"),
            ),
        ),
        SettingsSection(
            "Screensaver", "What shows when the TV is idle", IconPicture,
            listOf(row("Screensaver", Screen.Screensaver, v.saver)),
        ),
        SettingsSection(
            "TV", "Status, tidy up and updates", IconInfo,
            listOf(
                row("Status", Screen.Status, v.status),
                row(
                    "Tidy up my TV", Screen.SpeedUp,
                    "Recommended" + if (v.switchedOff == 0) "" else " \u00b7 ${v.switchedOff} app${if (v.switchedOff == 1) "" else "s"} switched off",
                ),
                row("Updates", Screen.Updates, "${v.updates} \u00b7 ${v.version}"),
                row("About", Screen.About),
                row("Advanced", Screen.Advanced),
            ),
        ),
    )
}

/** TV > Advanced. */
fun advancedRows(v: SettingsValues, a: SettingsActions): List<SettingsRow> {
    fun row(label: String, screen: Screen, value: String? = null) = SettingsRow(label, value) { a.open(screen) }
    return listOf(
        row("Home button and Restore Google TV", Screen.HomeButton, v.home),
        SettingsRow("Home-key catcher (other TVs)", if (v.catcherOn) "On" else "Off", a.catcher),
        SettingsRow("Learn a button", onClick = a.learn),
        row("Tune picks", Screen.TunePicks),
        row("Debug info", Screen.Debug),
        row("Installed packages", Screen.Packages),
        SettingsRow("Set up again", onClick = a.setUpAgain),
    )
}
