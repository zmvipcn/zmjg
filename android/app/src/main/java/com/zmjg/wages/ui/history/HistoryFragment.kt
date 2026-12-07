package com.zmjg.wages.ui.history

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.zmjg.wages.R
import com.zmjg.wages.data.dao.ProjectDao
import com.zmjg.wages.data.manager.SessionManager
import com.zmjg.wages.data.model.ProjectEntity
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.network.model.ProjectItem
import com.zmjg.wages.ui.home.ProjectAdapter
import com.zmjg.wages.ui.project.ProjectDetailActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class HistoryFragment : Fragment() {

    @Inject
    lateinit var apiService: ApiService

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var projectDao: ProjectDao

    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var adapter: ProjectAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_history, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        swipeRefresh = view.findViewById(R.id.swipe_refresh_history)
        recyclerView = view.findViewById(R.id.recycler_history)
        tvEmpty = view.findViewById(R.id.tv_empty_history)

        adapter = ProjectAdapter(
            onItemClick = { project ->
                val intent = Intent(requireContext(), ProjectDetailActivity::class.java).apply {
                    putExtra("PROJECT_ID", project.id)
                    putExtra("PROJECT_NAME", project.name)
                    putExtra("START_DATE", project.start_date)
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
            },
            onQuickAction = { _, _ -> }
        )
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = adapter

        swipeRefresh.setOnRefreshListener { loadHistory(userTriggered = true) }
        loadLocalHistory()
        loadHistory()
    }

    private fun loadLocalHistory() {
        val userId = sessionManager.userId.toString()
        lifecycleScope.launch {
            val local = runCatching { projectDao.getHistoryList(userId) }.getOrNull()
            if (!local.isNullOrEmpty() && adapter.currentList.isEmpty()) {
                adapter.submitList(local) {
                    tvEmpty.visibility = View.GONE
                }
            }
        }
    }

    private fun loadHistory(userTriggered: Boolean = false) {
        val userId = sessionManager.userId.toString()
        lifecycleScope.launch {
            if (userTriggered) swipeRefresh.isRefreshing = true
            try {
                val response = apiService.getHistoryProjects()
                val body = response.body()
                if (response.isSuccessful && body?.isSuccess() == true) {
                    val list = body.data?.projects?.map { it.toEntity() } ?: emptyList()
                    runCatching {
                        projectDao.deleteHistoryByUser(userId)
                        projectDao.insertAll(list)
                    }
                    adapter.submitList(list) {
                        tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                    }
                } else {
                    if (userTriggered) {
                        Toast.makeText(requireContext(), body?.message ?: "加载历史失败", Toast.LENGTH_SHORT).show()
                    }
                    tvEmpty.visibility = if (adapter.currentList.isEmpty()) View.VISIBLE else View.GONE
                }
            } catch (e: Exception) {
                if (userTriggered) {
                    Toast.makeText(requireContext(), "网络错误：${e.message ?: "未知错误"}", Toast.LENGTH_SHORT).show()
                }
                tvEmpty.visibility = if (adapter.currentList.isEmpty()) View.VISIBLE else View.GONE
            } finally {
                swipeRefresh.isRefreshing = false
            }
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
}