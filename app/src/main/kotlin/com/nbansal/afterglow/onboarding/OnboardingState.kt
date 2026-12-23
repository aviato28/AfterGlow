package com.nbansal.afterglow.onboarding

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Where the walk-through is and which apps are ticked; the apps become favourites when the Apps step is left. */
class OnboardingState(private val onPicked: (List<String>) -> Unit) {
    var step by mutableStateOf(OnboardingSteps.first); private set
    var ticked by mutableStateOf<List<String>>(emptyList()); private set

    fun restart(initial: List<String>) { ticked = initial; step = OnboardingSteps.first }

    fun toggle(pkg: String) { ticked = OnboardingSteps.toggle(ticked, pkg) }

    /** Leaving Your apps saves the ticked apps as favourites; with nothing ticked the favourites stay as they are. */
    fun next() {
        if (step == OnboardingStep.Apps && ticked.isNotEmpty()) onPicked(ticked)
        step = OnboardingSteps.next(step)
    }

    fun back() { step = OnboardingSteps.back(step) }
}
