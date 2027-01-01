package com.nbansal.afterglow.settings

import com.nbansal.afterglow.Screen
import com.nbansal.afterglow.ui.IconHome
import com.nbansal.afterglow.ui.IconInfo
import com.nbansal.afterglow.ui.IconMoon
import com.nbansal.afterglow.ui.IconRemote
import com.nbansal.afterglow.ui.IconStar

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

/** The five Settings sections (docs/design/v2/settings-v2.png). */
fun settingsSections(v: SettingsValues, a: SettingsActions): List<SettingsSection> {
    fun row(label: String, screen: Screen, value: String? = null) = SettingsRow(label, value) { a.open(screen) }
    return listOf(
        SettingsSection(
            "Home & look", "Your apps, the artwork and the Home button", IconHome,
            listOf(
                SettingsRow("Your name", v.userName.ifEmpty { "Not set" }, a.editName),
                row("Apps on Home", Screen.AppsOnHome, "${v.appsOnHome}"),
                row("App order", Screen.AppOrder),
                row("Hidden apps", Screen.Hidden, "${v.hidden}"),
                SettingsRow("Artwork", v.artwork, a.toggleArtwork),
                row("TMDB key", Screen.Artwork, v.tmdbKey),
                row("Tune picks", Screen.TunePicks),
                row("Home button and Restore Google TV", Screen.HomeButton, v.home),
            ),
        ),
        SettingsSection(
            "Remote & panel", "Buttons and the quick panel", IconRemote,
            listOf(
                row("Remote buttons", Screen.RemoteButtons, "${v.buttons}"),
                row("Quick panel", Screen.QuickPanel, if (v.quickPanel) "On" else "Off"),
                SettingsRow("Learn a button", onClick = a.learn),
                SettingsRow("Home-key catcher (other TVs)", if (v.catcherOn) "On" else "Off", a.catcher),
            ),
        ),
        SettingsSection(
            "Screensaver", "What shows when the TV is idle", IconMoon,
            listOf(row("Screensaver", Screen.Screensaver, v.saver)),
        ),
        SettingsSection(
            "Speed up my TV", "Switch off what you never use", IconStar,
            listOf(
                row(
                    "Tidy up my TV", Screen.SpeedUp,
                    "Recommended" + if (v.switchedOff == 0) "" else " \u00b7 ${v.switchedOff} app${if (v.switchedOff == 1) "" else "s"} switched off",
                ),
                row("Installed packages", Screen.Packages),
            ),
        ),
        SettingsSection(
            "About", "Status, updates and set up", IconInfo,
            listOf(
                row("Status", Screen.Status, v.status),
                row("Updates", Screen.Updates, "${v.updates} \u00b7 ${v.version}"),
                row("About", Screen.About),
                SettingsRow("Set up again", onClick = a.setUpAgain),
                row("Debug info", Screen.Debug),
            ),
        ),
    )
}
