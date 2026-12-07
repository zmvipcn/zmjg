package com.zmjg.wages.util

import android.content.Context
import android.os.Environment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * 应用内 APK 下载器。
 *
 * 通过 HTTP Range 请求实现断点续传：下载过程中断网、退出页面或主动暂停后，
 * 已下载的数据会保留在本地，再次下载时从断点继续。
 */
class ApkDownloader(context: Context) {

    private val appContext = context.applicationContext

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    data class Result(val file: File, val totalBytes: Long)

    suspend fun download(
        url: String,
        versionCode: Int,
        onProgress: (downloaded: Long, total: Long) -> Unit,
        isCancelled: () -> Boolean
    ): Result = withContext(Dispatchers.IO) {
        val dir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(appContext.filesDir, "Download")
        if (!dir.exists()) dir.mkdirs()

        val target = File(dir, apkFileName(url, versionCode))
        var attempts = 0

        while (true) {
            if (isCancelled()) throw CancellationException("下载已取消")

            val existing = if (target.isFile) target.length() else 0L
            val request = Request.Builder()
                .url(url)
                // 关闭 gzip，保证 Range 与文件长度一致
                .header("Accept-Encoding", "identity")
                .apply {
                    if (existing > 0) header("Range", "bytes=$existing-")
                }
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    // 断点已覆盖完整文件时服务器返回 416
                    if (response.code == 416 && existing > 0) {
                        return@withContext Result(target, existing)
                    }
                    if (!response.isSuccessful) {
                        throw IOException("下载失败（HTTP ${response.code}）")
                    }

                    val body = response.body ?: throw IOException("下载响应为空")
                    val append = response.code == 206 && existing > 0
                    val startOffset = if (append) existing else 0L
                    val contentLength = body.contentLength()
                    val total = if (contentLength > 0) startOffset + contentLength else -1L

                    var downloaded = startOffset
                    if (startOffset > 0) onProgress(downloaded, total)

                    FileOutputStream(target, append).use { output ->
                        body.byteStream().use { input ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                if (isCancelled()) throw CancellationException("下载已取消")
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                onProgress(downloaded, total)
                            }
                            output.flush()
                        }
                    }
                    if (total > 0 && downloaded < total) {
                        throw IOException("下载未完成，准备续传")
                    }
                    return@withContext Result(target, if (total > 0) total else downloaded)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                attempts++
                // 断网时自动等待重试，保留已下载部分，实现断网续传
                if (attempts >= MAX_RETRIES) throw e
                delay((attempts.coerceAtMost(5) * 1000L))
            }
        }
        @Suppress("UNREACHABLE_CODE")
        throw IllegalStateException("下载循环意外结束")
    }

    private fun apkFileName(url: String, versionCode: Int): String {
        val raw = url.substringAfterLast('/').substringBefore('?').trim()
        val safe = raw.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return when {
            safe.isEmpty() -> "zmjg-$versionCode.apk"
            safe.endsWith(".apk", ignoreCase = true) -> "zmjg-$versionCode-$safe"
            else -> "zmjg-$versionCode.apk"
        }
    }

    companion object {
        private const val MAX_RETRIES = 30
    }
}
