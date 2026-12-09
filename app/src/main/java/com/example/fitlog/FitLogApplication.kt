package com.example.fitlog

import android.app.Application
import com.example.fitlog.di.AppContainer
import com.example.fitlog.di.DefaultAppContainer

class FitLogApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
