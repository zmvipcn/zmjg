package com.zmjg.wages.ui.auth

import androidx.lifecycle.ViewModel
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.network.model.UserInfo
import javax.inject.Inject

class LoginViewModel @Inject constructor(
    private val apiService: ApiService
) : ViewModel() {

    suspend fun login(account: String, password: String): LoginResult {
        return try {
            val response = apiService.login(account, password)

            if (response.isSuccessful && response.body()?.isSuccess() == true) {
                val data = response.body()!!.data!!
                LoginResult.Success(
                    user = UserInfo(data.user.id, data.user.real_name),
                    token = data.token
                )
            } else {
                val errorMsg = response.body()?.message ?: "登录失败"
                LoginResult.Error(errorMsg)
            }
        } catch (e: Exception) {
            LoginResult.Error(e.message ?: "网络错误")
        }
    }

    sealed class LoginResult {
        data class Success(val user: UserInfo, val token: String) : LoginResult()
        data class Error(val message: String) : LoginResult()
    }
}