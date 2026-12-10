package com.katzkore.vkard

import android.app.Application

/**
 * Application entry point initializing the shared offline container for UI and HCE service.
 */
class VKardApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
