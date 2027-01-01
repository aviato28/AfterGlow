package com.nbansal.afterglow

import com.nbansal.afterglow.settings.SettingsActions
import com.nbansal.afterglow.settings.SettingsValues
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
    fun fiveSections() {
        val sections = settingsSections(SettingsValues(), actions)
        assertEquals(listOf("Home & look", "Remote & panel", "Screensaver", "Speed up my TV", "About"), sections.map { it.title })
        assertEquals(listOf("Status", "Updates", "About", "Set up again", "Debug info"), sections.last().rows.map { it.label })
    }

    /** Every function of 0.13.0 Settings (and the pages behind it) is still a row or a page under one. */
    @Test
    fun everyOldFunctionIsReachable() {
        settingsSections(SettingsValues(), actions).forEach { s -> s.rows.forEach { it.onClick() } }
        // TunePicks > OpenWith is opened from the Tune picks page itself.
        val reachable = did.toSet() + Screen.entries.filter { it.parent?.name in did }.map { it.name }
        val wanted = setOf(
            "name", "artwork", "catcher", "learn", "setup",
            "AppsOnHome", "AppOrder", "Hidden", "Artwork", "QuickPanel", "RemoteButtons", "Screensaver", "Status", "SpeedUp",
            "Updates", "About", "HomeButton", "TunePicks", "OpenWith", "Debug", "Packages",
        )
        assertEquals(emptySet<String>(), wanted - reachable)
    }

    @Test
    fun tidySubtitleCountsSwitchedOffApps() {
        val rows = settingsSections(SettingsValues(switchedOff = 12), actions)[3].rows
        assertEquals("Recommended \u00b7 12 apps switched off", rows.first { it.label == "Tidy up my TV" }.value)
    }
}
