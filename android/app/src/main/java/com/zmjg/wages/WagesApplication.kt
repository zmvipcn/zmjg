package com.zmjg.wages

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class WagesApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        javaSecurityManager = this
    }
}
