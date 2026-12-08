package com.neonbooster.x

import android.app.Application
import com.neonbooster.x.data.AppContainer

class NeonApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
