package com.mega.blackoutbuddy

import android.app.Application

class BlackoutApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
    }
}
