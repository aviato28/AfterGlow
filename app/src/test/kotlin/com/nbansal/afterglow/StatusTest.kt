package com.nbansal.afterglow

import com.nbansal.afterglow.core.Feature
import com.nbansal.afterglow.core.Fix
import com.nbansal.afterglow.core.Health
import com.nbansal.afterglow.core.Status
import com.nbansal.afterglow.core.StatusInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusTest {
    private fun entry(i: StatusInput, f: Feature) = Status.entries(i).first { it.feature == f }

    @Test
    fun oneRowPerFeatureAndEverythingWorks() {
        val e = Status.entries(StatusInput(quickPanelOn = true, artworkOn = true, tmdbKeySet = true, isHome = true))
        assertEquals(Feature.entries, e.map { it.feature })
        assertEquals("Everything works", Status.headline(e))
        assertNull(Status.homeBanner(e))
    }

    @Test
    fun usbDebuggingOffIsAProblemOnlyWhenNeeded() {
        val off = StatusInput(adbOn = false)
        assertEquals(0, Status.problems(Status.entries(off)))
        val on = off.copy(quickPanelOn = true)
        val key = entry(on, Feature.SettingsKey)
        assertEquals(Fix.DeveloperOptions, key.fix)
        assertEquals("Off \u2014 USB debugging is switched off", key.sentence)
        assertTrue(entry(on, Feature.QuickPanel).health == Health.Ok)
        assertNotNull(Status.homeBanner(Status.entries(on)))
    }

    @Test
    fun headlinesCountProblems() {
        val one = Status.entries(StatusInput(updateCheckFailed = true))
        assertEquals("Almost everything works", Status.headline(one))
        assertNull("updates are not worth a Home banner", Status.homeBanner(one))
        val two = Status.entries(StatusInput(updateCheckFailed = true, takeoverUndone = true))
        assertEquals("A few things need a fix", Status.headline(two))
    }

    @Test
    fun watcherProblems() {
        val i = StatusInput(quickPanelOn = true)
        assertEquals(Fix.RestartWatcher, entry(i.copy(watcherRunning = false), Feature.SettingsKey).fix)
        assertEquals(Health.Ok, entry(i.copy(watcherConnected = false), Feature.SettingsKey).health)
        assertNotNull(entry(i.copy(watcherConnected = false, watcherFailures = 1), Feature.SettingsKey).fix)
    }
}
