package com.zmjg.wages.ui.about

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.zmjg.wages.BuildConfig
import com.zmjg.wages.R
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.ui.web.WebViewActivity
import com.zmjg.wages.util.AppUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AboutActivity : AppCompatActivity() {

    @Inject
    lateinit var apiService: ApiService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        findViewById<Button>(R.id.btn_back).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tv_about_version).text =
            "版本 v${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）"

        findViewById<TextView>(R.id.row_about_app).setOnClickListener { showAboutDialog() }
        findViewById<TextView>(R.id.row_update).setOnClickListener {
            lifecycleScope.launch {
                AppUpdater.check(this@AboutActivity, apiService, manual = true)
            }
        }
        findViewById<TextView>(R.id.row_help_feedback).setOnClickListener {
            startActivity(Intent(this, HelpFeedbackActivity::class.java))
        }
        findViewById<TextView>(R.id.row_official_site).setOnClickListener {
            WebViewActivity.start(this, "https://zmjg.zmvip.cn", "访问官网")
        }
    }

    private fun showAboutDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("关于逐梦记工天")
            .setMessage(
                "逐梦记工天 v${BuildConfig.VERSION_NAME}\n\n" +
                    "一款用于记录上班天数、加班小时与工资结算的记工工具。支持多项目同时进行、离线记工与联网自动同步。\n\n" +
                    "官网：zmjg.zmvip.cn"
            )
            .setNegativeButton("关闭", null)
            .show()
    }
}
