package com.zmjg.wages.network

import android.content.Context

object AppContextHolder {

    @Volatile
    var appContext: Context? = null
}