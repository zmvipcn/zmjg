package com.zmjg.wages.ui.settings

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.zmjg.wages.BuildConfig
import com.zmjg.wages.R
import com.zmjg.wages.data.dao.ProjectDao
import com.zmjg.wages.data.dao.WorkRecordDao
import com.zmjg.wages.data.manager.SessionManager
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.util.AppUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SettingsActivity : AppCompatActivity() {

    @Inject
    lateinit var apiService: ApiService

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var projectDao: ProjectDao

    @Inject
    lateinit var workRecordDao: WorkRecordDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        findViewById<Button>(R.id.btn_back).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tv_settings_version).text =
            "逐梦记工天 v${BuildConfig.VERSION_NAME}"

        findViewById<TextView>(R.id.row_account).setOnClickListener { showAccountDialog() }
        findViewById<TextView>(R.id.row_clear_cache).setOnClickListener { confirmClearCache() }
        findViewById<TextView>(R.id.row_check_update).setOnClickListener {
            lifecycleScope.launch {
                AppUpdater.check(this@SettingsActivity, apiService, manual = true)
            }
        }
        findViewById<TextView>(R.id.row_about).setOnClickListener { showAboutDialog() }
    }

    private fun showAccountDialog() {
        lifecycleScope.launch {
            val message = try {
                val user = apiService.getCurrentUser().body()?.data
                if (user == null) {
                    "无法获取账号信息，请检查网络后重试。"
                } else {
                    val lines = mutableListOf(
                        "姓名：${user.real_name}",
                        "用户 ID：${user.id}",
                        "角色：${roleText(user.role)}"
                    )
                    if (!user.phone.isNullOrEmpty()) lines.add("手机号：${user.phone}")
                    if (!user.email.isNullOrEmpty()) lines.add("邮箱：${user.email}")
                    if (!user.bio.isNullOrEmpty()) lines.add("签名：${user.bio}")
                    lines.joinToString("\n")
                }
            } catch (_: Exception) {
                "无法获取账号信息，请检查网络后重试。"
            }
            showDialog("账号与资料", message)
        }
    }

    private fun confirmClearCache() {
        MaterialAlertDialogBuilder(this)
            .setTitle("清除本地缓存")
            .setMessage("将清除已同步的本地项目与工天缓存，未同步的记工记录会保留。清除后可联网重新拉取数据。")
            .setNegativeButton("取消", null)
            .setPositiveButton("确定清除") { _, _ -> clearCache() }
            .show()
    }

    private fun clearCache() {
        lifecycleScope.launch {
            try {
                projectDao.deleteAllByUser(sessionManager.userId.toString())
                workRecordDao.deleteSyncedRecords()
                Toast.makeText(this@SettingsActivity, "缓存已清除，可联网重新拉取", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(
                    this@SettingsActivity,
                    "清除失败：${e.message ?: "未知错误"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun showAboutDialog() {
        showDialog(
            "关于逐梦记工天",
            "逐梦记工天 v${BuildConfig.VERSION_NAME}\n\n" +
                "一款用于记录上班天数、加班小时与工资结算的记工工具。支持多项目同时进行、离线记工与联网自动同步。\n\n" +
                "官网：zmjg.zmvip.cn"
        )
    }

    private fun showDialog(title: String, message: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("关闭", null)
            .show()
    }

    private fun roleText(role: String): String = when (role) {
        "super" -> "超级管理员"
        "admin" -> "管理员"
        else -> "普通用户"
    }
}