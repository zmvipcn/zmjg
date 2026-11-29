package com.zmjg.wages.di

import com.zmjg.wages.network.ApiClient
import com.zmjg.wages.network.ApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    
    @Provides
    @Singleton
    fun provideApiService(): ApiService {
        return ApiClient.getService()
    }
}
