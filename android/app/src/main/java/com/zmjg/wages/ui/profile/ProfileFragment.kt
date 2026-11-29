package com.zmjg.wages.ui.profile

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
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ProfileFragment : Fragment() {
    
    @Inject
    lateinit var sessionManager: SessionManager
    
    @Inject
    lateinit var syncManager: SyncManager
    
    private lateinit var tvUserName: TextView
    private lateinit var btnSync: Button
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        tvUserName = view.findViewById(R.id.tv_user_name)
        btnSync = view.findViewById(R.id.btn_sync)
        
        tvUserName.text = "欢迎，${sessionManager.userName}"
        
        btnSync.setOnClickListener {
            performManualSync()
        }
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
}
