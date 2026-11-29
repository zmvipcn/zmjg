package com.zmjg.wages.ui.project

package com.zmjg.wages.ui.project

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.content.res.AppCompatResources
import androidx.lifecycle.lifecycleScope
import com.zmjg.wages.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Calendar

@AndroidEntryPoint
class ProjectDetailActivity : BaseActivity() {
    
    private lateinit var tvMonthYear: TextView
    private lateinit var btnPrevMonth: Button
    private lateinit var btnNextMonth: Button
    private lateinit var calendarGrid: GridLayout
    
    private val workRecords = mutableMapOf<String, Boolean>()
    private val currentCal = Calendar.getInstance()
    private var projectId: Int = 0
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_project_detail)
        
        projectId = intent.getIntExtra("PROJECT_ID", 0)
        if (projectId <= 0) finish()
        
        initViews()
        buildCalendar()
    }
    
    private fun initViews() {
        tvMonthYear = findViewById(R.id.tv_month_year)
        btnPrevMonth = findViewById(R.id.btn_prev_month)
        btnNextMonth = findViewById(R.id.btn_next_month)
        calendarGrid = findViewById(R.id.calendar_grid)
        
        btnPrevMonth.setOnClickListener { onPreviousMonth() }
        btnNextMonth.setOnClickListener { onNextMonth() }
    }
    
    private fun buildCalendar() {
        calendarGrid.removeAllViews()
        
        val year = currentCal.get(Calendar.YEAR)
        val month = currentCal.get(Calendar.MONTH) + 1
        
        tvMonthYear.text = "$year 年 $month 月"
        
        addHeaderCells()
        addEmptyCellsBefore(year, month)
        addDayCells(year, month)
    }
    
    private fun addHeaderCells() {
        listOf("日","一","二","三","四","五","六").forEach { label ->
            val headerText = TextView(this).apply {
                text = label
                textSize = 14f
                gravity = View.Gravity.CENTER
                setPadding(8, 16, 8, 16)
                setBackgroundColor(getColor(R.color.colorPrimary))
                setTextColor(android.graphics.Color.WHITE)
            }
            
            calendarGrid.addView(headerText, GridLayout.LayoutParams().apply {
                width = 0; height = dpToPx(48)
                weightX = 1f
            })
        }
    }
    
    private fun addEmptyCellsBefore(year: Int, month: Int) {
        val emptyCount = firstDayOfWeek(year, month) - 1
        repeat(emptyCount) {
            val emptyView = View(this)
            calendarGrid.addView(emptyView, GridLayout.LayoutParams().apply {
                width = 0; height = dpToPx(56)
                weightX = 1f
            })
        }
    }
    
    private fun addDayCells(year: Int, month: Int) {
        val totalDaysInMonth = daysInMonth(year, month)
        
        for (dayNum in 1..totalDaysInMonth) {
            val dateString = String.format("%d-%02d-%02d", year, month, dayNum)
            
            val dayButton = Button(this).apply {
                text = dayNum.toString()
                textSize = 16f
                isAllCaps = false
                
                if (workRecords[dateString] == true) {
                    background = AppCompatResources.getDrawable(this, R.color.colorAccent)
                    setTextColor(android.graphics.Color.WHITE)
                } else {
                    background = null
                }
                
                setOnClickListener { showDialog(dateString, dayNum) }
            }
            
            calendarGrid.addView(dayButton, GridLayout.LayoutParams().apply {
                width = 0; height = dpToPx(60)
                weightX = 1f
                leftMargin = dpToPx(2); rightMargin = dpToPx(2)
                topMargin = dpToPx(4); bottomMargin = dpToPx(4)
            })
        }
    }
    
    private fun showDialog(dateStr: String, dayNum: Int) {
        AlertDialog.Builder(this)
            .setTitle("编辑工天")
            .setMessage("$dateStr (${dayNum}日)")
            .setView(R.layout.dialog_edit_work_record)
            .setPositiveButton("保存") { dialogInterface, _ ->
                try {
                    val daysInput = dialogInterface.findViewById<EditText>(R.id.et_days)?.text?.toString()?.trim() ?: "0"
                    val hoursInput = dialogInterface.findViewById<EditText>(R.id.et_hours)?.text?.toString()?.trim() ?: "0"
                    val noteInput = dialogInterface.findViewById<EditText>(R.id.et_note)?.text?.toString()?.trim() ?: ""
                    
                    saveTemporarily(dateStr, daysInput, hoursInput, noteInput)
                } catch (e: Exception) {
                    Toast.makeText(this, "提取失败", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("取消") { _, _ -> }
            .show()
    }
    
    private fun saveTemporarily(dateKey: String, days: String, hours: String, notes: String) {
        workRecords[dateKey] = true
        buildCalendar()
        Toast.makeText(this, "记录已保存（临时）", Toast.LENGTH_SHORT).show()
        
        // TODO: Save to Room DB and/or call API here
        lifecycleScope.launch {
            // Call apiService.saveWorkRecord(...)?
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
        buildCalendar()
    }
    
    private fun onNextMonth() {
        currentCal.set(Calendar.MONTH, currentCal.get(Calendar.MONTH) + 1)
        if (currentCal.get(Calendar.MONTH) == 0) {
            currentCal.set(Calendar.YEAR, currentCal.get(Calendar.YEAR) + 1)
        }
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
    
    private fun dpToPx(dpValue: Int): Int {
        val density = resources.displayMetrics.density
        return (dpValue * density).toInt().coerceAtLeast(1)
    }
}
