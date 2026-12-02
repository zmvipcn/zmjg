package com.zmjg.wages.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.zmjg.wages.BuildConfig
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.network.model.AppVersionData

object AppUpdater {

    private const val PREFS = "wages_prefs"
    private const val KEY_SKIPPED = "skipped_version_code"

    suspend fun check(activity: Activity, apiService: ApiService, manual: Boolean) {
        val response = try {
            apiService.getLatestApp()
        } catch (e: Exception) {
            if (manual) toast(activity, "检查更新失败：${e.message ?: "网络异常"}")
            return
        }
        val body = response.body()
        val data = body?.data
        if (!response.isSuccessful || body?.isSuccess() != true || data == null) {
            if (manual) toast(activity, body?.message ?: "检查更新失败")
            return
        }

        val latest = data.versionCode
        val current = BuildConfig.VERSION_CODE
        if (latest <= current) {
            if (manual) toast(activity, "当前已是最新版本")
            return
        }

        val prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val skipped = prefs.getInt(KEY_SKIPPED, 0)
        if (!manual && skipped >= latest) return

        val url = data.fileUrl
        if (url.isNullOrBlank()) {
            if (manual) toast(activity, "暂未获取到下载地址")
            return
        }

        val builder = MaterialAlertDialogBuilder(activity)
            .setTitle("发现新版本 ${data.version ?: latest}")
            .setMessage(buildMessage(data))
            .setCancelable(false)
            .setPositiveButton("更新") { _, _ -> openUrl(activity, url) }

        if (!data.forceUpdate) {
            builder.setNegativeButton("稍后更新") { _, _ ->
                prefs.edit().putInt(KEY_SKIPPED, latest).apply()
            }
        }
        builder.show()
    }

    private fun buildMessage(data: AppVersionData): String {
        val builder = StringBuilder()
        data.fileSize?.takeIf { it.isNotBlank() }?.let { builder.append("大小：").append(it).append('\n') }
        data.updateNote?.takeIf { it.isNotBlank() }?.let { builder.append(it) }
        val message = builder.toString().trim()
        return message.ifEmpty { "发现新版本，是否立即更新？" }
    }

    private fun openUrl(activity: Activity, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { activity.startActivity(intent) }
            .onFailure { toast(activity, "无法打开下载链接") }
    }

    private fun toast(activity: Activity, message: String) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
    }
}