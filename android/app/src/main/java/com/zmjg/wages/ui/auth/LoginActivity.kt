package com.zmjg.wages.ui.auth

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.zmjg.wages.R
import com.zmjg.wages.data.manager.SessionManager
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.ui.MainActivity
import com.zmjg.wages.util.CrashHandler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class LoginActivity : AppCompatActivity() {
    
    @Inject
    lateinit var apiService: ApiService
    
    @Inject
    lateinit var sessionManager: SessionManager
    
    private lateinit var rootLayout: ViewGroup
    private lateinit var tvTitle: TextView
    private lateinit var etAccount: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        rootLayout = findViewById(android.R.id.content)
        findViewById<Toolbar>(R.id.toolbar)?.let { setSupportActionBar(it) }

        initViews()
        com.zmjg.wages.network.SessionTokenStore.token = sessionManager.sessionToken

        if (sessionManager.isLoggedIn.value) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        showLastCrashIfAny()
    }

    private fun showLastCrashIfAny() {
        val crash = CrashHandler.consumeLastCrash(this) ?: return
        val content = TextView(this).apply {
            text = crash
            setTextIsSelectable(true)
            setPadding(48, 32, 48, 32)
        }
        val scroll = ScrollView(this).apply { addView(content) }
        AlertDialog.Builder(this)
            .setTitle("上次崩溃日志")
            .setView(scroll)
            .setPositiveButton("复制") { _, _ ->
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("crash", crash))
                Toast.makeText(this, "已复制，可粘贴反馈", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("关闭", null)
            .show()
    }
    
    private fun initViews() {
        tvTitle = findViewById(R.id.tv_title)
        etAccount = findViewById(R.id.et_account)
        etPassword = findViewById(R.id.et_password)
        btnLogin = findViewById(R.id.btn_login)
        findViewById<TextView>(R.id.tv_version).text = "版本 v${com.zmjg.wages.BuildConfig.VERSION_NAME}"
        
        btnLogin.setOnClickListener { performLogin() }
    }
    
    private fun performLogin() {
        val account = etAccount.text.toString().trim()
        val password = etPassword.text.toString().trim()
        
        if (!validateInputs(account, password)) return
        
        btnLogin.isEnabled = false
        btnLogin.text = "登录中..."
        
        lifecycleScope.launch {
            try {
                val response = apiService.login(account, password)
                
                if (response.isSuccessful && response.body()?.isSuccess() == true) {
                    val data = response.body()!!.data!!
                    sessionManager.saveUser(data.user.id, data.user.real_name, data.token)
                    com.zmjg.wages.network.SessionTokenStore.token = data.token
                    
                    Toast.makeText(this@LoginActivity, "登录成功：${data.user.real_name}", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                    finish()
                } else {
                    val errorMsg = response.body()?.message ?: "登录失败"
                    Snackbar.make(rootLayout, errorMsg, Snackbar.LENGTH_LONG).show()
                    resetButton()
                }
            } catch (e: Exception) {
                Snackbar.make(rootLayout, "网络异常：${e.message}", Snackbar.LENGTH_LONG).show()
                resetButton()
            }
        }
    }
    
    private fun validateInputs(account: String, password: String): Boolean {
        when {
            account.isEmpty() -> {
                etAccount.error = "请输入用户 ID"
                etAccount.requestFocus()
                return false
            }
            !account.matches(Regex("\\d+")) -> {
                etAccount.error = "用户 ID 应为数字"
                etAccount.requestFocus()
                return false
            }
            password.length < 6 -> {
                etPassword.error = "密码至少 6 位"
                etPassword.requestFocus()
                return false
            }
        }
        return true
    }
    
    private fun resetButton() {
        btnLogin.isEnabled = true
        btnLogin.text = "登录"
    }
}
