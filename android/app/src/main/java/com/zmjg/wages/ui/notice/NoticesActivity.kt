package com.zmjg.wages.ui.notice

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.zmjg.wages.R
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.network.model.NoticeItem
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NoticesActivity : AppCompatActivity() {

    @Inject
    lateinit var apiService: ApiService

    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var llNotices: LinearLayout
    private lateinit var tvEmpty: TextView
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notices)

        findViewById<Button>(R.id.btn_back).setOnClickListener { finish() }
        swipeRefresh = findViewById(R.id.swipe_notices)
        llNotices = findViewById(R.id.ll_notices)
        tvEmpty = findViewById(R.id.tv_notices_empty)
        progressBar = findViewById(R.id.progress_notices)

        swipeRefresh.setOnRefreshListener { loadNotices(false) }
        loadNotices(true)
    }

    private fun loadNotices(showLoading: Boolean) {
        if (showLoading) {
            progressBar.visibility = View.VISIBLE
        }
        lifecycleScope.launch {
            try {
                val response = apiService.getNotices()
                val body = response.body()
                val data = body?.data
                if (response.isSuccessful && body?.isSuccess() == true && data != null) {
                    renderNotices(data.list)
                } else {
                    showError(body?.message ?: "读取系统通知失败（HTTP ${response.code()}）")
                }
            } catch (e: Exception) {
                showError("读取系统通知失败：${e.message ?: "网络异常"}")
            } finally {
                progressBar.visibility = View.GONE
                swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun renderNotices(notices: List<NoticeItem>) {
        llNotices.removeAllViews()
        if (notices.isEmpty()) {
            tvEmpty.text = "暂无系统通知"
            tvEmpty.visibility = View.VISIBLE
            return
        }

        tvEmpty.visibility = View.GONE
        val inflater = LayoutInflater.from(this)
        notices.forEach { notice ->
            val itemView = inflater.inflate(R.layout.item_notice, llNotices, false)
            itemView.findViewById<TextView>(R.id.tv_notice_title).text = notice.title
            itemView.findViewById<TextView>(R.id.tv_notice_time).text = formatTime(notice.createdAt)
            itemView.findViewById<TextView>(R.id.tv_notice_content).text = notice.content
            llNotices.addView(itemView)
        }
    }

    private fun showError(message: String) {
        llNotices.removeAllViews()
        tvEmpty.text = message
        tvEmpty.visibility = View.VISIBLE
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun formatTime(raw: String): String {
        if (raw.isBlank()) return ""
        return raw.replace('T', ' ')
            .substringBefore('+')
            .substringBefore('Z')
            .trim()
    }
}
