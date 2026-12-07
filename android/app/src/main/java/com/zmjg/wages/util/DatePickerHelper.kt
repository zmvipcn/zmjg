package com.zmjg.wages.util

import android.app.DatePickerDialog
import android.widget.EditText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DatePickerHelper {
    private const val PATTERN = "yyyy-MM-dd"

    fun bind(editText: EditText) {
        editText.isFocusable = false
        editText.isClickable = true
        editText.setOnClickListener { show(editText) }
    }

    fun show(editText: EditText) {
        val cal = Calendar.getInstance()
        val existing = editText.text?.toString()?.trim().orEmpty()
        if (existing.isNotEmpty()) {
            runCatching {
                SimpleDateFormat(PATTERN, Locale.getDefault()).parse(existing)
            }.getOrNull()?.let { cal.time = it }
        }
        DatePickerDialog(
            editText.context,
            { _, year, month, day ->
                editText.setText(
                    String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, day)
                )
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }
}