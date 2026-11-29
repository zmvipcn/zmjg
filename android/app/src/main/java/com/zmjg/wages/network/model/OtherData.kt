package com.zmjg.wages.network.model

data class CalendarData(
    val project_id: Int,
    val year: String,
    val month: Int,
    val records: Map<String, RecordItem>
)

data class BatchSaveData(
    val count: Int
)

data class WorkRecordSaveData(
    val message: String
)

data class HistoryProjectsData(
    val projects: List<ProjectItem>
)
