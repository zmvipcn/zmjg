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
import com.zmjg.wages.R
import com.zmjg.wages.data.manager.SessionManager
import com.zmjg.wages.data.repository.SyncManager
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.ui.auth.LoginActivity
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

    private lateinit var tvUserName: TextView
    private lateinit var tvUserId: TextView
    private lateinit var tvUserRole: TextView
    private lateinit var btnSync: Button
    private lateinit var btnLogout: Button

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvUserName = view.findViewById(R.id.tv_user_name)
        tvUserId = view.findViewById(R.id.tv_user_id)
        tvUserRole = view.findViewById(R.id.tv_user_role)
        btnSync = view.findViewById(R.id.btn_sync)
        btnLogout = view.findViewById(R.id.btn_logout)

        tvUserName.text = sessionManager.userName.ifEmpty { "未登录用户" }
        tvUserId.text = "用户 ID：${sessionManager.userId}"

        lifecycleScope.launch {
            try {
                val response = apiService.getCurrentUser()
                val user = response.body()?.data
                if (user != null) {
                    tvUserName.text = user.real_name
                    tvUserId.text = "用户 ID：${user.id}"
                    tvUserRole.text = "角色：${roleText(user.role)}"
                }
            } catch (e: Exception) {
                tvUserRole.text = "角色：--"
            }
        }

        btnSync.setOnClickListener { performManualSync() }
        btnLogout.setOnClickListener { performLogout() }
    }

    private fun roleText(role: String): String = when (role) {
        "super" -> "超级管理员"
        "admin" -> "管理员"
        else -> "普通用户"
    }

    private fun performManualSync() {
        btnSync.isEnabled = false

        lifecycleScope.launch {
            try {
                val count = syncManager.syncAllRecords()
                Toast.makeText(context, "已同步 $count 条记录", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "同步失败：${e.message ?: "未知错误"}", Toast.LENGTH_LONG).show()
            } finally {
                btnSync.isEnabled = true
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