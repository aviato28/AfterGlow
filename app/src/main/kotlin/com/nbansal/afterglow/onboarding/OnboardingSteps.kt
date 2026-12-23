package com.nbansal.afterglow.onboarding

enum class OnboardingStep { Apps, Home, Done }

/** Step order of the three-screen first run, and ticking (pure, unit-tested). */
object OnboardingSteps {
    val first = OnboardingStep.Apps

    fun next(step: OnboardingStep): OnboardingStep = OnboardingStep.entries.getOrElse(step.ordinal + 1) { OnboardingStep.Done }

    fun back(step: OnboardingStep): OnboardingStep = OnboardingStep.entries.getOrElse(step.ordinal - 1) { first }

    /** Ticking adds to the end, unticking removes: the list is the order on Home. */
    fun toggle(ticked: List<String>, pkg: String): List<String> = if (pkg in ticked) ticked - pkg else ticked + pkg
}
