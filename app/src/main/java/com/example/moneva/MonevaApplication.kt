package com.example.moneva

import android.app.Application
import com.example.moneva.core.di.AppContainer

class MonevaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
