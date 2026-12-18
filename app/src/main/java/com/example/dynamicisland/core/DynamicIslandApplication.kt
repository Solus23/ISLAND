package com.example.dynamicisland.core

import android.app.Application

class DynamicIslandApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
