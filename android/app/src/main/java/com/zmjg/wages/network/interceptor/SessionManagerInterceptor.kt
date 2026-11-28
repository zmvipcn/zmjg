package com.zmjg.wages.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.ConcurrentHashMap

class SessionManagerInterceptor : Interceptor {
    
    private val sessionIds = ConcurrentHashMap<String, String>() // baseUrl -> sessionId
    
    fun setSession(baseUrl: String, sessionId: String) {
        sessionIds[baseUrl] = sessionId
    }
    
    fun clearSession() {
        sessionIds.clear()
    }
    
    override fun intercept(chain: Interceptor.Chain): Response {
        val requestBuilder = chain.request().newBuilder()
        
        val baseUrl = chain.request().url.toString().substringBefore("/api")
        val sessionToken = sessionIds[baseUrl] ?: sessionIds.values.firstOrNull()
        
        if (!sessionToken.isNullOrEmpty()) {
            requestBuilder.addHeader("Cookie", "PHPSESSID=$sessionToken")
        }
        
        val response = chain.proceed(requestBuilder.build())
        
        if (response.code == 401) {
            clearSession()
        }
        
        return response
    }
}
