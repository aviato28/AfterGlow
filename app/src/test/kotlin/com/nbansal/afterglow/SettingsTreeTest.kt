package com.nbansal.afterglow

import com.nbansal.afterglow.settings.SettingsActions
import com.nbansal.afterglow.settings.SettingsValues
import com.nbansal.afterglow.settings.advancedRows
import com.nbansal.afterglow.settings.settingsSections
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsTreeTest {
    private val did = mutableListOf<String>()
    private val actions = SettingsActions(
        open = { did += it.name },
        editName = { did += "name" },
        toggleArtwork = { did += "artwork" },
        catcher = { did += "catcher" },
        learn = { did += "learn" },
        setUpAgain = { did += "setup" },
    )

    @Test
    fun fourSections() {
        assertEquals(listOf("Home", "Remote", "Screensaver", "TV"), settingsSections(SettingsValues(), actions).map { it.title })
        assertEquals(
            listOf("Status", "Tidy up my TV", "Updates", "About", "Advanced"),
            settingsSections(SettingsValues(), actions).last().rows.map { it.label },
        )
    }

    /** Every function of the old five-section Settings (and the pages behind it) is still a row or a page under one. */
    @Test
    fun everyOldFunctionIsReachable() {
        settingsSections(SettingsValues(), actions).forEach { s -> s.rows.forEach { it.onClick() } }
        advancedRows(SettingsValues(), actions).forEach { it.onClick() }
        // TunePicks > OpenWith is opened from the Tune picks page itself.
        val reachable = did.toSet() + Screen.entries.filter { it.parent?.name in did }.map { it.name }
        val wanted = setOf(
            "name", "artwork", "catcher", "learn", "setup",
            "AppsOnHome", "AppOrder", "Hidden", "Artwork", "QuickPanel", "RemoteButtons", "Screensaver", "Status", "SpeedUp",
            "Updates", "About", "Advanced", "HomeButton", "TunePicks", "OpenWith", "Debug", "Packages",
        )
        assertEquals(emptySet<String>(), wanted - reachable)
    }

    @Test
    fun tidySubtitleCountsSwitchedOffApps() {
        val rows = settingsSections(SettingsValues(switchedOff = 12), actions).last().rows
        assertEquals("Recommended \u00b7 12 apps switched off", rows.first { it.label == "Tidy up my TV" }.value)
    }
}
