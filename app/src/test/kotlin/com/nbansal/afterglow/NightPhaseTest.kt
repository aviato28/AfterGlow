package com.nbansal.afterglow

import com.nbansal.afterglow.home.HintLogic
import com.nbansal.afterglow.panel.SleepTimer
import com.nbansal.afterglow.saver.Saver
import com.nbansal.afterglow.takeover.Adb
import com.nbansal.afterglow.takeover.AdbWhitelist
import com.nbansal.afterglow.takeover.ShellResult
import com.nbansal.afterglow.ui.NightPhase
import java.time.LocalTime
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NightPhaseTest {
    @Test
    fun nightRunsFrom21To5() {
        assertFalse(NightPhase.isNight(LocalTime.of(20, 59)))
        assertTrue(NightPhase.isNight(LocalTime.of(21, 0)))
        assertTrue(NightPhase.isNight(LocalTime.of(0, 0)))
        assertTrue(NightPhase.isNight(LocalTime.of(4, 59)))
        assertFalse(NightPhase.isNight(LocalTime.of(5, 0)))
    }

    @Test
    fun nightClockDriftsAFewPixelsEveryFewMinutes() {
        var last = Saver.drift(0)
        for (minute in 1L..2_000L) {
            val now = Saver.drift(minute)
            assertTrue(abs(now.first) <= 40 && abs(now.second) <= 18)
            assertTrue(abs(now.first - last.first) <= 4 && abs(now.second - last.second) <= 3)
            last = now
        }
        assertEquals(Saver.drift(0), Saver.drift(2))
        assertTrue(Saver.drift(0) != Saver.drift(3))
    }

    @Test
    fun hintShowsOnThreeVisitsUntilALongPress() {
        var visits = 0
        assertFalse(HintLogic.visible(visits, false))
        repeat(3) {
            visits = HintLogic.afterVisit(visits)
            assertTrue(HintLogic.visible(visits, false))
            assertFalse(HintLogic.visible(visits, true))
        }
        visits = HintLogic.afterVisit(visits)
        assertFalse(HintLogic.visible(visits, false))
        assertEquals(visits, HintLogic.afterVisit(visits))
    }

    @Test
    fun sleepChipAndRing() {
        val minute = 60_000L
        assertNull(SleepTimer.chip(0, 1_000))
        assertEquals("Sleep in 32 min", SleepTimer.chip(1_000 + 32 * minute, 1_000))
        assertEquals(32f / 45f, SleepTimer.fraction(1_000 + 32 * minute, 1_000), 0.001f)
        assertEquals(0f, SleepTimer.fraction(0, 1_000), 0f)
    }

    @Test
    fun screensaverNowFallsBackToTheSystemLauncher() = runBlocking {
        val ran = mutableListOf<String>()
        val adb = object : Adb() {
            override suspend fun exec(command: String): ShellResult {
                ran += command
                return ShellResult(if (command == AdbWhitelist.StartDream) 255 else 0, "")
            }
        }
        assertTrue(Saver.startNow(adb))
        assertEquals(listOf(AdbWhitelist.StartDream, AdbWhitelist.StartDreamLauncher), ran)
    }
}
