package com.nbansal.afterglow.core

import android.app.Application

class AfterglowApp : Application() {
    lateinit var model: AppModel
        private set

    override fun onCreate() {
        super.onCreate()
        CrashGuard.install(this)
        // The phone companion was removed (M15): drop its settings file (switch + paired-phone tokens) once.
        runCatching { java.io.File(filesDir, "datastore/companion.preferences_pb").delete() }
        model = AppModel(this)
    }
}
