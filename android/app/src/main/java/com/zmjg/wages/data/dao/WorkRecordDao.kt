package com.zmjg.wages.data.dao

import androidx.room.*
import com.zmjg.wages.data.model.WorkRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkRecordDao {
    
    @Query("""SELECT * FROM work_records 
               WHERE project_id = :projectId AND record_date >= :startDate AND record_date <= :endDate""")
    fun getByProjectAndDateRange(
        projectId: Int, 
        startDate: String, 
        endDate: String
    ): Flow<List<WorkRecordEntity>>
    
    @Query("SELECT * FROM work_records WHERE local_id = :localId")
    suspend fun getByLocalId(localId: Long): WorkRecordEntity?
    
    @Query("SELECT * FROM work_records WHERE project_id = :projectId AND record_date = :date")
    suspend fun getByProjectAndDate(projectId: Int, date: String): WorkRecordEntity?

    @Query("SELECT * FROM work_records WHERE project_id = :projectId AND record_date < :date ORDER BY record_date DESC LIMIT 1")
    suspend fun getLatestBefore(projectId: Int, date: String): WorkRecordEntity?

    @Query("SELECT * FROM work_records WHERE project_id = :projectId")
    suspend fun getAllByProject(projectId: Int): List<WorkRecordEntity>
    
    @Query("SELECT * FROM work_records WHERE synced = 0 ORDER BY created_at ASC")
    suspend fun getUnsyncedRecords(): List<WorkRecordEntity>
    
    @Query("SELECT COUNT(*) FROM work_records WHERE project_id = :projectId AND synced = 0")
    suspend fun countUnsyncedByProject(projectId: Int): Int
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: WorkRecordEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<WorkRecordEntity>)
    
    @Update
    suspend fun update(record: WorkRecordEntity)
    
    @Delete
    suspend fun delete(record: WorkRecordEntity)
    
    @Query("DELETE FROM work_records WHERE local_id = :localId")
    suspend fun deleteByLocalId(localId: Long)
    
    @Query("DELETE FROM work_records WHERE project_id = :projectId")
    suspend fun deleteByProjectId(projectId: Int)
    
    @Query("UPDATE work_records SET synced = 1 WHERE local_id IN (:localIds)")
    suspend fun markAsSynced(localIds: List<Long>)
    
    @Query("UPDATE work_records SET synced = 1 WHERE project_id = :projectId AND record_date = :date")
    suspend fun markRecordAsSynced(projectId: Int, date: String)

    @Query("DELETE FROM work_records WHERE synced = 1")
    suspend fun deleteSyncedRecords()

    @Query("DELETE FROM work_records WHERE synced = 1 AND project_id = :projectId")
    suspend fun deleteSyncedRecordsByProject(projectId: Int)
}
