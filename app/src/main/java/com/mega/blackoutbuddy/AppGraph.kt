package com.mega.blackoutbuddy

import android.content.Context

/** Manual singletons, no DI framework. */
object AppGraph {
    lateinit var appContext: Context
        private set

    fun init(context: Context) {
        appContext = context.applicationContext
    }
}
