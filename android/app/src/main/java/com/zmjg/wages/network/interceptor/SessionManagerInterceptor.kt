package com.zmjg.wages.network.interceptor

import com.zmjg.wages.network.SessionTokenStore
import okhttp3.Interceptor
import okhttp3.Response

class SessionManagerInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = SessionTokenStore.token
        val request = if (token.isNullOrEmpty()) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .addHeader("Cookie", "PHPSESSID=$token")
                .build()
        }
        return chain.proceed(request)
    }
}