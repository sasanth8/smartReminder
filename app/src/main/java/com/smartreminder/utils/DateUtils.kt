package com.smartreminder.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateUtils {
    fun getTodayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date())
    }

    fun getTimeInMillis(dateStr: String, timeStr: String): Long {
        val format = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return try {
            val date = format.parse("$dateStr $timeStr")
            date?.time ?: 0L
        } catch (e: Exception) {
            0L
        }
    }
}
