package com.nbansal.afterglow

/** Every screen of the app; Back goes to [parent] (Home has none and never exits). */
enum class Screen(val parent: Screen?) {
    Home(null),
    AllApps(Home),
    Settings(Home),
    Onboarding(Home),
    AppsOnHome(Settings),
    AppOrder(Settings),
    Hidden(Settings),
    Artwork(Settings),
    QuickPanel(Settings),
    RemoteButtons(Settings),
    Screensaver(Settings),
    Status(Settings),
    SpeedUp(Settings),
    Updates(Settings),
    About(Settings),
    HomeButton(Settings),
    LearnButton(Settings),
    TunePicks(Settings),
    OpenWith(TunePicks),
    Debug(Settings),
    Packages(Settings),
}
