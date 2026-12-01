package com.zmjg.wages.network.model

import com.google.gson.annotations.SerializedName as Name

data class CurrentProjectsData(
    val projects: List<ProjectItem>,
    val max_active_projects: Int = 3,
    val can_create: Boolean = true
)

data class ProjectItem(
    val id: Int,
    val name: String,
    val location: String? = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val description: String?,
    val start_date: String,
    val status: Int,
    val is_default: Boolean,
    val daily_wage: Float,
    val overtime_coefficient: Float,
    val hours_per_day: Float = 8f,
    val overtime_mode: String = "coefficient",
    val overtime_hours_per_day: Float = 8f,
    val total_days: Float = 0f,
    val total_overtime: Float = 0f,
    val stats: MonthStats? = null,
    @Name("create_time") val created_at: String? = null
)

data class MonthStats(
    val current_month_days: Double,
    val current_month_overtime: Float,
    val total_days: Float,
    val total_overtime: Float,
    @Name("today_days") val today_display: Double,
    val today_overtime: Float,
    @Name("yesterday_days") val yesterday_display: Double = 0.0,
    val yesterday_overtime: Float = 0f
)
