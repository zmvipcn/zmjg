package com.zmjg.wages.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import dagger.hilt.android.AndroidEntryPoint
import com.zmjg.wages.R
import com.zmjg.wages.data.manager.SessionManager
import com.zmjg.wages.ui.auth.LoginActivity
import com.zmjg.wages.ui.history.HistoryFragment
import com.zmjg.wages.ui.home.HomeFragment
import com.zmjg.wages.ui.profile.ProfileFragment
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    
    @Inject
    lateinit var sessionManager: SessionManager
    
    private lateinit var bottomNav: BottomNavigationView
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        initViews()

        if (checkLoginStatus() && savedInstanceState == null) {
            bottomNav.selectedItemId = R.id.nav_home
        }
    }
    
    private fun initViews() {
        bottomNav = findViewById(R.id.bottom_navigation)
        
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> loadFragment(HomeFragment())
                R.id.nav_history -> loadFragment(HistoryFragment())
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
    
    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}
