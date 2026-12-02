package com.zmjg.wages.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomnavigation.BottomNavigationView
import dagger.hilt.android.AndroidEntryPoint
import com.zmjg.wages.R
import com.zmjg.wages.data.manager.AppSettings
import com.zmjg.wages.data.manager.SessionManager
import com.zmjg.wages.network.ApiService
import com.zmjg.wages.ui.auth.LoginActivity
import com.zmjg.wages.ui.home.HomeFragment
import com.zmjg.wages.ui.profile.ProfileFragment
import com.zmjg.wages.util.AppUpdater
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    
    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var apiService: ApiService

    @Inject
    lateinit var appSettings: AppSettings

    private lateinit var bottomNav: BottomNavigationView
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        com.zmjg.wages.network.SessionTokenStore.token = sessionManager.sessionToken

        initViews()

        if (!checkLoginStatus()) return

        if (savedInstanceState == null) {
            bottomNav.selectedItemId = R.id.nav_home
        }
        requestRuntimePermissions()

        if (appSettings.autoCheckUpdate) {
            lifecycleScope.launch {
                AppUpdater.check(this@MainActivity, apiService, manual = false)
            }
        }
    }

    private fun requestRuntimePermissions() {
        val permissions = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissions.add(Manifest.permission.CAMERA)
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
            permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (permissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, permissions.toTypedArray(), 1001)
        }
    }
    
    private fun initViews() {
        bottomNav = findViewById(R.id.bottom_navigation)
        
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> loadFragment(HomeFragment())
                R.id.nav_profile -> loadFragment(ProfileFragment())
                else -> false
            }
            true
        }
    }
    
    private fun checkLoginStatus(): Boolean {
        if (sessionManager.sessionToken.isNullOrEmpty()) {
            startActivity(android.content.Intent(this, LoginActivity::class.java))
            finish()
            return false
        }
        return true
    }
    
    fun selectTab(itemId: Int) {
        bottomNav.selectedItemId = itemId
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}
