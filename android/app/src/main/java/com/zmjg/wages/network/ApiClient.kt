package com.zmjg.wages.network

import com.zmjg.wages.BuildConfig
import com.zmjg.wages.network.interceptor.SessionManagerInterceptor
import com.zmjg.wages.network.interceptor.UnauthorizedInterceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    private var retrofit: Retrofit? = null
    private var cachedBaseUrl: String? = null

    fun getInstance(baseUrl: String): Retrofit {
        val normalized = normalizeBaseUrl(baseUrl)
        val current = retrofit
        if (current == null || cachedBaseUrl != normalized) {
            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BODY
                } else {
                    HttpLoggingInterceptor.Level.BASIC
                }
            }

            val okHttpClient = OkHttpClient.Builder()
                .addInterceptor(loggingInterceptor)
                .addInterceptor(SessionManagerInterceptor())
                .addInterceptor(UnauthorizedInterceptor())
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build()

            retrofit = Retrofit.Builder()
                .baseUrl(normalized)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            cachedBaseUrl = normalized
        }

        return retrofit!!
    }

    fun getService(baseUrl: String = BuildConfig.API_BASE_URL): ApiService {
        return getInstance(baseUrl).create(ApiService::class.java)
    }

    fun clearInstance() {
        retrofit = null
        cachedBaseUrl = null
    }

    private fun normalizeBaseUrl(baseUrl: String): String {
        val trimmed = baseUrl.trim()
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }
}