package com.boardcountdown.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun BoardTheme(content: @Composable () -> Unit) {
    val scheme = if (isSystemInDarkTheme()) {
        darkColorScheme(
            primary = Color(0xFFFFCF4A), onPrimary = Color(0xFF1A1400),
            background = Color(0xFF0F1B33), onBackground = Color(0xFFF1ECE0),
            surface = Color(0xFF182A4F), onSurface = Color(0xFFF1ECE0)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFFC8501E), onPrimary = Color(0xFFFFFFFF),
            background = Color(0xFFF3EFE4), onBackground = Color(0xFF14213D),
            surface = Color(0xFFFFFBF2), onSurface = Color(0xFF14213D)
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
