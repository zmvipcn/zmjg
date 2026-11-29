package com.zmjg.wages.ui

import android.os.Bundle
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.zmjg.wages.R

abstract class BaseActivity : AppCompatActivity() {

    var toolbar: Toolbar? = null
    lateinit var rootLayout: ViewGroup

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        rootLayout = findViewById(android.R.id.content)

        val tb = findViewById<Toolbar>(R.id.toolbar)
        if (tb != null) {
            toolbar = tb
            setSupportActionBar(tb)
            supportActionBar?.setDisplayHomeAsUpEnabled(true)
        }
    }
}