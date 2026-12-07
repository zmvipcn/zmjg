package com.zmjg.wages.ui.about

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.zmjg.wages.R
import com.zmjg.wages.network.ApiService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class HelpFeedbackActivity : AppCompatActivity() {

    @Inject
    lateinit var apiService: ApiService

    private lateinit var etContent: EditText
    private lateinit var etContact: EditText
    private lateinit var btnSubmit: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_help_feedback)

        findViewById<Button>(R.id.btn_back).setOnClickListener { finish() }

        etContent = findViewById(R.id.et_feedback_content)
        etContact = findViewById(R.id.et_feedback_contact)
        btnSubmit = findViewById(R.id.btn_submit_feedback)
        btnSubmit.setOnClickListener { submitFeedback() }
    }

    private fun submitFeedback() {
        val content = etContent.text?.toString()?.trim().orEmpty()
        if (content.isEmpty()) {
            etContent.error = "请填写反馈内容"
            return
        }
        if (content.length < 5) {
            etContent.error = "请至少输入 5 个字"
            return
        }
        val contact = etContact.text?.toString()?.trim().orEmpty()

        btnSubmit.isEnabled = false
        btnSubmit.text = "提交中…"
        lifecycleScope.launch {
            try {
                val response = apiService.submitFeedback(content, contact)
                val body = response.body()
                if (response.isSuccessful && body?.isSuccess() == true) {
                    etContent.setText("")
                    etContact.setText("")
                    Toast.makeText(
                        this@HelpFeedbackActivity,
                        "反馈已提交，感谢你的建议",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        this@HelpFeedbackActivity,
                        body?.message ?: "提交失败（HTTP ${response.code()}）",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@HelpFeedbackActivity,
                    "提交失败：${e.message ?: "网络异常"}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                btnSubmit.isEnabled = true
                btnSubmit.text = "提交反馈"
            }
        }
    }
}
