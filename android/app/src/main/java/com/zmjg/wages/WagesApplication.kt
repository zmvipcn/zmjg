package com.zmjg.wages

import android.app.Application
import com.zmjg.wages.util.CrashHandler
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class WagesApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        CrashHandler.install(this)
    }
}
