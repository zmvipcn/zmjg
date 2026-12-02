package com.zmjg.wages

import android.content.Context
import android.view.LayoutInflater
import androidx.appcompat.view.ContextThemeWrapper
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LaunchSmokeTest {

    private fun themedContext(): Context {
        val base = ApplicationProvider.getApplicationContext<Context>()
        return ContextThemeWrapper(base, R.style.Theme_Wages)
    }

    @Test
    fun inflateMainLayout() {
        LayoutInflater.from(themedContext()).inflate(R.layout.activity_main, null)
    }

    @Test
    fun inflateLoginLayout() {
        LayoutInflater.from(themedContext()).inflate(R.layout.activity_login, null)
    }
}