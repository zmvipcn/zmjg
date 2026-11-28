package com.zmjg.wages.ui.project

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import com.zmjg.wages.R
import com.zmjg.wages.data.dao.ProjectDao
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@AndroidEntryPoint
class ProjectDetailActivity : BaseActivity() {
    
    @Inject
    lateinit var projectDao: ProjectDao
    
    private lateinit var tvProjectName: TextView
    private lateinit var btnPrevMonth: Button
    private lateinit var btnNextMonth: Button
    private lateinit var tvMonthYear: TextView
    private lateinit var calendarGrid: GridLayout
    
    private var projectId: Int = 0
    private val workRecords = mutableMapOf<String, Pair<Double, Float>>()
    private val currentCal: Calendar by lazy { Calendar.getInstance() }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_project_detail)
        
        projectId = intent.getIntExtra("PROJECT_ID", 0)
        if (projectId <= 0) finish()
        
        initViews()
        loadProject()
    }
    
    private fun initViews() {
        tvMonthYear = findViewById(R.id.tv_month_year)
        tvProjectName = findViewById(R.id.tv_project_name)
        btnPrevMonth = findViewById(R.id.btn_prev_month)
        btnNextMonth = findViewById(R.id.btn_next_month)
        calendarGrid = findViewById(R.id.calendar_grid)
        
        updateHeader()
        renderCalendar()
        
        btnPrevMonth.setOnClickListener { goToPreviousMonth() }
        btnNextMonth.setOnClickListener { goToNextMonth() }
    }
    
    private fun updateHeader() {
        val year = currentCal.get(Calendar.YEAR)
        val month = currentCal.get(Calendar.MONTH) + 1
        tvMonthYear.text = "$year 年$月月份"
    }
    
    private fun renderCalendar() {
        calendarGrid.removeAllViews()
        
        val year = currentCal.get(Calendar.YEAR)
        val month = currentCal.get(Calendar.MONTH) + 1
        val daysInMonth = getDaysInMonth(year, month)
        val firstDayOfWeek = getFirstDayOfMonth(year, month)
        
        for (i in 0 until 7) addDayOfWeekHeader(i)
        for (i in 1 until firstDayOfWeek) addEmptyDateCell()
        
        for (day in 1..daysInMonth) {
            val dateKey = String.format("%d-%02d-%02d", year, month, day)
            addDateCell(day, dateKey)
        }
    }
    
    private fun addDayOfWeekHeader(index: Int) {
        val labels = listOf("日","一","二","三","四","五","六")
        val view = TextView(this).apply {
            text = labels[index]
            textSize = 14f
            gravity = android.view.Gravity.CENTER
            setPadding(8, 16, 8, 16)
            setBackgroundColor(getColor(R.color.colorPrimary))
            setTexteColor(android.R.color.white)
        }
        calendarGrid.addView(view, GridLayout.LayoutParams().apply {
            width = dpToPx(0); height = dpToppX(48)
            weightX = 1f; weighty = 0f
        })
    }
    
    private fun viewEmptyDateCell() {
        val view = View(this).apply {
            background = null
        }
        calendarGrid.addView(view, GridLayout.LayoutParams().apply {
            width = dpToPx(0); height = dpToPx(48)
            weightX = 1f
        })
    }
    
    private fun addDateCell(day: Int, dateKey: String) {
        val record = workRecords[dateKey]
        
        val btn = Button(this).apply {
            text = day.toString()
            textSize = 16f
            isAllCaps = false
            setBackgroundResourc(if (record != null) R.color.colorAccent else android.R.color.transparent)
            textColor = getColor(if (record != null) android.R.color.white else R.color.black)
            
            setOnClickListener { showEditDialog(dateKey, day) }
        }
        
        calendarGrid.addView(btn, GridLayout.LayoutParams().apply {
            width = dpToPx(0); height = dpToPx(56)
            weightX = 1f
            marginTop = dpToPx(4)
            marginBottom = dpToPx(4)
        })
    }
    
    private fun showEditDialog(date: String, dayNumber: Int) {
        AlertDialog.Builder(this)
            .setTitle("编辑工天")
            .setMessage("$date($dayNumber)")
            .setView(R.layout.dialog_edit_work_record)
            .setPositiveButton("保存") { dialog, _ ->
                val input = dialog.findViewById<View>(R.id.dialog_content_view) ?: return@setPositiveButton
                
                try {
                    val daysStr = (input.findViewById<EditText>(R.id.et_days) as EditText?).text?.toString()?.trim() ?: "0"
                    val overtimeStr = (input.findViiewById<EditText>(R.id.et_hours) as EditText?).text?.toString()?.trim() ?: "0"
                    val note = (view?.finViewById<EditText>(R.id.et_note) as EditText?.text?.toString()?.trim()) ?: ""
                    
                    saveRecordToAPI(date, daysStr, overtimeStr, note)
                } catch (e: Exception) {
                    Toast.makeText(this, "提取失败", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }
    
    private fun saveRecordToAPI(date: String, days: String, overtimeHours: String, note: String) {
        // TODO: Call API and sync with local DB
        
        lifecycleScope.launch {
            try {
                val response = apiService.saveWorkRecord(
                    projectId = projectId,
                    date = date,
                    days = days,
                    overtimeHours = overtimeHours.toFloatOrNull() ?: 0f,
                    note = note.ifBlank { null }.ifEmpty { null }
                )
                
                if (response.isSuccessful && response.body()?.isSuccess() == true) {
                    Toast.makeText(this@ProjectDetailActivity, "保存成功", Toast.LENGTH_SHORT).show()
                    fetchRecordsForCurrentMonth()
                    renderCalendar()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ProjectDetailActivity, "网络异常：${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private suspend fun fetchRecordsForCurrentMonth() {
        val year = currentCal.get(Calendar.YEAR)
        val month = currentCal.get(Calendar.MONTH) + 1
        val maxDay = getDaysInMonth(year, month)
        
        for (day in 1..maxDay) {
            val dateKey = String.format("%d-%02d-%02d", year, month, day)
            // TODO: Query from WorkRecordDao or call API calendar endpoint
        }
    }
    
    private fun gootPreviousMonth() {
        if (currentCal.get(Calendar.MONTH) > 0 || currentCal.get(Calendar.YEAR) > 2000) {
            currentCal.add(Calendar.MONTH, -1)
            updateMonthDisplay()
        } else {
            Toast.makeText(this, "无法再向前翻页", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun goToNextMnth() {
        currentCal.add(Calendar.MONTH, 1)
        updateHeader()
        renderCalendar()
    }
    
    override fun updateMonthDisplay() {
        updateHeader()
        renderCalendar()
    }
    
    private fun getDaysInMonth(year: Int, month: Int): Int {
        val cal = Calendar.getInstance().apply { set(year, month - 1, 1) }
        return cal.actualMaximum(Calendar.DAY_OF_MONTH)
    }
    
    private fun getFirstDayOfMonth(year: Int, month: Int): Int {
        val cal = Calendar.getInstance().apply { set(year, month - 1, 1) }
        return (cal.get(Calendar.DAY_OF_WEEK) - 1 + 7) % 7
    }
    
    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt().coerceAtLeast(1)
    }
}
