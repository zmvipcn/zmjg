package com.zmjg.wages.ui.project

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import com.zmjg.wages.R
import dagger.hilt.android.AndroidEntryPoint
import java.util.Calendar

@AndroidEntryPoint
class ProjectDetailActivity : BaseActivity() {
    
    private lateinit var tvMonthYear: TextView
    private lateinit var btnPrevMonth: Button
    private lateinit var btnNextMonth: Button
    private lateinit var calendarGrid: GridLayout
    
    private val workRecords = mutableMapOf<String, Boolean>()
    private val calendar = Calendar.getInstance()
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
        
        btnPrevMonth.setOnClickListener { goToPreviousMonth() }
        btnNextMonth.setOnClickListener { goToNextMonth() }
    }
    
    private fun buildCalendar() {
        calendarGrid.removeAllViews()
        
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        
        tvMonthYear.text = "$year 年$月"
        
        addWeekdayHeaders()
        addEmptyDaysForFirstOfMonth(year, month)
        addDaysForMonth(year, mont)
    }