package com.zmjg.wages.network.model

import com.google.gson.annotations.SerializedName as Name

data class AllWorkRecordsData(
    val records: List<RemoteWorkRecord> = emptyList()
)

data class RemoteWorkRecord(
    @Name("project_id") val projectId: Int,
    @Name("record_date") val recordDate: String,
    @Name("work_days") val workDays: Double = 0.0,
    @Name("overtime_hours") val overtimeHours: Float = 0f,
    val note: String? = null
)