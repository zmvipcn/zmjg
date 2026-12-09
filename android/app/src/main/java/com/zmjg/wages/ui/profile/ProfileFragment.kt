package com.zmjg.wages.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import coil.load
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.zmjg.wages.BuildConfig
import com.zmjg.wages.R
import com.zmjg.wages.data.manager.SessionManager
import com.zmjg.wages.data.repository.SyncManager
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.network.model.UserInfo
import com.zmjg.wages.ui.auth.LoginActivity
import com.zmjg.wages.ui.about.AboutActivity
import com.zmjg.wages.ui.history.HistoryActivity
import com.zmjg.wages.ui.notice.NoticesActivity
import com.zmjg.wages.ui.settings.SettingsActivity
import com.zmjg.wages.ui.web.WebViewActivity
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
    private lateinit var ivAvatar: ImageView
    private lateinit var tvUserName: TextView
    private lateinit var tvUserId: TextView
    private lateinit var tvUserRole: TextView
    private lateinit var tvFooterVersion: TextView
    private lateinit var cardProfileHeader: View
    private lateinit var rowHistory: TextView
    private lateinit var rowNotices: TextView
    private lateinit var rowOfficialSite: TextView
    private lateinit var rowMmCenter: TextView
    private lateinit var rowSettings: TextView
    private lateinit var rowAbout: TextView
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
        ivAvatar = view.findViewById(R.id.iv_avatar)
        tvUserName = view.findViewById(R.id.tv_user_name)
        tvUserId = view.findViewById(R.id.tv_user_id)
        tvUserRole = view.findViewById(R.id.tv_user_role)
        tvFooterVersion = view.findViewById(R.id.tv_footer_version)
        cardProfileHeader = view.findViewById(R.id.card_profile_header)
        rowHistory = view.findViewById(R.id.row_history)
        rowNotices = view.findViewById(R.id.row_notices)
        rowOfficialSite = view.findViewById(R.id.row_official_site)
        rowMmCenter = view.findViewById(R.id.row_mm_center)
        rowSettings = view.findViewById(R.id.row_settings)
        rowAbout = view.findViewById(R.id.row_about)
        btnSync = view.findViewById(R.id.btn_sync)
        btnLogout = view.findViewById(R.id.btn_logout)

        tvFooterVersion.text = "逐梦记工天 v${BuildConfig.VERSION_NAME}"

        tvUserName.text = sessionManager.userName.ifEmpty { "未登录用户" }
        tvUserId.text = "用户 ID：${sessionManager.userId}"
        tvUserRole.text = "版本：v${BuildConfig.VERSION_NAME}"
        bindAvatar(tvAvatar, ivAvatar, null, sessionManager.userName)

        loadUser()

        cardProfileHeader.setOnClickListener { showProfileDialog() }
        rowHistory.setOnClickListener {
            startActivity(Intent(requireContext(), HistoryActivity::class.java))
        }
        rowNotices.setOnClickListener {
            startActivity(Intent(requireContext(), NoticesActivity::class.java))
        }
        rowOfficialSite.setOnClickListener {
            WebViewActivity.start(requireContext(), "https://zmjg.zmvip.cn", "访问官网")
        }
        rowMmCenter.setOnClickListener {
            WebViewActivity.start(requireContext(), "https://mm.zmvip.cn", "MM 用户中心")
        }
        rowSettings.setOnClickListener {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
        }
        rowAbout.setOnClickListener {
            startActivity(Intent(requireContext(), AboutActivity::class.java))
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
                    bindAvatar(tvAvatar, ivAvatar, user.avatar, user.real_name)
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun bindAvatar(initialView: TextView, imageView: ImageView, url: String?, name: String) {
        initialView.text = avatarInitial(name)
        if (url.isNullOrBlank()) {
            initialView.visibility = View.VISIBLE
            imageView.visibility = View.GONE
            imageView.setImageDrawable(null)
            return
        }

        initialView.visibility = View.VISIBLE
        imageView.visibility = View.GONE
        imageView.load(url) {
            crossfade(true)
            listener(
                onSuccess = { _, _ ->
                    initialView.visibility = View.GONE
                    imageView.visibility = View.VISIBLE
                },
                onError = { _, _ ->
                    initialView.visibility = View.VISIBLE
                    imageView.visibility = View.GONE
                }
            )
        }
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
        val dialogAvatar = dialogView.findViewById<TextView>(R.id.dialog_avatar)
        val dialogAvatarImage = dialogView.findViewById<ImageView>(R.id.dialog_avatar_image)
        bindAvatar(dialogAvatar, dialogAvatarImage, user?.avatar, name)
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

    private fun performManualSync() {
        btnSync.isEnabled = false
        val originalText = btnSync.text
        btnSync.text = "同步中..."

        lifecycleScope.launch {
            try {
                val pushCount = syncManager.syncAllRecords()
                val pullCount = syncManager.pullRecordsToLocal()
                val message = if (pushCount == 0 && pullCount == 0) {
                    "已是最新，无需同步"
                } else {
                    "同步完成：上传 $pushCount 条，更新 $pullCount 条"
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                val raw = e.message.orEmpty()
                val detail = when {
                    raw.contains("Unauthorized", ignoreCase = true) ||
                        raw.contains("401") -> "登录已过期，请重新登录"
                    raw.contains("timeout", ignoreCase = true) ||
                        raw.contains("Failed to connect", ignoreCase = true) ||
                        raw.contains("Unable to resolve host", ignoreCase = true) -> "网络异常，请检查网络后重试"
                    raw.isNotEmpty() -> raw
                    else -> "网络异常，请稍后重试"
                }
                Toast.makeText(context, "同步失败：$detail", Toast.LENGTH_LONG).show()
            } finally {
                btnSync.isEnabled = true
                btnSync.text = originalText
            }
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