package com.ertigaos.headunit

import android.app.Application

class ErtigaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: ErtigaApp
            private set
    }
}
