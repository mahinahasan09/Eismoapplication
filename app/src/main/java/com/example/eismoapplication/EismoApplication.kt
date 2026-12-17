package com.example.eismoapplication

import android.app.Application
import com.example.eismoapplication.di.AppContainer
import com.example.eismoapplication.di.DefaultAppContainer
import org.maplibre.android.MapLibre

class EismoApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
        appContainer = DefaultAppContainer(this)
    }
}
