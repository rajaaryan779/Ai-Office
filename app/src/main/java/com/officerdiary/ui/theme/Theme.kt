package com.officerdiary.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.officerdiary.auth.AppPreferences
import com.officerdiary.auth.ThemeMode

private val LightColors = lightColorScheme(
    primary = SaffronPrimary,
    onPrimary = SaffronOnPrimary,
    secondary = DeepBlue,
    onSecondary = SaffronOnPrimary,
    tertiary = GovGreen,
    background = SurfaceLight,
    surface = SurfaceLight,
)

private val DarkColors = darkColorScheme(
    primary = SaffronPrimary,
    onPrimary = SaffronOnPrimary,
    secondary = DeepBlueLight,
    onSecondary = SaffronOnPrimary,
    tertiary = GovGreen,
    background = SurfaceDark,
    surface = SurfaceDark,
)

@Composable
fun OfficerDiaryTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val flow = remember { AppPreferences.themeModeFlow(context) }
    val mode by flow.collectAsState(initial = ThemeMode.SYSTEM)
    val systemDark = isSystemInDarkTheme()
    val isDark = when (mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colors = if (isDark) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = OfficerTypography,
        content = content,
    )
}
