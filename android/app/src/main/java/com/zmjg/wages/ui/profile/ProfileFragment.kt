package com.zmjg.wages.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.zmjg.wages.BuildConfig
import com.zmjg.wages.R
import com.zmjg.wages.data.manager.SessionManager
import com.zmjg.wages.data.repository.SyncManager
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.network.model.UserInfo
import com.zmjg.wages.ui.auth.LoginActivity
import com.zmjg.wages.ui.history.HistoryActivity
import com.zmjg.wages.ui.settings.SettingsActivity
import com.zmjg.wages.util.AppUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ProfileFragment : Fragment() {

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var syncManager: SyncManager

    @Inject
    lateinit var apiService: ApiService

    private lateinit var tvAvatar: TextView
    private lateinit var tvUserName: TextView
    private lateinit var tvUserId: TextView
    private lateinit var tvUserRole: TextView
    private lateinit var tvFooterVersion: TextView
    private lateinit var cardProfileHeader: View
    private lateinit var rowHistory: TextView
    private lateinit var rowSettings: TextView
    private lateinit var rowHelp: TextView
    private lateinit var rowOfficial: TextView
    private lateinit var rowAbout: TextView
    private lateinit var rowUpdate: TextView
    private lateinit var btnSync: Button
    private lateinit var btnLogout: Button

    private var currentUser: UserInfo? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvAvatar = view.findViewById(R.id.tv_avatar)
        tvUserName = view.findViewById(R.id.tv_user_name)
        tvUserId = view.findViewById(R.id.tv_user_id)
        tvUserRole = view.findViewById(R.id.tv_user_role)
        tvFooterVersion = view.findViewById(R.id.tv_footer_version)
        cardProfileHeader = view.findViewById(R.id.card_profile_header)
        rowHistory = view.findViewById(R.id.row_history)
        rowSettings = view.findViewById(R.id.row_settings)
        rowHelp = view.findViewById(R.id.row_help)
        rowOfficial = view.findViewById(R.id.row_official)
        rowAbout = view.findViewById(R.id.row_about)
        rowUpdate = view.findViewById(R.id.row_update)
        btnSync = view.findViewById(R.id.btn_sync)
        btnLogout = view.findViewById(R.id.btn_logout)

        tvFooterVersion.text = "逐梦记工天 v${BuildConfig.VERSION_NAME}"

        tvUserName.text = sessionManager.userName.ifEmpty { "未登录用户" }
        tvUserId.text = "用户 ID：${sessionManager.userId}"
        tvUserRole.text = "版本：v${BuildConfig.VERSION_NAME}"
        tvAvatar.text = avatarInitial(sessionManager.userName)

        loadUser()

        cardProfileHeader.setOnClickListener { showProfileDialog() }
        rowHistory.setOnClickListener {
            startActivity(Intent(requireContext(), HistoryActivity::class.java))
        }
        rowSettings.setOnClickListener {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
        }
        rowHelp.setOnClickListener {
            showInfoDialog(
                "帮助与反馈",
                "1. 在首页点击「+」创建项目。\n2. 点击项目的快捷按钮即可快速记工。\n3. 断网时记录会保存在本地，联网后在「一键同步」中上传。\n4. 如需帮助，请联系管理员。"
            )
        }
        rowOfficial.setOnClickListener { openOfficialSite() }
        rowAbout.setOnClickListener { showAboutDialog() }
        rowUpdate.setOnClickListener {
            lifecycleScope.launch {
                AppUpdater.check(requireActivity(), apiService, manual = true)
            }
        }

        btnSync.setOnClickListener { performManualSync() }
        btnLogout.setOnClickListener { performLogout() }
    }

    override fun onResume() {
        super.onResume()
        if (::tvUserName.isInitialized) {
            loadUser()
        }
    }

    private fun loadUser() {
        lifecycleScope.launch {
            try {
                val response = apiService.getCurrentUser()
                val user = response.body()?.data
                if (user != null) {
                    currentUser = user
                    sessionManager.userName = user.real_name
                    tvUserName.text = user.real_name
                    tvUserId.text = "用户 ID：${user.id}"
                    tvUserRole.text = "角色：${roleText(user.role)} · v${BuildConfig.VERSION_NAME}"
                    tvAvatar.text = avatarInitial(user.real_name)
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun showInfoDialog(
        title: String,
        message: String,
        positiveText: String? = null,
        onPositive: (() -> Unit)? = null
    ) {
        val builder = MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("关闭", null)
        if (positiveText != null && onPositive != null) {
            builder.setPositiveButton(positiveText) { _, _ -> onPositive() }
        }
        builder.show()
    }

    private fun roleText(role: String): String = when (role) {
        "super" -> "超级管理员"
        "admin" -> "管理员"
        else -> "普通用户"
    }

    private fun avatarInitial(name: String): String {
        val trimmed = name.trim()
        return if (trimmed.isEmpty()) "我" else trimmed.substring(0, 1)
    }

    private fun showProfileDialog() {
        val user = currentUser
        val name = user?.real_name ?: sessionManager.userName.ifEmpty { "未登录用户" }
        val id = user?.id ?: sessionManager.userId
        val role = roleText(user?.role ?: "user")

        val dialogView = layoutInflater.inflate(R.layout.dialog_profile, null)
        dialogView.findViewById<TextView>(R.id.dialog_avatar).text = avatarInitial(name)
        dialogView.findViewById<TextView>(R.id.dialog_name).text = name
        dialogView.findViewById<TextView>(R.id.dialog_id).text = "用户 ID：$id"
        dialogView.findViewById<TextView>(R.id.dialog_role).text = "角色：$role"

        val tvPhone = dialogView.findViewById<TextView>(R.id.dialog_phone)
        val tvEmail = dialogView.findViewById<TextView>(R.id.dialog_email)
        val tvBio = dialogView.findViewById<TextView>(R.id.dialog_bio)

        val phone = user?.phone.orEmpty()
        val email = user?.email.orEmpty()
        val bio = user?.bio.orEmpty()

        tvPhone.text = "手机号：$phone"
        tvPhone.visibility = if (phone.isEmpty()) View.GONE else View.VISIBLE
        tvEmail.text = "邮箱：$email"
        tvEmail.visibility = if (email.isEmpty()) View.GONE else View.VISIBLE
        tvBio.text = "签名：$bio"
        tvBio.visibility = if (bio.isEmpty()) View.GONE else View.VISIBLE

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("个人资料")
            .setView(dialogView)
            .setNegativeButton("关闭", null)
            .show()
    }

    private fun openOfficialSite() {
        try {
            val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://zmjg.zmvip.cn"))
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "无法打开浏览器，请手动访问 zmjg.zmvip.cn", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showAboutDialog() {
        showInfoDialog(
            "关于逐梦记工天",
            "逐梦记工天 v${BuildConfig.VERSION_NAME}\n\n" +
                "一款用于记录上班天数、加班小时与工资结算的记工工具。支持多项目同时进行、离线记工与联网自动同步。\n\n" +
                "官网：zmjg.zmvip.cn"
        )
    }

    private fun performManualSync() {
        if (!btnSync.isEnabled) return
        btnSync.isEnabled = false
        val originalText = btnSync.text
        btnSync.text = "同步中..."

        lifecycleScope.launch {
            var pushCount = 0
            var pullCount = 0
            var pushError: String? = null
            var pullError: String? = null

            try {
                pushCount = syncManager.syncAllRecords()
            } catch (e: Exception) {
                pushError = describeSyncError(e)
            }
            try {
                pullCount = syncManager.pullRecordsToLocal()
            } catch (e: Exception) {
                if (pushError == null) pullError = describeSyncError(e)
            }

            val message = when {
                pushError != null -> "同步失败：$pushError"
                pullError != null -> "上传成功，但获取云端数据失败：$pullError"
                pushCount == 0 && pullCount == 0 -> "已是最新，无需同步"
                else -> "同步完成：上传 $pushCount 条，更新 $pullCount 条"
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()

            btnSync.isEnabled = true
            btnSync.text = originalText
        }
    }

    private fun describeSyncError(e: Exception): String {
        val raw = e.message.orEmpty()
        return when {
            raw.contains("Unauthorized", ignoreCase = true) ||
                raw.contains("401") -> "登录已过期，请重新登录"
            raw.contains("timeout", ignoreCase = true) ||
                raw.contains("Failed to connect", ignoreCase = true) ||
                raw.contains("Unable to resolve host", ignoreCase = true) ||
                raw.contains("Connection", ignoreCase = true) ||
                raw.contains("SSL", ignoreCase = true) -> "网络异常，请检查网络后重试"
            raw.isNotBlank() -> raw
            else -> "网络异常，请稍后重试"
        }
    }

    private fun performLogout() {
        btnLogout.isEnabled = false
        lifecycleScope.launch {
            try {
                apiService.logout()
            } catch (_: Exception) {
            }
            sessionManager.logout()
            com.zmjg.wages.network.SessionTokenStore.token = null
            val intent = Intent(requireContext(), LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            requireActivity().finish()
        }
    }
}