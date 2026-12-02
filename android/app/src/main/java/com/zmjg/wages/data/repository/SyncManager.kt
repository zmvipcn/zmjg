package com.zmjg.wages.data.repository

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.zmjg.wages.data.dao.ProjectDao
import com.zmjg.wages.data.dao.WorkRecordDao
import com.zmjg.wages.data.model.WorkRecordEntity
import com.zmjg.wages.network.ApiService
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncManager @Inject constructor(
    private val workRecordDao: WorkRecordDao,
    private val projectDao: ProjectDao,
    private val apiService: ApiService
) {
    
    private val _syncStatus = MutableLiveData<SyncState>()
    val syncStatus: LiveData<SyncState> = _syncStatus
    
    sealed class SyncState {
        object Idle : SyncState()
        object InProgress : SyncState()
        data class Success(val count: Int) : SyncState()
        data class Error(val message: String) : SyncState()
    }
    
    suspend fun syncAllRecords(): Int {
        _syncStatus.value = SyncState.InProgress
        
        try {
            val unsynced = workRecordDao.getUnsyncedRecords()
            if (unsynced.isEmpty()) {
                _syncStatus.value = SyncState.Success(0)
                return 0
            }
            
            Log.d("SyncManager", "找到 ${unsynced.size} 条待同步记录")

            val recordsJson = buildRecordsJson(unsynced)

            val response = apiService.batchSaveRecords(recordsJson)

            if (response.isSuccessful && response.body()?.isSuccess() == true) {
                val savedCount = response.body()!!.data?.count ?: 0

                workRecordDao.markAsSynced(unsynced.map { it.local_id })

                fetchLatestProjects()

                _syncStatus.value = SyncState.Success(savedCount)
                return savedCount
            } else {
                val bodyMessage = response.body()?.message
                val error = parseErrorMessage(
                    response.errorBody()?.string(),
                    bodyMessage?.takeIf { it.isNotBlank() } ?: response.message()
                )
                _syncStatus.value = SyncState.Error(error)
                throw Exception(error)
            }
        } catch (e: Exception) {
            Log.e("SyncManager", "同步失败", e)
            _syncStatus.value = SyncState.Error(e.message ?: "Unknown")
            throw e
        }
    }
    
    private fun buildRecordsJson(unsynced: List<WorkRecordEntity>): String {
        val array = org.json.JSONArray()
        unsynced.forEach { record ->
            array.put(
                org.json.JSONObject().apply {
                    put("project_id", record.project_id)
                    put("date", record.record_date)
                    put("days", record.work_days)
                    put("hours", record.overtime_hours.toDouble())
                    put("note", record.note ?: "")
                }
            )
        }
        return array.toString()
    }

    private fun parseErrorMessage(raw: String?, fallback: String?): String {
        if (!raw.isNullOrBlank()) {
            try {
                val obj = org.json.JSONObject(raw)
                val msg = obj.optString("message", "")
                if (msg.isNotBlank()) return msg
            } catch (_: Exception) {
            }
        }
        return fallback?.takeIf { it.isNotBlank() } ?: "同步失败，请稍后重试"
    }

    suspend fun pullRecordsToLocal(): Int {
        val response = apiService.getAllWorkRecords()
        val body = response.body()
        if (!response.isSuccessful || body?.isSuccess() != true) return 0
        val remote = body.data?.records ?: return 0
        var count = 0
        remote.forEach { item ->
            val existing = workRecordDao.getByProjectAndDate(item.projectId, item.recordDate)
            if (existing != null && !existing.synced) return@forEach
            if (existing != null &&
                existing.work_days == item.workDays &&
                existing.overtime_hours == item.overtimeHours &&
                (existing.note ?: "") == (item.note ?: "")
            ) {
                return@forEach
            }
            workRecordDao.insert(
                WorkRecordEntity(
                    project_id = item.projectId,
                    record_date = item.recordDate,
                    work_days = item.workDays,
                    overtime_hours = item.overtimeHours,
                    note = item.note,
                    synced = true
                )
            )
            count++
        }
        return count
    }

    private suspend fun fetchLatestProjects() {
        try {
            val response = apiService.getCurrentProjects()
            if (response.isSuccessful && response.body()?.isSuccess() == true) {
                // TODO: Update local projects from server
                Log.d("SyncManager", "项目数据已更新")
            }
        } catch (e: Exception) {
            Log.e("SyncManager", "获取最新项目失败", e)
        }
    }
}
