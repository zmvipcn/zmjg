package com.zmjg.wages.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: Int,
    val user_id: String,
    val name: String,
    val description: String? = null,
    val start_date: String,
    val end_date: String? = null,
    val status: Int = STATUS_ACTIVE, // 1: 进行中，2: 已结束
    val is_default: Boolean = false,
    val daily_wage: Float = 0f,
    val overtime_coefficient: Float = 1.5f,
    
    // 累计统计数据（从服务端获取）
    val total_days: Float = 0f,
    val total_overtime: Float = 0f,
    
    // 当前月份统计（计算字段，暂存于本地）
    val current_month_days: Double = 0.0,
    val current_month_overtime: Float = 0f,
    
    // 今日统计
    val today_display: Double = 0.0,
    val today_overtime: Float = 0f,
    
    val created_at: String,
    val updated_at: String? = null,
) {
    companion object {
        const val STATUS_ACTIVE = 1
        const val STATUS_HISTORY = 2
        
        fun byStatus(status: Int): String = when (status) {
            STATUS_ACTIVE -> "进行中"
            STATUS_HISTORY -> "已结束"
            else -> "未知"
        }
    }
    
    fun isActive(): Boolean = status == STATUS_ACTIVE
    
    fun calculateMonthWage(): Double {
        val wageFromDays = current_month_days * daily_wage
        val overtimeWage = current_month_overtime * daily_wage * overtime_coefficient / 8.0
        return (wageFromDays + overtimeWage)
    }
    
    fun calculateTotalWage(): Double {
        val wageFromDays = total_days * daily_wage
        val overtimeWage = total_overtime * daily_wage * overtime_coefficient / 8.0
        return (wageFromDays + overtimeWage)
    }
}
