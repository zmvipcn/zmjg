package com.zmjg.wages.network

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*
import com.zmjg.wages.network.model.*

interface ApiService {
    
    /**
     * Login with account and password
     */
    @FormUrlEncoded
    @POST("auth/login")
    suspend fun login(
        @Field("account") account: String,
        @Field("password") password: String
    ): Response<ApiResponse<LoginData>>
    
    /**
     * Logout current session
     */
    @GET("auth/logout")
    suspend fun logout(): Response<ApiResponse<Unit>>
    
    /**
     * Get current user info
     */
    @GET("auth/me")
    suspend fun getCurrentUser(): Response<ApiResponse<UserInfo>>

    /**
     * Update current user profile
     */
    @FormUrlEncoded
    @POST("auth/profile")
    suspend fun updateProfile(
        @Field("real_name") realName: String,
        @Field("phone") phone: String,
        @Field("email") email: String,
        @Field("bio") bio: String,
        @Field("signature") signature: String
    ): Response<ApiResponse<Any>>

    /**
     * Change login password
     */
    @FormUrlEncoded
    @POST("auth/password")
    suspend fun updatePassword(
        @Field("old_password") oldPassword: String,
        @Field("new_password") newPassword: String,
        @Field("confirm_password") confirmPassword: String
    ): Response<ApiResponse<Any>>
    
    /**
     * Get active projects list
     */
    @GET("project/current")
    suspend fun getCurrentProjects(): Response<ApiResponse<CurrentProjectsData>>

    /**
     * Get latest app package info
     */
    @GET("workrecord/all")
    suspend fun getAllWorkRecords(): Response<ApiResponse<AllWorkRecordsData>>

    @GET("app/latest")
    suspend fun getLatestApp(
        @Query("platform") platform: String = "android"
    ): Response<ApiResponse<AppVersionData?>>

    @GET("notices")
    suspend fun getNotices(
        @Query("since_id") sinceId: Long = 0,
        @Query("limit") limit: Int = 50
    ): Response<ApiResponse<NoticesData>>

    /**
     * 提交帮助与反馈
     */
    @FormUrlEncoded
    @POST("feedback")
    suspend fun submitFeedback(
        @Field("content") content: String,
        @Field("contact") contact: String
    ): Response<ApiResponse<Unit>>
    
    /**
     * Create new project
     */
    @FormUrlEncoded
    @POST("project/create")
    suspend fun createProject(
        @Field("name") name: String,
        @Field("start_date") startDate: String,
        @Field("description") description: String?,
        @Field("daily_wage") dailyWage: Float,
        @Field("overtime_coefficient") overtimeCoef: Float,
        @Field("is_default") isDefault: Boolean,
        @Field("location") location: String?,
        @Field("latitude") latitude: Double?,
        @Field("longitude") longitude: Double?,
        @Field("hours_per_day") hoursPerDay: Float,
        @Field("overtime_mode") overtimeMode: String,
        @Field("overtime_hours_per_day") overtimeHoursPerDay: Float
    ): Response<ApiResponse<Unit>>
    
    /**
     * Update project info
     */
    @FormUrlEncoded
    @PUT("project/{id}")
    suspend fun updateProject(
        @Path("id") projectId: Int,
        @Field("name") name: String?,
        @Field("start_date") startDate: String?,
        @Field("description") description: String?,
        @Field("daily_wage") dailyWage: Float?,
        @Field("overtime_coefficient") overtimeCoef: Float?,
        @Field("location") location: String?,
        @Field("latitude") latitude: Double?,
        @Field("longitude") longitude: Double?,
        @Field("hours_per_day") hoursPerDay: Float?,
        @Field("overtime_mode") overtimeMode: String?,
        @Field("overtime_hours_per_day") overtimeHoursPerDay: Float?
    ): Response<ApiResponse<Any>>
    
    /**
     * Set project as default
     */
    @POST("project/{id}/default")
    suspend fun setAsDefault(@Path("id") projectId: Int): Response<ApiResponse<Unit>>
    
    /**
     * End project
     */
    @POST("project/{id}/end")
    suspend fun endProject(@Path("id") projectId: Int): Response<ApiResponse<Unit>>
    
    /**
     * Get history projects
     */
    @GET("project/history")
    suspend fun getHistoryProjects(): Response<ApiResponse<HistoryProjectsData>>
    
    /**
     * Get project detail with calendar
     */
    @GET("project/{id}/detail")
    suspend fun getProjectDetail(
        @Path("id") projectId: Int,
        @Query("year") year: String,
        @Query("month") month: String
    ): Response<ApiResponse<ProjectDetailData>>
    
    /**
     * Update wage settings
     */
    @FormUrlEncoded
    @PUT("project/{id}/wage")
    suspend fun updateWage(
        @Path("id") projectId: Int,
        @Field("daily_wage") dailyWage: Float,
        @Field("overtime_coefficient") overtimeCoef: Float
    ): Response<ApiResponse<Unit>>
    
    /**
     * Save single work record
     */
    @FormUrlEncoded
    @POST("workrecord/save")
    suspend fun saveWorkRecord(
        @Query("project_id") projectId: Int,
        @Query("date") date: String,
        @Field("days") days: String,
        @Field("overtime_hours") overtimeHours: Float,
        @Field("note") note: String?
    ): Response<ApiResponse<WorkRecordSaveData>>
    
    /**
     * Quick record: add days/hours or copy previous day
     */
    @FormUrlEncoded
    @POST("workrecord/quick")
    suspend fun quickRecord(
        @Query("project_id") projectId: Int,
        @Query("date") date: String,
        @Field("add_days") addDays: Float,
        @Field("add_hours") addHours: Float,
        @Field("copy_previous") copyPrevious: Boolean
    ): Response<ApiResponse<Any>>

    /**
     * Batch save work records (for offline sync)
     */
    @POST("workrecord/batch-save")
    suspend fun batchSaveRecords(
        @Body records: List<Map<String, Any>>
    ): Response<ApiResponse<BatchSaveData>>
    
    /**
     * Delete work record
     */
    @DELETE("workrecord/delete")
    suspend fun deleteWorkRecord(@Query("id") id: Int): Response<ApiResponse<Unit>>
    
    /**
     * Get monthly calendar records
     */
    @GET("workrecord/calendar")
    suspend fun getCalendarRecords(
        @Query("project_id") projectId: Int,
        @Query("year") year: String,
        @Query("month") month: String
    ): Response<ApiResponse<CalendarData>>
}
