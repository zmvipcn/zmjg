package com.zmjg.wages.network

object SessionTokenStore {

    @Volatile
    var token: String? = null
}