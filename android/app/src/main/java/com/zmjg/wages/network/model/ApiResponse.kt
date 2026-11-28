package com.zmjg.wages.network.model

data class ApiResponse<T>(
    val code: Int,
    val message: String,
    val data: T? = null
) {
    fun isSuccess(): Boolean = code == 0
}
