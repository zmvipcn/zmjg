package com.zmjg.wages.ui.settings

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.switchmaterial.SwitchMaterial
import com.zmjg.wages.BuildConfig
import com.zmjg.wages.R
import com.zmjg.wages.data.dao.ProjectDao
import com.zmjg.wages.data.dao.WorkRecordDao
import com.zmjg.wages.data.manager.AppSettings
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

    @Inject
    lateinit var appSettings: AppSettings

    private lateinit var rowDefaultHours: TextView
    private lateinit var rowDefaultOvertime: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        findViewById<Button>(R.id.btn_back).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tv_settings_version).text =
            "逐梦记工天 v${BuildConfig.VERSION_NAME}"

        findViewById<TextView>(R.id.row_account).setOnClickListener { showAccountDialog() }
        findViewById<TextView>(R.id.row_edit_profile).setOnClickListener { showEditProfileDialog() }
        findViewById<TextView>(R.id.row_change_password).setOnClickListener { showChangePasswordDialog() }
        findViewById<TextView>(R.id.row_clear_cache).setOnClickListener { confirmClearCache() }
        findViewById<TextView>(R.id.row_check_update).setOnClickListener {
            lifecycleScope.launch {
                AppUpdater.check(this@SettingsActivity, apiService, manual = true)
            }
        }
        findViewById<TextView>(R.id.row_about).setOnClickListener { showAboutDialog() }

        rowDefaultHours = findViewById(R.id.row_default_hours)
        rowDefaultOvertime = findViewById(R.id.row_default_overtime)
        setupSwitches()
        rowDefaultHours.setOnClickListener { chooseDefaultHours() }
        rowDefaultOvertime.setOnClickListener { chooseDefaultOvertimeMode() }
        updateSettingLabels()
    }

    private fun setupSwitches() {
        val switchShowWage = findViewById<SwitchMaterial>(R.id.switch_show_wage)
        val switchAutoSync = findViewById<SwitchMaterial>(R.id.switch_auto_sync)
        val switchAutoUpdate = findViewById<SwitchMaterial>(R.id.switch_auto_update)

        switchShowWage.isChecked = appSettings.showWageByDefault
        switchAutoSync.isChecked = appSettings.autoSync
        switchAutoUpdate.isChecked = appSettings.autoCheckUpdate

        switchShowWage.setOnCheckedChangeListener { _, checked ->
            appSettings.showWageByDefault = checked
        }
        switchAutoSync.setOnCheckedChangeListener { _, checked ->
            appSettings.autoSync = checked
        }
        switchAutoUpdate.setOnCheckedChangeListener { _, checked ->
            appSettings.autoCheckUpdate = checked
        }
    }

    private fun chooseDefaultHours() {
        val options = arrayOf("6 小时", "8 小时", "9 小时", "10 小时", "12 小时")
        val values = intArrayOf(6, 8, 9, 10, 12)
        val current = values.indexOf(appSettings.defaultHoursPerDay).coerceAtLeast(0)
        MaterialAlertDialogBuilder(this)
            .setTitle("新建项目默认每工小时")
            .setSingleChoiceItems(options, current) { dialog, which ->
                appSettings.defaultHoursPerDay = values[which]
                updateSettingLabels()
                dialog.dismiss()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun chooseDefaultOvertimeMode() {
        val options = arrayOf("按加班系数（如 1.5 倍）", "按每工小时计算")
        val values = arrayOf(AppSettings.MODE_COEFFICIENT, AppSettings.MODE_HOURS_PER_DAY)
        val current = if (appSettings.defaultOvertimeMode == AppSettings.MODE_HOURS_PER_DAY) 1 else 0
        MaterialAlertDialogBuilder(this)
            .setTitle("新建项目默认加班计算")
            .setSingleChoiceItems(options, current) { dialog, which ->
                appSettings.defaultOvertimeMode = values[which]
                updateSettingLabels()
                dialog.dismiss()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun updateSettingLabels() {
        rowDefaultHours.text = "新建项目默认每工小时：${appSettings.defaultHoursPerDay} 小时"
        val modeText = if (appSettings.defaultOvertimeMode == AppSettings.MODE_HOURS_PER_DAY) {
            "按每工小时计算"
        } else {
            "按加班系数"
        }
        rowDefaultOvertime.text = "新建项目默认加班计算：$modeText"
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

    private fun showEditProfileDialog() {
        lifecycleScope.launch {
            val user = try {
                apiService.getCurrentUser().body()?.data
            } catch (_: Exception) {
                null
            }
            if (isFinishing) return@launch
            if (user == null) {
                toast("无法获取账号信息，请检查网络后重试")
                return@launch
            }

            val dialogView = layoutInflater.inflate(R.layout.dialog_edit_profile, null)
            val etName = dialogView.findViewById<EditText>(R.id.et_real_name)
            val etPhone = dialogView.findViewById<EditText>(R.id.et_phone)
            val etEmail = dialogView.findViewById<EditText>(R.id.et_email)
            val etSignature = dialogView.findViewById<EditText>(R.id.et_signature)

            etName.setText(user.real_name)
            etPhone.setText(user.phone.orEmpty())
            etEmail.setText(user.email.orEmpty())
            etSignature.setText(user.bio.orEmpty())

            val dialog = MaterialAlertDialogBuilder(this@SettingsActivity)
                .setTitle("编辑个人资料")
                .setView(dialogView)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", null)
                .create()

            dialog.setOnShowListener {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val name = etName.text?.toString()?.trim().orEmpty()
                    if (name.isEmpty()) {
                        etName.error = "请输入姓名"
                        return@setOnClickListener
                    }
                    saveProfile(
                        dialog,
                        name,
                        etPhone.text?.toString()?.trim().orEmpty(),
                        etEmail.text?.toString()?.trim().orEmpty(),
                        etSignature.text?.toString()?.trim().orEmpty()
                    )
                }
            }
            dialog.show()
        }
    }

    private fun saveProfile(
        dialog: AlertDialog,
        name: String,
        phone: String,
        email: String,
        signature: String
    ) {
        lifecycleScope.launch {
            try {
                val response = apiService.updateProfile(name, phone, email, signature, signature)
                val body = response.body()
                if (response.isSuccessful && body?.isSuccess() == true) {
                    toast("个人信息已保存")
                    dialog.dismiss()
                } else {
                    toast(body?.message ?: "保存失败（HTTP ${response.code()}）")
                }
            } catch (e: Exception) {
                toast("保存失败：${e.message ?: "网络异常"}")
            }
        }
    }

    private fun showChangePasswordDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_change_password, null)
        val etOld = dialogView.findViewById<EditText>(R.id.et_old_password)
        val etNew = dialogView.findViewById<EditText>(R.id.et_new_password)
        val etConfirm = dialogView.findViewById<EditText>(R.id.et_confirm_password)

        val dialog = MaterialAlertDialogBuilder(this@SettingsActivity)
            .setTitle("修改登录密码")
            .setView(dialogView)
            .setNegativeButton("取消", null)
            .setPositiveButton("确认修改", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val old = etOld.text?.toString().orEmpty()
                val newPwd = etNew.text?.toString().orEmpty()
                val confirm = etConfirm.text?.toString().orEmpty()
                when {
                    old.isEmpty() -> {
                        etOld.error = "请输入原密码"
                        return@setOnClickListener
                    }
                    newPwd.length < 6 -> {
                        etNew.error = "新密码不能少于 6 位"
                        return@setOnClickListener
                    }
                    newPwd != confirm -> {
                        etConfirm.error = "两次输入的新密码不一致"
                        return@setOnClickListener
                    }
                }
                savePassword(dialog, old, newPwd, confirm)
            }
        }
        dialog.show()
    }

    private fun savePassword(
        dialog: AlertDialog,
        oldPassword: String,
        newPassword: String,
        confirmPassword: String
    ) {
        lifecycleScope.launch {
            try {
                val response = apiService.updatePassword(oldPassword, newPassword, confirmPassword)
                val body = response.body()
                if (response.isSuccessful && body?.isSuccess() == true) {
                    toast("密码修改成功，下次登录请使用新密码")
                    dialog.dismiss()
                } else {
                    toast(body?.message ?: "修改失败（HTTP ${response.code()}）")
                }
            } catch (e: Exception) {
                toast("修改失败：${e.message ?: "网络异常"}")
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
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