package com.zmjg.wages.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "work_records",
    primaryKeys = ["project_id", "record_date"]
)
data class WorkRecordEntity(
    val project_id: Int,
    val record_date: String,
    val work_days: Double,
    val overtime_hours: Float = 0f,
    val note: String? = null,
    val synced: Boolean = false,
    
    @PrimaryKey(autoGenerate = true)
    val local_id: Long = System.currentTimeMillis(),
    
    val created_at: String = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.CHINESE).format(java.util.Date()),
    val updated_at: String? = null,
) {
    fun formatDate(): String {
        return record_date.replace("-", "/")
    }
    
    fun getDisplayDays(): String {
        if (work_days == 1.0) return "1 天"
        if (work_days % 1 == 0L) return "$work_days 天"
        return String.format("%.1f 天", work_days)
    }
    
    fun getDisplayOvertime(): String {
        if (overtime_hours <= 0) return ""
        if (overtime_hours % 1 == 0f) return "${overtime_hours}h"
        return String.format("%.1fh", overtime_hours)
    }
}
