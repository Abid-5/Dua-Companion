package com.abid.duacompanion.platform

import android.content.Context

object AndroidAppContext {
    lateinit var applicationContext: Context
        private set

    fun init(context: Context) {
        applicationContext = context.applicationContext
    }
}

fun initDuaCompanion(context: Context) {
    AndroidAppContext.init(context)
}
