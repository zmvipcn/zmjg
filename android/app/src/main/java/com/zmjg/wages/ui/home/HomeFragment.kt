package com.zmjg.wages.ui.home

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Network
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.gson.Gson
import com.zmjg.wages.R
import com.zmjg.wages.data.dao.ProjectDao
import com.zmjg.wages.data.dao.WorkRecordDao
import com.zmjg.wages.data.manager.AppSettings
import com.zmjg.wages.data.manager.SessionManager
import com.zmjg.wages.data.model.ProjectEntity
import com.zmjg.wages.data.model.WorkRecordEntity
import com.zmjg.wages.data.repository.SyncManager
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.network.model.CurrentProjectsData
import com.zmjg.wages.network.model.ProjectItem
import com.zmjg.wages.ui.project.ProjectDetailActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class HomeFragment : Fragment() {

    @Inject
    lateinit var apiService: ApiService

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var workRecordDao: WorkRecordDao

    @Inject
    lateinit var projectDao: ProjectDao

    @Inject
    lateinit var syncManager: SyncManager

    @Inject
    lateinit var appSettings: AppSettings

    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var recyclerView: RecyclerView
    private lateinit var layoutEmpty: View
    private lateinit var btnAddProject: ImageButton
    private lateinit var btnCreateProject: Button
    private lateinit var tvDateTime: TextView

    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockRunnable = object : Runnable {
        override fun run() {
            if (isAdded) {
                tvDateTime.text = SimpleDateFormat(
                    "yyyy年MM月dd日 HH:mm:ss",
                    Locale.getDefault()
                ).format(Date())
                clockHandler.postDelayed(this, 1000)
            }
        }
    }

    private lateinit var adapter: ProjectAdapter
    private var quickActionInProgress = false
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var lastErrorToastAt = 0L

    private val gson = Gson()
    private val prefs by lazy {
        requireContext().getSharedPreferences("projects_cache", Context.MODE_PRIVATE)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        clockHandler.post(clockRunnable)
        setupRecyclerView()

        swipeRefresh.setOnRefreshListener { loadProjects(userTriggered = true) }
        btnAddProject.setOnClickListener { showAddMenu() }
        btnCreateProject.setOnClickListener { showCreateDialog() }

        registerNetworkCallback()
    }

    override fun onResume() {
        super.onResume()
        if (isAdded) {
            adapter.setDefaultWageVisible(appSettings.showWageByDefault)
            showLocalProjects()
            loadProjects()
        }
    }

    override fun onDestroyView() {
        networkCallback?.let { callback ->
            runCatching {
                val cm = requireContext().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                cm.unregisterNetworkCallback(callback)
            }
        }
        networkCallback = null
        clockHandler.removeCallbacks(clockRunnable)
        super.onDestroyView()
    }

    private fun registerNetworkCallback() {
        val cm = requireContext().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                view?.post {
                    if (isAdded) {
                        lifecycleScope.launch {
                            if (appSettings.autoSync) {
                                runCatching { syncManager.syncAllRecords() }
                            }
                            loadProjects()
                        }
                    }
                }
            }
        }
        networkCallback = callback
        runCatching { cm.registerDefaultNetworkCallback(callback) }
    }

    private fun initViews(view: View) {
        swipeRefresh = view.findViewById(R.id.swipe_refresh)
        recyclerView = view.findViewById(R.id.recycler_projects)
        layoutEmpty = view.findViewById(R.id.layout_empty)
        btnAddProject = view.findViewById(R.id.btn_add_project)
        btnCreateProject = view.findViewById(R.id.btn_create_project)
        tvDateTime = view.findViewById(R.id.tv_current_datetime)
    }

    private fun setupRecyclerView() {
        adapter = ProjectAdapter(
            onItemClick = { project -> openProject(project) },
            onQuickAction = { project, action -> onQuickAction(project, action) }
        )
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = adapter
        adapter.setDefaultWageVisible(appSettings.showWageByDefault)
    }

    private fun openProject(project: ProjectEntity) {
        val intent = Intent(requireContext(), ProjectDetailActivity::class.java).apply {
            putExtra("PROJECT_ID", project.id)
            putExtra("PROJECT_NAME", project.name)
            putExtra("DAILY_WAGE", project.daily_wage)
            putExtra("OVERTIME_COEF", project.overtime_coefficient)
            putExtra("HOURS_PER_DAY", project.hours_per_day)
            putExtra("OVERTIME_MODE", project.overtime_mode)
            putExtra("OVERTIME_HOURS_PER_DAY", project.overtime_hours_per_day)
            putExtra("LOCATION", project.location)
            putExtra("TOTAL_DAYS", project.total_days)
            putExtra("TOTAL_OT", project.total_overtime)
            putExtra("STATUS", project.status)
            putExtra("IS_DEFAULT", project.is_default)
        }
        startActivity(intent)
    }

    private fun showAddMenu() {
        val popup = PopupMenu(requireContext(), btnAddProject)
        popup.menuInflater.inflate(R.menu.home_add_menu, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_create_project -> {
                    showCreateDialog()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun showLocalProjects() {
        lifecycleScope.launch {
            val list = loadLocalWithStats()
            if (list.isNotEmpty() && adapter.itemCount == 0) {
                display(list)
            }
        }
    }

    private suspend fun loadLocalWithStats(): List<ProjectEntity> {
        val userId = sessionManager.userId.toString()
        val local = runCatching { projectDao.getActiveList(userId) }.getOrNull()
        if (local.isNullOrEmpty()) return emptyList()
        return applyLocalStats(local)
    }

    private suspend fun applyLocalStats(projects: List<ProjectEntity>): List<ProjectEntity> {
        if (projects.isEmpty()) return projects
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(
            Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time
        )
        val monthPrefix = today.substring(0, 7)
        return projects.map { project ->
            val records = runCatching { workRecordDao.getAllByProject(project.id) }
                .getOrDefault(emptyList())
            if (records.isEmpty()) {
                project
            } else {
                var totalDays = 0.0
                var totalOvertime = 0f
                var monthDays = 0.0
                var monthOvertime = 0f
                var todayDays = project.today_display
                var todayOvertime = project.today_overtime
                var yesterdayDays = project.yesterday_display
                var yesterdayOvertime = project.yesterday_overtime
                records.forEach { record ->
                    totalDays += record.work_days
                    totalOvertime += record.overtime_hours
                    if (record.record_date.startsWith(monthPrefix)) {
                        monthDays += record.work_days
                        monthOvertime += record.overtime_hours
                    }
                    if (record.record_date == today) {
                        todayDays = record.work_days
                        todayOvertime = record.overtime_hours
                    }
                    if (record.record_date == yesterday) {
                        yesterdayDays = record.work_days
                        yesterdayOvertime = record.overtime_hours
                    }
                }
                project.copy(
                    total_days = totalDays.toFloat(),
                    total_overtime = totalOvertime,
                    current_month_days = monthDays,
                    current_month_overtime = monthOvertime,
                    today_display = todayDays,
                    today_overtime = todayOvertime,
                    yesterday_display = yesterdayDays,
                    yesterday_overtime = yesterdayOvertime
                )
            }
        }
    }

    private fun loadProjects(userTriggered: Boolean = false) {
        val userId = sessionManager.userId.toString()
        lifecycleScope.launch {
            if (userTriggered) swipeRefresh.isRefreshing = true
            runCatching { syncManager.syncAllRecords() }
            try {
                val response = apiService.getCurrentProjects()
                val body = response.body()
                if (response.isSuccessful && body?.isSuccess() == true) {
                    val data = body.data
                    if (data != null) {
                        cacheProjects(data)
                        val entities = data.projects.map { it.toEntity() }
                        runCatching {
                            projectDao.deleteActiveByUser(userId)
                            projectDao.insertAll(entities)
                        }
                        runCatching { syncManager.pullRecordsToLocal() }
                        display(applyLocalStats(entities))
                        runCatching { cacheHistoryProjects(userId) }
                    } else {
                        display(emptyList())
                    }
                } else {
                    showOfflineOrError(body?.message ?: "加载项目失败", silent = !userTriggered)
                }
            } catch (e: Exception) {
                showOfflineOrError("网络错误：${e.message ?: "未知错误"}", silent = !userTriggered)
            } finally {
                swipeRefresh.isRefreshing = false
            }
        }
    }

    private suspend fun display(list: List<ProjectEntity>) {
        adapter.submitList(list) { updateEmptyState(list.isEmpty()) }
        val unsynced = list.filter { workRecordDao.countUnsyncedByProject(it.id) > 0 }
            .map { it.id }
            .toSet()
        adapter.setUnsynced(unsynced)
    }

    private suspend fun cacheHistoryProjects(userId: String) {
        val response = apiService.getHistoryProjects()
        val body = response.body()
        if (!response.isSuccessful || body?.isSuccess() != true) return
        val list = body.data?.projects?.map { it.toEntity() } ?: return
        projectDao.deleteHistoryByUser(userId)
        projectDao.insertAll(list)
    }

    private fun showOfflineOrError(message: String, silent: Boolean = false) {
        lifecycleScope.launch {
            val local = loadLocalWithStats()
            if (local.isNotEmpty()) {
                display(local)
                if (!silent) toast("离线模式：显示本地数据")
                return@launch
            }
            val cached = loadCachedProjects()
            if (cached != null) {
                if (adapter.itemCount == 0) {
                    display(cached.projects.map { it.toEntity() })
                }
                if (!silent) toast("离线模式：显示缓存项目")
            } else {
                if (adapter.itemCount > 0) return@launch
                val now = System.currentTimeMillis()
                if (!silent && now - lastErrorToastAt > 3000) {
                    lastErrorToastAt = now
                    toast(message)
                }
                updateEmptyState(true)
            }
        }
    }

    private fun cacheProjects(data: CurrentProjectsData) {
        prefs.edit().putString(cacheKey(), gson.toJson(data)).apply()
    }

    private fun loadCachedProjects(): CurrentProjectsData? {
        val raw = prefs.getString(cacheKey(), null) ?: return null
        return runCatching { gson.fromJson(raw, CurrentProjectsData::class.java) }.getOrNull()
    }

    private fun cacheKey(): String = "current_${sessionManager.userId}"

    private fun updateEmptyState(empty: Boolean) {
        layoutEmpty.visibility = if (empty) View.VISIBLE else View.GONE
    }

    private fun onQuickAction(project: ProjectEntity, action: QuickAction) {
        if (quickActionInProgress) return
        quickActionInProgress = true

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val addDays = if (action == QuickAction.DAY) 1f else 0f
        val addHours = when (action) {
            QuickAction.OVERTIME_1 -> 1f
            QuickAction.OVERTIME_HALF -> 0.5f
            else -> 0f
        }
        val copyPrevious = action == QuickAction.COPY_PREVIOUS

        lifecycleScope.launch {
            try {
                val saved = saveLocalRecord(project, action, today, addDays, addHours, copyPrevious)
                if (!saved) return@launch
                toast(quickActionMessage(action))
                display(loadLocalWithStats())
            } finally {
                quickActionInProgress = false
            }
            syncInBackground()
        }
    }

    private suspend fun saveLocalRecord(
        project: ProjectEntity,
        action: QuickAction,
        today: String,
        addDays: Float,
        addHours: Float,
        copyPrevious: Boolean
    ): Boolean {
        val existing = workRecordDao.getByProjectAndDate(project.id, today)
        if (action == QuickAction.DAY && existing != null && existing.work_days >= 1.0) {
            toast("今日已成功记录，无需再记")
            return false
        }
        var baseDays = existing?.work_days ?: 0.0
        var baseHours = existing?.overtime_hours ?: 0f
        var note = existing?.note

        if (copyPrevious) {
            val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(
                Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time
            )
            val previous = workRecordDao.getByProjectAndDate(project.id, yesterday)
            val previousDays = previous?.work_days ?: project.yesterday_display
            val previousHours = previous?.overtime_hours ?: project.yesterday_overtime
            if (previousDays <= 0.0 && previousHours <= 0f) {
                toast("前日无记录，无法一键记工")
                return false
            }
            baseDays = maxOf(baseDays, previousDays)
            baseHours = maxOf(baseHours, previousHours)
            if (note.isNullOrBlank()) note = previous?.note
        }

        val newDays = (baseDays + addDays).coerceAtLeast(0.0)
        val newHours = (baseHours + addHours).coerceAtLeast(0f)

        workRecordDao.insert(
            WorkRecordEntity(
                project_id = project.id,
                record_date = today,
                work_days = newDays,
                overtime_hours = newHours,
                note = note,
                synced = false
            )
        )
        return true
    }

    private fun syncInBackground() {
        lifecycleScope.launch {
            val synced = runCatching { syncManager.syncAllRecords() }.isSuccess
            if (synced) {
                runCatching { syncManager.pullRecordsToLocal() }
                display(loadLocalWithStats())
            }
        }
    }

    private fun quickActionMessage(action: QuickAction): String = when (action) {
        QuickAction.DAY -> "已记 1 天"
        QuickAction.OVERTIME_1 -> "已加班 1 小时"
        QuickAction.OVERTIME_HALF -> "已加班 0.5 小时"
        QuickAction.COPY_PREVIOUS -> "已按前一天记工"
    }

    private fun showCreateDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_create_project, null)
        val etName = dialogView.findViewById<EditText>(R.id.et_project_name)
        val etDate = dialogView.findViewById<EditText>(R.id.et_start_date)
        val etWage = dialogView.findViewById<EditText>(R.id.et_daily_wage)
        val etHoursPerDay = dialogView.findViewById<EditText>(R.id.et_hours_per_day)
        val rgMode = dialogView.findViewById<RadioGroup>(R.id.rg_overtime_mode)
        val etOvertime = dialogView.findViewById<EditText>(R.id.et_overtime)
        val etOtHours = dialogView.findViewById<EditText>(R.id.et_ot_hours_per_day)
        val etLocation = dialogView.findViewById<EditText>(R.id.et_location)
        val btnLocate = dialogView.findViewById<Button>(R.id.btn_locate)
        val etDescription = dialogView.findViewById<EditText>(R.id.et_description)

        var latitude: Double? = null
        var longitude: Double? = null

        etDate.setText(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
        etOvertime.setText("1.5")
        etHoursPerDay.setText(appSettings.defaultHoursPerDay.toString())
        etOtHours.setText(appSettings.defaultHoursPerDay.toString())

        rgMode.setOnCheckedChangeListener { _, checkedId ->
            val byCoefficient = checkedId == R.id.rb_coefficient
            etOvertime.visibility = if (byCoefficient) View.VISIBLE else View.GONE
            etOtHours.visibility = if (byCoefficient) View.GONE else View.VISIBLE
        }
        rgMode.check(
            if (appSettings.defaultOvertimeMode == AppSettings.MODE_HOURS_PER_DAY) {
                R.id.rb_hours
            } else {
                R.id.rb_coefficient
            }
        )
        btnLocate.setOnClickListener {
            locateCurrent(etLocation) { lat, lng ->
                latitude = lat
                longitude = lng
            }
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("新建项目")
            .setView(dialogView)
            .setNegativeButton("取消", null)
            .setPositiveButton("创建", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                createProject(
                    etName, etDate, etWage, etHoursPerDay, rgMode,
                    etOvertime, etOtHours, etLocation, latitude, longitude,
                    etDescription, dialog
                )
            }
        }
        dialog.show()
    }

    private fun createProject(
        etName: EditText,
        etDate: EditText,
        etWage: EditText,
        etHoursPerDay: EditText,
        rgMode: RadioGroup,
        etOvertime: EditText,
        etOtHours: EditText,
        etLocation: EditText,
        latitude: Double?,
        longitude: Double?,
        etDescription: EditText,
        dialog: AlertDialog
    ) {
        val name = etName.text.toString().trim()
        val startDate = etDate.text.toString().trim()
        if (name.isEmpty()) {
            etName.error = "请输入项目名称"
            return
        }
        if (!Regex("\\d{4}-\\d{2}-\\d{2}").matches(startDate)) {
            etDate.error = "日期格式应为 YYYY-MM-DD"
            return
        }
        val wage = etWage.text.toString().trim().toFloatOrNull() ?: 0f
        val hoursPerDay = etHoursPerDay.text.toString().trim().toFloatOrNull()?.coerceAtLeast(0.1f) ?: 8f
        val overtimeMode = if (rgMode.checkedRadioButtonId == R.id.rb_hours) "hours_per_day" else "coefficient"
        val overtime = etOvertime.text.toString().trim().toFloatOrNull() ?: 1.5f
        val otHoursPerDay = etOtHours.text.toString().trim().toFloatOrNull()?.coerceAtLeast(0.1f) ?: 8f
        val location = etLocation.text.toString().trim().ifEmpty { null }
        val description = etDescription.text.toString().trim().ifEmpty { null }

        lifecycleScope.launch {
            try {
                val response = apiService.createProject(
                    name = name,
                    startDate = startDate,
                    description = description,
                    dailyWage = wage,
                    overtimeCoef = overtime,
                    isDefault = false,
                    location = location,
                    latitude = latitude,
                    longitude = longitude,
                    hoursPerDay = hoursPerDay,
                    overtimeMode = overtimeMode,
                    overtimeHoursPerDay = otHoursPerDay
                )
                val body = response.body()
                if (response.isSuccessful && body?.isSuccess() == true) {
                    toast("项目创建成功")
                    dialog.dismiss()
                    loadProjects()
                } else {
                    val reason = body?.message ?: "创建失败（HTTP ${response.code()}）"
                    toast(reason)
                }
            } catch (e: Exception) {
                toast("创建失败：${e.message ?: "未知错误"}")
            }
        }
    }

    private fun locateCurrent(etLocation: EditText, onLocated: (Double, Double) -> Unit) {
        val context = requireContext()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            toast("请先授予定位权限")
            return
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        fun applyLocation(location: Location) {
            onLocated(location.latitude, location.longitude)
            lifecycleScope.launch {
                val name = withContext(Dispatchers.IO) {
                    runCatching {
                        @Suppress("DEPRECATION")
                        Geocoder(context, Locale.getDefault())
                            .getFromLocation(location.latitude, location.longitude, 1)
                            ?.firstOrNull()
                            ?.let { it.locality ?: it.subAdminArea ?: it.adminArea ?: it.featureName }
                    }.getOrNull()
                }
                etLocation.setText(
                    if (name.isNullOrBlank()) {
                        String.format(Locale.getDefault(), "%.6f, %.6f", location.latitude, location.longitude)
                    } else {
                        name
                    }
                )
            }
        }

        val last = runCatching {
            manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        }.getOrNull()
        if (last != null) {
            applyLocation(last)
            return
        }

        toast("正在获取定位...")
        try {
            manager.requestSingleUpdate(
                LocationManager.NETWORK_PROVIDER,
                object : LocationListener {
                    override fun onLocationChanged(location: Location) = applyLocation(location)
                    override fun onProviderDisabled(provider: String) {}
                    override fun onProviderEnabled(provider: String) {}
                    @Deprecated("Deprecated in API")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                },
                Looper.getMainLooper()
            )
        } catch (e: Exception) {
            toast("定位失败：${e.message ?: "无法定位"}")
        }
    }

    private fun ProjectItem.toEntity(): ProjectEntity = ProjectEntity(
        id = id,
        user_id = sessionManager.userId.toString(),
        name = name,
        location = location ?: "",
        latitude = latitude,
        longitude = longitude,
        description = description,
        start_date = start_date,
        status = status,
        is_default = is_default,
        daily_wage = daily_wage,
        overtime_coefficient = overtime_coefficient,
        hours_per_day = hours_per_day,
        overtime_mode = overtime_mode,
        overtime_hours_per_day = overtime_hours_per_day,
        total_days = total_days,
        total_overtime = total_overtime,
        current_month_days = stats?.current_month_days ?: 0.0,
        current_month_overtime = stats?.current_month_overtime ?: 0f,
        today_display = stats?.today_display ?: 0.0,
        today_overtime = stats?.today_overtime ?: 0f,
        yesterday_display = stats?.yesterday_display ?: 0.0,
        yesterday_overtime = stats?.yesterday_overtime ?: 0f,
        created_at = created_at ?: ""
    )

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
}