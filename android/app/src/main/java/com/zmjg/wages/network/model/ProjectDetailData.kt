package com.zmjg.wages.network.model

data class ProjectDetailData(
    val project: ProjectFull,
    val calendar: CalendarInfo
)

data class ProjectFull(
    val id: Int,
    val name: String,
    val location: String? = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val status: Int,
    val is_default: Boolean,
    val start_date: String,
    val end_date: String? = null,
    val daily_wage: Float,
    val overtime_coefficient: Float,
    val hours_per_day: Float = 8f,
    val overtime_mode: String = "coefficient",
    val overtime_hours_per_day: Float = 8f,
    val total_days: Float,
    val total_overtime: Float
)

data class CalendarInfo(
    val year: String,
    val month: Int,
    val month_index: Int,
    val start_offset: Int,
    val days_in_month: Int,
    val records: Map<String, RecordItem> // date -> record
)

data class RecordItem(
    val id: Long?,
    val work_days: Double,
    val overtime_hours: Float,
    val note: String? = null,
    val created_at: String? = null,
    val synced: Boolean = true
)
