package com.zmjg.wages.data.repository

import com.zmjg.wages.data.dao.ProjectDao
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.network.model.CurrentProjectsData
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProjectRepository @Inject constructor(
    private val projectDao: ProjectDao,
    private val apiService: ApiService
) {
    
    fun getActiveProjects(userId: String) = projectDao.getActiveByUser(userId)
    
    fun getHistoryProjects(userId: String) = projectDao.getHistoryByUser(userId)
    
    suspend fun getProjectById(id: Int) = projectDao.getById(id)
    
    suspend fun saveActiveProjects(data: CurrentProjectsData, userId: String) {
        data.projects.forEach { apiProject ->
            val entity = com.zmjg.wages.data.model.ProjectEntity(
                id = apiProject.id,
                user_id = userId,
                name = apiProject.name,
                description = apiProject.description,
                start_date = apiProject.start_date,
                status = apiProject.status,
                is_default = apiProject.is_default,
                daily_wage = apiProject.daily_wage,
                overtime_coefficient = apiProject.overtime_coefficient,
                total_days = apiProject.total_days,
                total_overtime = apiProject.total_overtime,
                current_month_days = apiProject.stats?.current_month_days ?: 0.0,
                created_at = "2026-11-28 00:00:00"
            )
            projectDao.insert(entity)
        }
    }
    }
    
    suspend fun insertSingle(project: com.zmjg.wages.data.model.ProjectEntity): Long {
        return projectDao.insert(project)
    }
}
