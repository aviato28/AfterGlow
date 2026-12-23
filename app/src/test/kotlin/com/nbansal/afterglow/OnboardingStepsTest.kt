package com.nbansal.afterglow

import com.nbansal.afterglow.onboarding.OnboardingState
import com.nbansal.afterglow.onboarding.OnboardingStep.*
import com.nbansal.afterglow.onboarding.OnboardingSteps
import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingStepsTest {
    @Test
    fun threeScreensInOrder() {
        var s = OnboardingSteps.first
        val seen = mutableListOf(s)
        while (s != Done) { s = OnboardingSteps.next(s); seen += s }
        assertEquals(listOf(Apps, Home, Done), seen)
        assertEquals(Done, OnboardingSteps.next(Done))
        assertEquals(Apps, OnboardingSteps.back(Apps))
        assertEquals(Home, OnboardingSteps.back(Done))
    }

    @Test
    fun leavingYourAppsSavesTheTickedOnes() {
        val saved = mutableListOf<List<String>>()
        val o = OnboardingState { saved += it }
        o.restart(listOf("a.a", "b.b"))
        o.toggle("a.a")
        o.toggle("c.c")
        o.next()
        assertEquals(listOf(listOf("b.b", "c.c")), saved)
        assertEquals(Home, o.step)
    }

    @Test
    fun nothingTickedLeavesFavouritesAlone() {
        val saved = mutableListOf<List<String>>()
        OnboardingState { saved += it }.next()
        assertEquals(emptyList<List<String>>(), saved)
    }
}
