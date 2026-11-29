package com.zmjg.wages.data.repository

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.zmjg.wages.data.dao.ProjectDao
import com.zmjg.wages.data.dao.WorkRecordDao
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
            
            val records = unsynced.map { record ->
                mapOf(
                    "project_id" to record.project_id,
                    "date" to record.record_date,
                    "days" to (record.work_days * 100).toInt(),
                    "hours" to (record.overtime_hours * 10).toInt(),
                    "note" to (record.note ?: "")
                ) as Map<String, Any>
            }
            
            val response = apiService.batchSaveRecords(records)
            
            if (response.isSuccessful && response.body()?.isSuccess() == true) {
                val savedCount = response.body()!!.data?.count ?: 0
                
                unsynced.forEach { record ->
                    workRecordDao.update(record.copy(synced = true))
                }
                
                fetchLatestProjects()
                
                _syncStatus.value = SyncState.Success(savedCount)
                return savedCount
            } else {
                val error = response.message() ?: "Unknown error"
                _syncStatus.value = SyncState.Error(error)
                throw Exception(error)
            }
        } catch (e: Exception) {
            Log.e("SyncManager", "同步失败", e)
            _syncStatus.value = SyncState.Error(e.message ?: "Unknown")
            throw e
        }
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
