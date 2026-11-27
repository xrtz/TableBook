package com.example.tablebook.feature.booking.presentation.ui

import java.time.format.DateTimeFormatter

internal val cafeLocale = java.util.Locale.forLanguageTag("ru")
internal val shortDateFormat = DateTimeFormatter.ofPattern("d MMMM", cafeLocale)
internal val endDateTime = DateTimeFormatter.ofPattern("dd.MM HH:mm")
internal val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
