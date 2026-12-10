package com.example.smartnotes.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateTimeFormatterUtil {
    private val ruLocale = Locale.forLanguageTag("ru-RU")

    fun formatDateTime(millis: Long): String {
        val formatter = SimpleDateFormat("dd.MM.yyyy, HH:mm", ruLocale)
        return formatter.format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        val formatter = SimpleDateFormat("dd MMM, HH:mm", ruLocale)
        return formatter.format(Date(millis))
    }
}
