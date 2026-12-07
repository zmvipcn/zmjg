package com.zmjg.wages.ui.project

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.zmjg.wages.R
import com.zmjg.wages.data.dao.ProjectDao
import com.zmjg.wages.data.dao.WorkRecordDao
import com.zmjg.wages.data.model.WorkRecordEntity
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.network.model.RecordItem
import com.zmjg.wages.util.DatePickerHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class ProjectDetailActivity : AppCompatActivity() {

    @Inject
    lateinit var apiService: ApiService

    @Inject
    lateinit var workRecordDao: WorkRecordDao

    @Inject
    lateinit var projectDao: ProjectDao

    private lateinit var tvTitle: TextView
    private lateinit var tvStatStart: TextView
    private lateinit var tvStatStatus: TextView
    private lateinit var tvStatDays: TextView
    private lateinit var tvStatOt: TextView
    private lateinit var tvStatParams: TextView
    private lateinit var tvStatWage: TextView
    private lateinit var tvMonthWork: TextView
    private lateinit var tvMonthWage: TextView
    private lateinit var tvStatBasic: TextView
    private lateinit var tvStatOtwage: TextView
    private lateinit var tvStatTotal: TextView
    private lateinit var tvMonthYear: TextView
    private lateinit var btnPrevMonth: Button
    private lateinit var btnNextMonth: Button
    private lateinit var btnBack: Button
    private lateinit var btnMenu: Button
    private lateinit var calendarGrid: GridLayout

    private val records = mutableMapOf<String, RecordItem>()
    private val currentCal = Calendar.getInstance()

    private var projectId: Int = 0
    private var projectName: String = "项目详情"
    private var projectStartDate: String = ""
    private var dailyWage: Float = 0f
    private var overtimeCoef: Float = 1.5f
    private var hoursPerDay: Float = 8f
    private var overtimeMode: String = "coefficient"
    private var overtimeHoursPerDay: Float = 8f
    private var location: String = ""
    private var totalDays: Float = 0f
    private var totalOvertime: Float = 0f
    private var status: Int = 1
    private var isDefault: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_project_detail)

        projectId = intent.getIntExtra("PROJECT_ID", 0)
        if (projectId <= 0) {
            finish()
            return
        }
        projectName = intent.getStringExtra("PROJECT_NAME") ?: "项目详情"
        projectStartDate = intent.getStringExtra("START_DATE") ?: ""
        dailyWage = intent.getFloatExtra("DAILY_WAGE", 0f)
        overtimeCoef = intent.getFloatExtra("OVERTIME_COEF", 1.5f)
        hoursPerDay = intent.getFloatExtra("HOURS_PER_DAY", 8f)
        overtimeMode = intent.getStringExtra("OVERTIME_MODE") ?: "coefficient"
        overtimeHoursPerDay = intent.getFloatExtra("OVERTIME_HOURS_PER_DAY", 8f)
        location = intent.getStringExtra("LOCATION") ?: ""
        totalDays = intent.getFloatExtra("TOTAL_DAYS", 0f)
        totalOvertime = intent.getFloatExtra("TOTAL_OT", 0f)
        status = intent.getIntExtra("STATUS", 1)
        isDefault = intent.getBooleanExtra("IS_DEFAULT", false)

        initViews()
        renderSummary()
        buildCalendar()
        loadDetail()
    }

    private fun initViews() {
        tvTitle = findViewById(R.id.tv_title)
        tvStatStart = findViewById(R.id.tv_stat_start)
        tvStatStatus = findViewById(R.id.tv_stat_status)
        tvStatDays = findViewById(R.id.tv_stat_days)
        tvStatOt = findViewById(R.id.tv_stat_ot)
        tvStatParams = findViewById(R.id.tv_stat_params)
        tvStatWage = findViewById(R.id.tv_stat_wage)
        tvMonthWork = findViewById(R.id.tv_month_work)
        tvMonthWage = findViewById(R.id.tv_month_wage)
        tvStatBasic = findViewById(R.id.tv_stat_basic)
        tvStatOtwage = findViewById(R.id.tv_stat_otwage)
        tvStatTotal = findViewById(R.id.tv_stat_total)
        tvMonthYear = findViewById(R.id.tv_month_year)
        btnPrevMonth = findViewById(R.id.btn_prev_month)
        btnNextMonth = findViewById(R.id.btn_next_month)
        btnBack = findViewById(R.id.btn_back)
        btnMenu = findViewById(R.id.btn_menu)
        calendarGrid = findViewById(R.id.calendar_grid)

        btnBack.setOnClickListener { finish() }
        btnPrevMonth.setOnClickListener { onPreviousMonth() }
        btnNextMonth.setOnClickListener { onNextMonth() }
        btnMenu.setOnClickListener { showMenu() }
    }

    private fun hourlyWage(): Double = if (overtimeMode == "hours_per_day") {
        dailyWage.toDouble() / overtimeHoursPerDay.coerceAtLeast(0.1f)
    } else {
        dailyWage.toDouble() / hoursPerDay.coerceAtLeast(0.1f) * overtimeCoef
    }

    private fun renderSummary() {
        tvTitle.text = projectName
        tvStatStart.text = "起始日期：${projectStartDate.ifBlank { "未设置" }}"
        val statusText = if (status == 1) "进行中" else "已结束"
        val locationText = if (location.isBlank()) " · 地点未设置" else " · $location"
        tvStatStatus.text = "状态：$statusText" + (if (isDefault) "（默认项目）" else "") + locationText
        tvStatDays.text = "总工天：${formatDays(totalDays.toDouble())} 天"
        tvStatOt.text = "总加班：${formatHours(totalOvertime)} 小时"

        val modeText = if (overtimeMode == "hours_per_day") {
            "加班 ${formatHours(overtimeHoursPerDay)} 小时 = 1 个工"
        } else {
            "加班系数 ×${formatDays(overtimeCoef.toDouble())}"
        }
        val hourly = hourlyWage()
        tvStatParams.text = "参数：每工 ${formatHours(hoursPerDay)} 小时 · $modeText"
        tvStatWage.text = "日工资：¥${formatMoney(dailyWage.toDouble())} · 加班时薪：¥${formatMoney(hourly)}"

        val basicWage = totalDays.toDouble() * dailyWage
        val overtimeWage = totalOvertime.toDouble() * hourly
        tvStatBasic.text = "基本工资：¥${formatMoney(basicWage)}"
        tvStatOtwage.text = "加班工资：¥${formatMoney(overtimeWage)}"
        tvStatTotal.text = "合计工资：¥${formatMoney(basicWage + overtimeWage)}"
    }

    private fun renderMonthStats() {
        var days = 0.0
        var overtime = 0f
        records.values.forEach {
            days += it.work_days
            overtime += it.overtime_hours
        }
        val basic = days * dailyWage
        val otWage = overtime * hourlyWage()
        tvMonthWork.text = "当月上班 ${formatDays(days)} 天　加班 ${formatHours(overtime)} 小时"
        tvMonthWage.text = "基本 ¥${formatMoney(basic)} + 加班 ¥${formatMoney(otWage)} = ¥${formatMoney(basic + otWage)}"
    }

    private fun loadDetail() {
        val year = currentCal.get(Calendar.YEAR).toString()
        val month = (currentCal.get(Calendar.MONTH) + 1).toString()
        lifecycleScope.launch {
            loadLocalProject()
            loadLocalRecords(year, month)
            try {
                val response = apiService.getProjectDetail(projectId, year, month)
                val body = response.body()
                if (response.isSuccessful && body?.isSuccess() == true && body.data != null) {
                    val data = body.data
                    projectName = data.project.name
                    projectStartDate = data.project.start_date
                    dailyWage = data.project.daily_wage
                    overtimeCoef = data.project.overtime_coefficient
                    hoursPerDay = data.project.hours_per_day
                    overtimeMode = data.project.overtime_mode
                    overtimeHoursPerDay = data.project.overtime_hours_per_day
                    location = data.project.location ?: ""
                    totalDays = data.project.total_days
                    totalOvertime = data.project.total_overtime
                    status = data.project.status
                    isDefault = data.project.is_default
                    records.clear()
                    records.putAll(data.calendar.records)
                    cacheProject()
                    cacheRecords(data.calendar.records)
                    renderSummary()
                    buildCalendar()
                }
            } catch (_: Exception) {
                // 离线：已展示本地数据
            }
        }
    }

    private suspend fun loadLocalProject() {
        val entity = runCatching { projectDao.getById(projectId) }.getOrNull() ?: return
        projectName = entity.name
        projectStartDate = entity.start_date
        location = entity.location
        dailyWage = entity.daily_wage
        overtimeCoef = entity.overtime_coefficient
        hoursPerDay = entity.hours_per_day
        overtimeMode = entity.overtime_mode
        overtimeHoursPerDay = entity.overtime_hours_per_day
        totalDays = entity.total_days
        totalOvertime = entity.total_overtime
        status = entity.status
        isDefault = entity.is_default
        renderSummary()
    }

    private suspend fun cacheProject() {
        runCatching {
            val existing = projectDao.getById(projectId) ?: return
            projectDao.insert(
                existing.copy(
                    name = projectName,
                    start_date = projectStartDate,
                    location = location,
                    daily_wage = dailyWage,
                    overtime_coefficient = overtimeCoef,
                    hours_per_day = hoursPerDay,
                    overtime_mode = overtimeMode,
                    overtime_hours_per_day = overtimeHoursPerDay,
                    status = status,
                    is_default = isDefault,
                    total_days = totalDays,
                    total_overtime = totalOvertime
                )
            )
        }
    }

    private suspend fun cacheRecords(remote: Map<String, RecordItem>) {
        runCatching {
            remote.forEach { (date, item) ->
                if (item.work_days <= 0.0 && item.overtime_hours <= 0f) return@forEach
                val existing = workRecordDao.getByProjectAndDate(projectId, date)
                if (existing != null && !existing.synced) return@forEach
                workRecordDao.insert(
                    WorkRecordEntity(
                        project_id = projectId,
                        record_date = date,
                        work_days = item.work_days,
                        overtime_hours = item.overtime_hours,
                        note = item.note,
                        synced = true
                    )
                )
            }
        }
    }

    private suspend fun loadLocalRecords(year: String, month: String) {
        val monthNum = month.toIntOrNull() ?: (currentCal.get(Calendar.MONTH) + 1)
        val start = String.format(Locale.getDefault(), "%s-%02d-01", year, monthNum)
        val daysInMonth = daysInMonth(year.toIntOrNull() ?: currentCal.get(Calendar.YEAR), monthNum)
        val end = String.format(Locale.getDefault(), "%s-%02d-%02d", year, monthNum, daysInMonth)
        val local = workRecordDao.getByProjectAndDateRange(projectId, start, end).first()
        records.clear()
        local.forEach { entity ->
            records[entity.record_date] = RecordItem(
                id = null,
                work_days = entity.work_days,
                overtime_hours = entity.overtime_hours,
                note = entity.note,
                created_at = null,
                synced = entity.synced
            )
        }
        val all = runCatching { workRecordDao.getAllByProject(projectId) }
            .getOrDefault(emptyList())
        if (all.isNotEmpty()) {
            totalDays = all.sumOf { it.work_days.toDouble() }.toFloat()
            totalOvertime = all.sumOf { it.overtime_hours.toDouble() }.toFloat()
            renderSummary()
        }
        buildCalendar()
    }

    private fun buildCalendar() {
        calendarGrid.removeAllViews()

        val year = currentCal.get(Calendar.YEAR)
        val month = currentCal.get(Calendar.MONTH) + 1

        tvMonthYear.text = "$year 年 $month 月"

        addHeaderCells()
        addEmptyCellsBefore(year, month)
        addDayCells(year, month)
        renderMonthStats()
    }

    private fun addHeaderCells() {
        listOf("日", "一", "二", "三", "四", "五", "六").forEach { label ->
            val headerText = TextView(this).apply {
                text = label
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(4, 10, 4, 10)
                setBackgroundColor(getColor(R.color.colorPrimary))
                setTextColor(android.graphics.Color.WHITE)
            }
            calendarGrid.addView(headerText, GridLayout.LayoutParams().apply {
                width = 0
                height = dpToPx(40)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f)
            })
        }
    }

    private fun addEmptyCellsBefore(year: Int, month: Int) {
        val emptyCount = firstDayOfWeek(year, month) - 1
        repeat(emptyCount) {
            val emptyView = View(this)
            calendarGrid.addView(emptyView, GridLayout.LayoutParams().apply {
                width = 0
                height = dpToPx(54)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f)
            })
        }
    }

    private fun addDayCells(year: Int, month: Int) {
        val totalDaysInMonth = daysInMonth(year, month)
        val todayString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        for (dayNum in 1..totalDaysInMonth) {
            val dateString = String.format(Locale.getDefault(), "%d-%02d-%02d", year, month, dayNum)
            val record = records[dateString]
            val hasRecord = record != null && (record.work_days > 0.0 || record.overtime_hours > 0f)
            val isToday = dateString == todayString
            val isFuture = dateString > todayString

            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(0, dpToPx(4), 0, dpToPx(4))
                isClickable = !isFuture
                alpha = if (isFuture) 0.35f else 1f
                setBackgroundColor(
                    if (hasRecord) getColor(R.color.colorAccent) else android.graphics.Color.TRANSPARENT
                )
                if (!isFuture) {
                    setOnClickListener { showDialog(dateString, dayNum, record) }
                }
            }

            val textColor = when {
                hasRecord -> android.graphics.Color.WHITE
                isFuture -> android.graphics.Color.GRAY
                isToday -> getColor(R.color.colorPrimary)
                else -> android.graphics.Color.DKGRAY
            }
            val dayText = TextView(this).apply {
                text = if (isToday) "今日" else dayNum.toString()
                textSize = if (isToday) 12f else 13f
                gravity = Gravity.CENTER
                setTextColor(textColor)
                if (isToday) setTypeface(null, android.graphics.Typeface.BOLD)
            }
            cell.addView(dayText)

            val infoText = TextView(this).apply {
                text = if (isFuture) "" else recordInfo(record)
                textSize = 9f
                gravity = Gravity.CENTER
                setTextColor(textColor)
                maxLines = 1
            }
            cell.addView(infoText)

            calendarGrid.addView(cell, GridLayout.LayoutParams().apply {
                width = 0
                height = dpToPx(58)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f)
                leftMargin = dpToPx(2)
                rightMargin = dpToPx(2)
                topMargin = dpToPx(4)
                bottomMargin = dpToPx(4)
            })
        }
    }

    private fun showDialog(dateStr: String, dayNum: Int, record: RecordItem?) {
        val todayString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        if (dateStr > todayString) {
            toast("未来日期不可记工")
            return
        }
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_work_record, null)
        val etDays = dialogView.findViewById<EditText>(R.id.et_days)
        val etHours = dialogView.findViewById<EditText>(R.id.et_hours)
        val etNote = dialogView.findViewById<EditText>(R.id.et_note)
        val btnHalfDay = dialogView.findViewById<Button>(R.id.btn_fill_half_day)
        val btnOneDay = dialogView.findViewById<Button>(R.id.btn_fill_one_day)
        val btnHalfHour = dialogView.findViewById<Button>(R.id.btn_fill_half_hour)
        val btnOneHour = dialogView.findViewById<Button>(R.id.btn_fill_one_hour)
        val btnTwoHour = dialogView.findViewById<Button>(R.id.btn_fill_two_hour)
        val btnHoursUp = dialogView.findViewById<Button>(R.id.btn_hours_up)
        val btnHoursDown = dialogView.findViewById<Button>(R.id.btn_hours_down)
        val btnQuickOneDay = dialogView.findViewById<Button>(R.id.btn_quick_one_day)
        val btnQuickPrev = dialogView.findViewById<Button>(R.id.btn_quick_prev)
        val btnCancel = dialogView.findViewById<Button>(R.id.btn_dialog_cancel)
        val btnConfirm = dialogView.findViewById<Button>(R.id.btn_dialog_confirm)

        etDays.setText(if (record == null) "1" else formatDays(record.work_days))
        etHours.setText(if (record == null || record.overtime_hours <= 0f) "0" else formatHours(record.overtime_hours))
        etNote.setText(record?.note ?: "")

        btnHalfDay.setOnClickListener { etDays.setText("0.5") }
        btnOneDay.setOnClickListener { etDays.setText("1") }
        btnHalfHour.setOnClickListener { etHours.setText("0.5") }
        btnOneHour.setOnClickListener { etHours.setText("1") }
        btnTwoHour.setOnClickListener { etHours.setText("2") }
        btnHoursUp.setOnClickListener { adjustHours(etHours, 0.5f) }
        btnHoursDown.setOnClickListener { adjustHours(etHours, -0.5f) }

        val prevRecord = previousDate(dateStr)?.let { records[it] }
        if (prevRecord != null) {
            btnQuickPrev.text = "记${prevShortLabel(prevRecord)}"
            btnQuickPrev.isEnabled = true
        } else {
            btnQuickPrev.text = "记前日"
            btnQuickPrev.isEnabled = false
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("编辑工天")
            .setMessage("$dateStr (${dayNum}日)")
            .setView(dialogView)
            .setCancelable(true)
            .create()

        btnQuickOneDay.setOnClickListener {
            saveRecord(dateStr, "1", 1.0, 0f, "")
            dialog.dismiss()
        }
        btnQuickPrev.setOnClickListener {
            if (prevRecord != null) {
                saveRecord(
                    dateStr,
                    formatDays(prevRecord.work_days),
                    prevRecord.work_days,
                    prevRecord.overtime_hours,
                    prevRecord.note ?: ""
                )
                dialog.dismiss()
            }
        }
        btnCancel.setOnClickListener { dialog.dismiss() }
        btnConfirm.setOnClickListener {
            val daysText = etDays.text?.toString()?.trim().orEmpty().ifEmpty { "0" }
            val hours = etHours.text?.toString()?.trim()?.toFloatOrNull() ?: 0f
            val days = daysText.toDoubleOrNull() ?: 0.0
            val note = etNote.text?.toString()?.trim().orEmpty()
            saveRecord(dateStr, daysText, days, hours, note)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun adjustHours(etHours: EditText, delta: Float) {
        val current = etHours.text?.toString()?.trim()?.toFloatOrNull() ?: 0f
        val next = (current + delta).coerceAtLeast(0f)
        etHours.setText(if (next <= 0f) "0" else formatHours(next))
    }

    private fun previousDate(dateStr: String): String? = try {
        java.time.LocalDate.parse(dateStr).minusDays(1).toString()
    } catch (_: Exception) {
        null
    }

    private fun prevShortLabel(record: RecordItem): String {
        val parts = mutableListOf<String>()
        if (record.work_days > 0.0) parts.add("${formatDays(record.work_days)}天")
        if (record.overtime_hours > 0f) parts.add("${formatHours(record.overtime_hours)}h")
        return if (parts.isEmpty()) "前日" else parts.joinToString("+")
    }

    private fun saveRecord(dateStr: String, daysText: String, days: Double, hours: Float, note: String) {
        lifecycleScope.launch {
            try {
                val response = apiService.saveWorkRecord(projectId, dateStr, daysText, hours, note)
                val body = response.body()
                if (response.isSuccessful && body?.isSuccess() == true) {
                    toast("记录已保存")
                    loadDetail()
                } else {
                    saveLocal(dateStr, days, hours, note)
                    toast(body?.message ?: "已离线保存，联网后同步")
                }
            } catch (e: Exception) {
                saveLocal(dateStr, days, hours, note)
                toast("已离线保存，联网后同步")
            }
        }
    }

    private suspend fun saveLocal(dateStr: String, days: Double, hours: Float, note: String) {
        workRecordDao.insert(
            WorkRecordEntity(
                project_id = projectId,
                record_date = dateStr,
                work_days = days,
                overtime_hours = hours,
                note = note,
                synced = false
            )
        )
        records[dateStr] = RecordItem(
            id = null,
            work_days = days,
            overtime_hours = hours,
            note = note,
            created_at = null,
            synced = false
        )
        buildCalendar()
    }

    private fun showMenu() {
        val popup = PopupMenu(this, btnMenu)
        if (!isDefault && status == 1) {
            popup.menu.add(0, 1, 0, "设为默认项目")
        }
        popup.menu.add(0, 2, 0, "结束项目")
        popup.menu.add(0, 3, 0, "编辑项目参数")
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> {
                    setDefaultProject()
                    true
                }
                2 -> {
                    confirmEndProject()
                    true
                }
                3 -> {
                    showEditDialog()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun showEditDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_create_project, null)
        val etName = dialogView.findViewById<EditText>(R.id.et_project_name)
        val etDate = dialogView.findViewById<EditText>(R.id.et_start_date)
        val etWage = dialogView.findViewById<EditText>(R.id.et_daily_wage)
        val etHoursPerDay = dialogView.findViewById<EditText>(R.id.et_hours_per_day)
        val rgMode = dialogView.findViewById<RadioGroup>(R.id.rg_overtime_mode)
        val etOvertime = dialogView.findViewById<EditText>(R.id.et_overtime)
        val etOtHours = dialogView.findViewById<EditText>(R.id.et_ot_hours_per_day)
        val etLocation = dialogView.findViewById<EditText>(R.id.et_location)
        val etDescription = dialogView.findViewById<EditText>(R.id.et_description)
        dialogView.findViewById<View>(R.id.btn_locate).visibility = View.GONE

        etName.setText(projectName)
        etDate.setText(projectStartDate)
        DatePickerHelper.bind(etDate)
        etWage.setText(if (dailyWage > 0) formatDays(dailyWage.toDouble()) else "")
        etHoursPerDay.setText(formatDays(hoursPerDay.toDouble()))
        etOvertime.setText(formatDays(overtimeCoef.toDouble()))
        etOtHours.setText(formatDays(overtimeHoursPerDay.toDouble()))
        etLocation.setText(location)
        if (overtimeMode == "hours_per_day") {
            rgMode.check(R.id.rb_hours)
        } else {
            rgMode.check(R.id.rb_coefficient)
        }
        etOvertime.visibility = if (overtimeMode == "hours_per_day") View.GONE else View.VISIBLE
        etOtHours.visibility = if (overtimeMode == "hours_per_day") View.VISIBLE else View.GONE
        rgMode.setOnCheckedChangeListener { _, checkedId ->
            val byCoef = checkedId == R.id.rb_coefficient
            etOvertime.visibility = if (byCoef) View.VISIBLE else View.GONE
            etOtHours.visibility = if (byCoef) View.GONE else View.VISIBLE
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("编辑项目参数")
            .setView(dialogView)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = etName.text.toString().trim()
                if (name.isEmpty()) {
                    etName.error = "请输入项目名称"
                    return@setOnClickListener
                }
                val startDate = etDate.text.toString().trim()
                if (!Regex("\\d{4}-\\d{2}-\\d{2}").matches(startDate)) {
                    etDate.error = "日期格式应为 YYYY-MM-DD"
                    return@setOnClickListener
                }
                val wage = etWage.text.toString().trim().toFloatOrNull() ?: 0f
                val newHours = etHoursPerDay.text.toString().trim().toFloatOrNull()?.coerceAtLeast(0.1f) ?: 8f
                val newMode = if (rgMode.checkedRadioButtonId == R.id.rb_hours) "hours_per_day" else "coefficient"
                val newCoef = etOvertime.text.toString().trim().toFloatOrNull() ?: 1.5f
                val newOtHours = etOtHours.text.toString().trim().toFloatOrNull()?.coerceAtLeast(0.1f) ?: 8f
                val newLocation = etLocation.text.toString().trim()
                val desc = etDescription.text.toString().trim()
                saveProjectParams(
                    dialog, name, startDate, wage, newHours, newMode, newCoef, newOtHours, newLocation, desc
                )
            }
        }
        dialog.show()
    }

    private fun saveProjectParams(
        dialog: AlertDialog,
        name: String,
        startDate: String,
        wage: Float,
        newHours: Float,
        newMode: String,
        newCoef: Float,
        newOtHours: Float,
        newLocation: String,
        description: String
    ) {
        lifecycleScope.launch {
            try {
                val response = apiService.updateProject(
                    projectId = projectId,
                    name = name,
                    startDate = startDate,
                    description = description,
                    dailyWage = wage,
                    overtimeCoef = newCoef,
                    location = newLocation,
                    latitude = null,
                    longitude = null,
                    hoursPerDay = newHours,
                    overtimeMode = newMode,
                    overtimeHoursPerDay = newOtHours
                )
                val body = response.body()
                if (response.isSuccessful && body?.isSuccess() == true) {
                    projectName = name
                    projectStartDate = startDate
                    dailyWage = wage
                    hoursPerDay = newHours
                    overtimeMode = newMode
                    overtimeCoef = newCoef
                    overtimeHoursPerDay = newOtHours
                    location = newLocation
                    cacheProject()
                    renderSummary()
                    buildCalendar()
                    dialog.dismiss()
                    toast("项目参数已更新")
                } else {
                    toast(body?.message ?: "保存失败")
                }
            } catch (e: Exception) {
                toast("网络错误：${e.message ?: "保存失败"}")
            }
        }
    }

    private fun setDefaultProject() {
        lifecycleScope.launch {
            try {
                val response = apiService.setAsDefault(projectId)
                val body = response.body()
                if (response.isSuccessful && body?.isSuccess() == true) {
                    isDefault = true
                    renderSummary()
                    toast("已设为默认项目")
                } else {
                    toast(body?.message ?: "设置失败")
                }
            } catch (e: Exception) {
                toast("网络错误：${e.message ?: "设置失败"}")
            }
        }
    }

    private fun confirmEndProject() {
        if (status != 1) {
            toast("项目已结束")
            return
        }
        AlertDialog.Builder(this)
            .setTitle("结束项目")
            .setMessage("结束后该项目将移入历史项目，确定继续吗？")
            .setPositiveButton("确定") { _, _ -> endProject() }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun endProject() {
        lifecycleScope.launch {
            try {
                val response = apiService.endProject(projectId)
                val body = response.body()
                if (response.isSuccessful && body?.isSuccess() == true) {
                    toast("项目已结束")
                    finish()
                } else {
                    toast(body?.message ?: "结束项目失败")
                }
            } catch (e: Exception) {
                toast("网络错误：${e.message ?: "无法结束项目"}")
            }
        }
    }

    private fun onPreviousMonth() {
        val currentMonth = currentCal.get(Calendar.MONTH)
        val currentYear = currentCal.get(Calendar.YEAR)

        if (currentMonth > 0) {
            currentCal.set(Calendar.MONTH, currentMonth - 1)
        } else {
            currentCal.set(Calendar.YEAR, currentYear - 1)
            currentCal.set(Calendar.MONTH, 11)
        }
        loadDetail()
        buildCalendar()
    }

    private fun onNextMonth() {
        currentCal.set(Calendar.MONTH, currentCal.get(Calendar.MONTH) + 1)
        if (currentCal.get(Calendar.MONTH) == 0) {
            currentCal.set(Calendar.YEAR, currentCal.get(Calendar.YEAR) + 1)
        }
        loadDetail()
        buildCalendar()
    }

    private fun firstDayOfWeek(year: Int, month: Int): Int {
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, 1)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return ((dow - 1) % 7) + 1
    }

    private fun daysInMonth(year: Int, month: Int): Int {
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    private fun recordInfo(record: RecordItem?): String {
        if (record == null) return ""
        val parts = mutableListOf<String>()
        if (record.work_days > 0.0) parts.add("${formatDays(record.work_days)}天")
        if (record.overtime_hours > 0f) parts.add("${formatHours(record.overtime_hours)}h")
        return parts.joinToString("·")
    }

    private fun formatDays(days: Double): String = when {
        days == 0.0 -> "0"
        days % 1.0 == 0.0 -> days.toInt().toString()
        else -> String.format(Locale.getDefault(), "%.1f", days)
    }

    private fun formatHours(hours: Float): String = String.format(Locale.getDefault(), "%.1f", hours)

    private fun formatMoney(amount: Double): String = String.format(Locale.getDefault(), "%.2f", amount)

    private fun dpToPx(dpValue: Int): Int {
        val density = resources.displayMetrics.density
        return (dpValue * density).toInt().coerceAtLeast(1)
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}