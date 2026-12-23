package com.nbansal.afterglow.core

/** What one feature is doing. [Off] is a choice (grey), [Problem] needs a fix (red). */
sealed interface Health {
    data object Ok : Health
    data class Off(val reason: String) : Health
    data class Problem(val reason: String) : Health
}

enum class Feature(val label: String) {
    QuickPanel("Quick panel"),
    SettingsKey("Settings key in other apps"),
    SleepTimer("Sleep timer"),
    Artwork("Artwork"),
    Updates("Updates"),
    HomeTakeover("Home takeover"),
}

/** The optional action behind a Fix button. */
enum class Fix { DeveloperOptions, QuickPanelPage, RestartWatcher, ArtworkPage, CheckUpdates, HomeButtonPage }

/** One Status row: [sentence] is the single plain line shown for it. */
data class StatusEntry(val feature: Feature, val health: Health, val sentence: String, val fix: Fix? = null)

/** Everything the rows are made from (plain values, so the rules are unit-tested). */
data class StatusInput(
    val adbOn: Boolean = true,
    val quickPanelOn: Boolean = false,
    val overlayAllowed: Boolean = true,
    val watcherRunning: Boolean = true,
    val watcherConnected: Boolean = true,
    val watcherFailures: Int = 0,
    val sleepFailed: Boolean = false,
    val artworkOn: Boolean = false,
    val tmdbKeySet: Boolean = false,
    val artworkError: String = "",
    val updateAvailable: Boolean = false,
    val updateCheckFailed: Boolean = false,
    val homesDisabled: Boolean = false,
    val isHome: Boolean = false,
    val takeoverUndone: Boolean = false,
)

object Status {
    const val AdbOffReason = "USB debugging is switched off"

    fun entries(i: StatusInput): List<StatusEntry> = listOf(
        quickPanel(i), settingsKey(i), sleepTimer(i), artwork(i), updates(i), takeover(i),
    )

    fun headline(entries: List<StatusEntry>) = when (problems(entries)) {
        0 -> "Everything works"
        1 -> "Almost everything works"
        else -> "A few things need a fix"
    }

    fun subtitle(entries: List<StatusEntry>) = when (val n = problems(entries)) {
        0 -> "Nothing needs your attention."
        1 -> "One thing needs a quick fix."
        else -> "$n things need a quick fix."
    }

    fun problems(entries: List<StatusEntry>) = entries.count { it.health is Health.Problem }

    /** The one line Home shows: only the features that matter when they stop (Quick panel, Settings key). */
    fun homeBanner(entries: List<StatusEntry>): String? = entries
        .firstOrNull { (it.feature == Feature.QuickPanel || it.feature == Feature.SettingsKey) && it.health is Health.Problem }
        ?.let { "${it.feature.label}: ${(it.health as Health.Problem).reason}. Press OK to fix." }

    private fun ok(f: Feature, sentence: String = "Working") = StatusEntry(f, Health.Ok, sentence)
    private fun off(f: Feature, reason: String) = StatusEntry(f, Health.Off(reason), "Off \u2014 $reason")
    private fun problem(f: Feature, reason: String, fix: Fix?) = StatusEntry(f, Health.Problem(reason), "Off \u2014 $reason", fix)

    private fun quickPanel(i: StatusInput) = when {
        !i.quickPanelOn -> off(Feature.QuickPanel, "switched off in Settings")
        !i.overlayAllowed -> problem(Feature.QuickPanel, "Afterglow may not draw over other apps", Fix.QuickPanelPage)
        else -> ok(Feature.QuickPanel)
    }

    private fun settingsKey(i: StatusInput) = when {
        !i.quickPanelOn -> off(Feature.SettingsKey, "the Quick panel is switched off")
        !i.adbOn -> problem(Feature.SettingsKey, AdbOffReason, Fix.DeveloperOptions)
        !i.watcherRunning -> problem(Feature.SettingsKey, "the key watcher has stopped", Fix.RestartWatcher)
        !i.watcherConnected && i.watcherFailures > 0 -> problem(Feature.SettingsKey, "the TV is not letting Afterglow connect", Fix.QuickPanelPage)
        !i.watcherConnected -> ok(Feature.SettingsKey, "Connecting")
        else -> ok(Feature.SettingsKey)
    }

    private fun sleepTimer(i: StatusInput) = when {
        !i.quickPanelOn -> off(Feature.SleepTimer, "it lives in the Quick panel")
        !i.adbOn -> problem(Feature.SleepTimer, AdbOffReason, Fix.DeveloperOptions)
        i.sleepFailed -> problem(Feature.SleepTimer, "last time the TV did not turn off", Fix.QuickPanelPage)
        else -> ok(Feature.SleepTimer)
    }

    private fun artwork(i: StatusInput) = when {
        !i.tmdbKeySet -> off(Feature.Artwork, "no TMDB key")
        !i.artworkOn -> off(Feature.Artwork, "artwork is switched off")
        i.artworkError.isNotEmpty() -> problem(Feature.Artwork, i.artworkError, Fix.ArtworkPage)
        else -> ok(Feature.Artwork, "TMDB key OK")
    }

    private fun updates(i: StatusInput) = when {
        i.updateCheckFailed -> problem(Feature.Updates, "could not check for updates", Fix.CheckUpdates)
        i.updateAvailable -> ok(Feature.Updates, "An update is ready in Updates")
        else -> ok(Feature.Updates, "Up to date")
    }

    private fun takeover(i: StatusInput) = when {
        i.takeoverUndone -> problem(Feature.HomeTakeover, "a TV update brought Google TV back", Fix.HomeButtonPage)
        i.homesDisabled && !i.adbOn -> problem(Feature.HomeTakeover, "$AdbOffReason, so Google TV can't be restored", Fix.DeveloperOptions)
        i.homesDisabled || i.isHome -> ok(Feature.HomeTakeover, "Afterglow is your Home")
        else -> off(Feature.HomeTakeover, "Google TV is still your Home")
    }
}
