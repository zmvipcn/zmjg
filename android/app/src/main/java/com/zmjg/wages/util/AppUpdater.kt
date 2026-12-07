package com.zmjg.wages.util

import android.app.Activity
import android.content.Context
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.zmjg.wages.BuildConfig
import com.zmjg.wages.R
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.network.model.AppVersionData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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
            .setPositiveButton("立即更新") { _, _ ->
                startInAppDownload(activity, data, url)
            }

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

    /**
     * 应用内下载更新：显示下载进度，支持暂停/继续以及断网后的断点续传。
     */
    private fun startInAppDownload(
        activity: Activity,
        data: AppVersionData,
        url: String
    ) {
        if (activity.isFinishing || (android.os.Build.VERSION.SDK_INT >= 17 && activity.isDestroyed)) {
            return
        }

        val dialogView = activity.layoutInflater.inflate(R.layout.dialog_update_progress, null)
        val progress = dialogView.findViewById<ProgressBar>(R.id.progress_update)
        val tvStatus = dialogView.findViewById<TextView>(R.id.tv_update_status)
        val tvDetail = dialogView.findViewById<TextView>(R.id.tv_update_detail)

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        var job: Job? = null
        var paused = false
        var lastDownloaded = 0L

        val dialog = MaterialAlertDialogBuilder(activity)
            .setTitle("下载更新 ${data.version ?: ""}".trim())
            .setView(dialogView)
            .setNegativeButton("取消", null)
            .setPositiveButton("暂停", null)
            .setCancelable(false)
            .create()

        fun renderProgress(downloaded: Long, total: Long) {
            if (!dialog.isShowing) return
            lastDownloaded = downloaded
            if (total > 0) {
                val percent = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                progress.isIndeterminate = false
                progress.progress = percent
                tvDetail.text = "$percent%  ${formatBytes(downloaded)} / ${formatBytes(total)}"
            } else {
                progress.isIndeterminate = true
                tvDetail.text = "已下载 ${formatBytes(downloaded)}"
            }
        }

        fun launchDownload() {
            paused = false
            tvStatus.text = "正在下载更新…"
            runCatching { dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).text = "暂停" }
            job = scope.launch {
                try {
                    val result = ApkDownloader(activity.applicationContext).download(
                        url = url,
                        versionCode = data.versionCode,
                        onProgress = { downloaded, total ->
                            activity.runOnUiThread { renderProgress(downloaded, total) }
                        },
                        isCancelled = { paused || !scope.isActive }
                    )
                    toast(activity, "下载完成，正在启动安装")
                    dialog.dismiss()
                    ApkInstaller.install(activity, result.file)
                } catch (e: CancellationException) {
                    // 暂停或取消，已下载内容保留，下次继续
                } catch (e: Exception) {
                    if (dialog.isShowing) {
                        paused = true
                        tvStatus.text = "下载中断：${e.message ?: "网络异常"}"
                        tvDetail.text = "已下载 ${formatBytes(lastDownloaded)}，可点击继续下载"
                        runCatching {
                            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).text = "继续下载"
                        }
                    }
                }
            }
        }

        dialog.setOnShowListener {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                paused = true
                scope.cancel()
                dialog.dismiss()
            }
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (job?.isActive == true) {
                    paused = true
                    job?.cancel()
                    dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).text = "继续"
                    tvStatus.text = "已暂停，点击继续可断点续传"
                    tvDetail.text = "已下载 ${formatBytes(lastDownloaded)}"
                } else {
                    launchDownload()
                }
            }
            launchDownload()
        }
        dialog.setOnDismissListener {
            paused = true
            scope.cancel()
        }
        dialog.show()
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1 -> String.format("%.1f MB", mb)
            kb >= 1 -> String.format("%.1f KB", kb)
            else -> "$bytes B"
        }
    }

    private fun toast(activity: Activity, message: String) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
    }
}
