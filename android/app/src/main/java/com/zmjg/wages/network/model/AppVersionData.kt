package com.zmjg.wages.network.model

import com.google.gson.annotations.SerializedName as Name

data class AppVersionData(
    val platform: String? = null,
    val version: String? = null,
    @Name("version_code") val versionCode: Int = 0,
    @Name("file_name") val fileName: String? = null,
    @Name("file_url") val fileUrl: String? = null,
    @Name("file_size") val fileSize: String? = null,
    @Name("update_note") val updateNote: String? = null,
    @Name("force_update") val forceUpdate: Boolean = false,
    @Name("update_time") val updateTime: String? = null
)