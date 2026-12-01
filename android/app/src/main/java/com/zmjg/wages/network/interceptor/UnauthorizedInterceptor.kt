package com.zmjg.wages.network.interceptor

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.zmjg.wages.network.AppContextHolder
import com.zmjg.wages.network.SessionTokenStore
import com.zmjg.wages.ui.auth.LoginActivity
import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.atomic.AtomicBoolean

class UnauthorizedInterceptor : Interceptor {

    private val redirecting = AtomicBoolean(false)

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.code == 401) {
            SessionTokenStore.token = null
            val context = AppContextHolder.appContext
            if (context != null && redirecting.compareAndSet(false, true)) {
                context.getSharedPreferences("wages_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .apply()
                val intent = Intent(context, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                context.startActivity(intent)
                Handler(Looper.getMainLooper()).postDelayed({ redirecting.set(false) }, 3000)
            }
        }
        return response
    }
}