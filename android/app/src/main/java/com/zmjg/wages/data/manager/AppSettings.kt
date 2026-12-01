package com.zmjg.wages.data.manager

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

class AppSettings(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var showWageByDefault: Boolean
        get() = prefs.getBoolean(KEY_SHOW_WAGE, false)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_WAGE, value) }

    var autoSync: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SYNC, true)
        set(value) = prefs.edit { putBoolean(KEY_AUTO_SYNC, value) }

    var autoCheckUpdate: Boolean
        get() = prefs.getBoolean(KEY_AUTO_UPDATE, true)
        set(value) = prefs.edit { putBoolean(KEY_AUTO_UPDATE, value) }

    var defaultHoursPerDay: Int
        get() = prefs.getInt(KEY_HOURS_PER_DAY, 8)
        set(value) = prefs.edit { putInt(KEY_HOURS_PER_DAY, value) }

    var defaultOvertimeMode: String
        get() = prefs.getString(KEY_OVERTIME_MODE, MODE_COEFFICIENT) ?: MODE_COEFFICIENT
        set(value) = prefs.edit { putString(KEY_OVERTIME_MODE, value) }

    companion object {
        const val MODE_COEFFICIENT = "coefficient"
        const val MODE_HOURS_PER_DAY = "hours_per_day"

        private const val PREFS_NAME = "app_settings"
        private const val KEY_SHOW_WAGE = "show_wage_by_default"
        private const val KEY_AUTO_SYNC = "auto_sync"
        private const val KEY_AUTO_UPDATE = "auto_check_update"
        private const val KEY_HOURS_PER_DAY = "default_hours_per_day"
        private const val KEY_OVERTIME_MODE = "default_overtime_mode"
    }
}