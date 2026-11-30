package com.zmjg.wages.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.zmjg.wages.R
import com.zmjg.wages.data.manager.SessionManager
import com.zmjg.wages.data.model.ProjectEntity
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.network.model.ProjectItem
import com.zmjg.wages.ui.project.ProjectDetailActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class HomeFragment : Fragment() {

    @Inject
    lateinit var apiService: ApiService

    @Inject
    lateinit var sessionManager: SessionManager

    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var recyclerView: RecyclerView
    private lateinit var layoutEmpty: View
    private lateinit var fabCreate: FloatingActionButton
    private lateinit var btnCreateProject: Button

    private lateinit var adapter: ProjectAdapter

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
        setupRecyclerView()

        swipeRefresh.setOnRefreshListener { loadProjects() }
        fabCreate.setOnClickListener { showCreateDialog() }
        btnCreateProject.setOnClickListener { showCreateDialog() }

        loadProjects()
    }

    override fun onResume() {
        super.onResume()
        if (isAdded) loadProjects()
    }

    private fun initViews(view: View) {
        swipeRefresh = view.findViewById(R.id.swipe_refresh)
        recyclerView = view.findViewById(R.id.recycler_projects)
        layoutEmpty = view.findViewById(R.id.layout_empty)
        fabCreate = view.findViewById(R.id.fab_create)
        btnCreateProject = view.findViewById(R.id.btn_create_project)
    }

    private fun setupRecyclerView() {
        adapter = ProjectAdapter { project ->
            val intent = Intent(requireContext(), ProjectDetailActivity::class.java).apply {
                putExtra("PROJECT_ID", project.id)
            }
            startActivity(intent)
        }
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = adapter
    }

    private fun loadProjects() {
        lifecycleScope.launch {
            swipeRefresh.isRefreshing = true
            try {
                val response = apiService.getCurrentProjects()
                val body = response.body()
                if (response.isSuccessful && body?.isSuccess() == true) {
                    val list = body.data?.projects?.map { it.toEntity() } ?: emptyList()
                    adapter.submitList(list) {
                        updateEmptyState(list.isEmpty())
                    }
                } else {
                    toast(body?.message ?: "加载项目失败")
                    updateEmptyState(adapter.currentList.isEmpty())
                }
            } catch (e: Exception) {
                toast("网络错误：${e.message ?: "未知错误"}")
                updateEmptyState(adapter.currentList.isEmpty())
            } finally {
                swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun updateEmptyState(empty: Boolean) {
        layoutEmpty.visibility = if (empty) View.VISIBLE else View.GONE
    }

    private fun showCreateDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_create_project, null)
        val etName = dialogView.findViewById<EditText>(R.id.et_project_name)
        val etDate = dialogView.findViewById<EditText>(R.id.et_start_date)
        val etWage = dialogView.findViewById<EditText>(R.id.et_daily_wage)
        val etOvertime = dialogView.findViewById<EditText>(R.id.et_overtime)
        val etDescription = dialogView.findViewById<EditText>(R.id.et_description)

        etDate.setText(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
        etOvertime.setText("1.5")

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("新建项目")
            .setView(dialogView)
            .setNegativeButton("取消", null)
            .setPositiveButton("创建", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                createProject(etName, etDate, etWage, etOvertime, etDescription, dialog)
            }
        }
        dialog.show()
    }

    private fun createProject(
        etName: EditText,
        etDate: EditText,
        etWage: EditText,
        etOvertime: EditText,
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
        val overtime = etOvertime.text.toString().trim().toFloatOrNull() ?: 1.5f
        val description = etDescription.text.toString().trim().ifEmpty { null }

        lifecycleScope.launch {
            try {
                val response = apiService.createProject(
                    name = name,
                    startDate = startDate,
                    description = description,
                    dailyWage = wage,
                    overtimeCoef = overtime,
                    isDefault = false
                )
                val body = response.body()
                if (response.isSuccessful && body?.isSuccess() == true) {
                    toast("项目创建成功")
                    dialog.dismiss()
                    loadProjects()
                } else {
                    toast(body?.message ?: "创建失败")
                }
            } catch (e: Exception) {
                toast("创建失败：${e.message ?: "未知错误"}")
            }
        }
    }

    private fun ProjectItem.toEntity(): ProjectEntity = ProjectEntity(
        id = id,
        user_id = sessionManager.userId.toString(),
        name = name,
        description = description,
        start_date = start_date,
        status = status,
        is_default = is_default,
        daily_wage = daily_wage,
        overtime_coefficient = overtime_coefficient,
        total_days = total_days,
        total_overtime = total_overtime,
        current_month_days = stats?.current_month_days ?: 0.0,
        current_month_overtime = stats?.current_month_overtime ?: 0f,
        today_display = stats?.today_display ?: 0.0,
        today_overtime = stats?.today_overtime ?: 0f,
        created_at = created_at ?: ""
    )

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
}