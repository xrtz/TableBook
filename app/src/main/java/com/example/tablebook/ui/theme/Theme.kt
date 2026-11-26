package com.example.tablebook.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun TableBookTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = EveningColors, typography = EveningTypography, content = content)
}
