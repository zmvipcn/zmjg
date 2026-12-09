package com.zmjg.wages.network.model

import com.google.gson.annotations.SerializedName as Name

data class NoticesData(
    val list: List<NoticeItem> = emptyList(),
    @Name("latest_id") val latestId: Long = 0
)

data class NoticeItem(
    val id: Long = 0,
    val title: String = "",
    val content: String = "",
    @Name("created_at") val createdAt: String = ""
)
