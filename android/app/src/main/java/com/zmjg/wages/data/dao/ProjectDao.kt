package com.zmjg.wages.data.dao

import androidx.room.*
import com.zmjg.wages.data.model.ProjectEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    
    @Query("SELECT * FROM projects WHERE user_id = :userId ORDER BY is_default DESC, created_at ASC")
    fun getAllByUser(userId: String): Flow<List<ProjectEntity>>
    
    @Query("SELECT * FROM projects WHERE user_id = :userId AND status = 1 ORDER BY is_default DESC, created_at ASC")
    fun getActiveByUser(userId: String): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE user_id = :userId AND status = 1 ORDER BY is_default DESC, created_at ASC")
    suspend fun getActiveList(userId: String): List<ProjectEntity>

    @Query("SELECT * FROM projects WHERE user_id = :userId AND status = 0 ORDER BY end_date DESC")
    suspend fun getHistoryList(userId: String): List<ProjectEntity>

    @Query("DELETE FROM projects WHERE user_id = :userId AND status = 1")
    suspend fun deleteActiveByUser(userId: String)

    @Query("DELETE FROM projects WHERE user_id = :userId AND status = 0")
    suspend fun deleteHistoryByUser(userId: String)
    
    @Query("SELECT * FROM projects WHERE user_id = :userId AND status = 0 ORDER BY end_date DESC")
    fun getHistoryByUser(userId: String): Flow<List<ProjectEntity>>
    
    @Query("SELECT * FROM projects WHERE id = :projectId")
    suspend fun getById(projectId: Int): ProjectEntity?
    
    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    fun getByIdFlow(projectId: Int): Flow<ProjectEntity?>
    
    @Query("SELECT * FROM projects WHERE is_default = 1 AND status = 1 LIMIT 1")
    suspend fun getDefaultActive(): ProjectEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(project: ProjectEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(projects: List<ProjectEntity>)
    
    @Update
    suspend fun update(project: ProjectEntity)
    
    @Delete
    suspend fun delete(project: ProjectEntity)
    
    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteById(projectId: Int)
    
    @Query("DELETE FROM projects WHERE user_id = :userId")
    suspend fun deleteAllByUser(userId: String)
    
    @Query("UPDATE projects SET is_default = 0 WHERE user_id = :userId AND status = 1")
    suspend fun clearDefaultFlags(userId: String)
    
    @Query("UPDATE projects SET is_default = 1 WHERE id = :projectId")
    suspend fun setAsDefault(projectId: Int)
    
    @Transaction
    suspend fun setProjectAsDefault(projectId: Int, userId: String) {
        clearDefaultFlags(userId)
        setAsDefault(projectId)
    }
}
