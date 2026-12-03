package com.abid.duacompanion

import android.app.Application
import com.abid.duacompanion.platform.initDuaCompanion

class DuaCompanionApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initDuaCompanion(this)
    }
}
