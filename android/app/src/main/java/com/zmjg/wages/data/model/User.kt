package com.zmjg.wages.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: Int,
    val real_name: String,
    val role: Int = 1,
    val avatar: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val bio: String? = null,
    val signature: String? = null,
    val last_login_ip: String? = null,
) {
    fun isSuperAdmin(): Boolean = role == 100
    
    fun isAdmin(): Boolean = role in listOf(100, 50)
}
