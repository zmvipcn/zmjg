package com.zmjg.wages.network.model

import com.google.gson.annotations.SerializedName as Name

data class LoginData(
    val user: UserInfo,
    val token: String
)

data class UserInfo(
    val id: Int,
    val real_name: String,
    val role: String = "user",
    val avatar: String? = null,
    val phone: String? = null,
   val email: String? = null,
    @Name("signature") val bio: String? = null,
)
