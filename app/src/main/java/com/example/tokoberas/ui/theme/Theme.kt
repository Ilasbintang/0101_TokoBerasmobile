package com.example.tokoberas.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val Gelap = darkColorScheme(primary = Hijau80, secondary = Padi80)
private val Terang = lightColorScheme(primary = Hijau40, secondary = Padi40)

@Composable
fun TokoBerasTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) Gelap else Terang,
        typography = Typography,
        content = content
    )
}
