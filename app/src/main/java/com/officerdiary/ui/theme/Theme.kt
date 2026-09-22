package com.officerdiary.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.officerdiary.auth.AppPreferences
import com.officerdiary.auth.ThemeMode

/*
 * हिरवा-पांढरा रंगसंगती.
 *
 * पूर्वी फक्त काही भूमिका (primary, background, surface…) ठरवल्या होत्या; बाकी
 * Material च्या डीफॉल्ट जांभळ्या राहत होत्या. त्यामुळे container, outline,
 * errorContainer अशा जागी अचानक जांभळा डोकावत असे. आता सर्व भूमिका स्पष्ट
 * ठरवल्या आहेत, त्यामुळे संपूर्ण ॲपभर एकसंध हिरवा-पांढरा दिसतो.
 */

private val LightColors = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = OnGreen,
    primaryContainer = Color(0xFFD6F0DE),
    onPrimaryContainer = Color(0xFF0A3F22),

    secondary = GreenDeep,
    onSecondary = OnGreen,
    secondaryContainer = Color(0xFFDCF0E2),
    onSecondaryContainer = Color(0xFF0A3F22),

    /*
     * भर देणारा पिवळा. ब्रँड हिरवा असल्याने tertiary वेगळ्या कुटुंबातील हवा.
     * यावर मजकूर नेहमी गडद ([OnYellow]) — पांढरा नाही.
     */
    tertiary = AccentYellow,
    // पिवळ्यावर पांढरा मजकूर फक्त १.६३:१ देतो — म्हणून गडद मजकूर (१०.८१:१).
    onTertiary = OnYellow,
    tertiaryContainer = Color(0xFFFFF4CC),
    onTertiaryContainer = Color(0xFF3D3100),

    background = SurfaceLight,
    onBackground = Color(0xFF1A1F17),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1F17),
    surfaceVariant = Color(0xFFEDF3E4),
    onSurfaceVariant = Color(0xFF4A5A42),

    outline = Color(0xFF8AA87E),
    outlineVariant = Color(0xFFD2E4C7),

    error = Color(0xFFB3261E),
    onError = OnGreen,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),

    /*
     * surfaceTint हा Surface(tonalElevation = …) मध्ये surface सोबत मिसळला जातो.
     * तो ठरवला नव्हता, त्यामुळे Material चा डीफॉल्ट जांभळा वापरला जात होता —
     * १० पडद्यांवर (चॅट, डॅशबोर्ड, शोध, वेतननिश्चिती…) उंचावलेल्या पृष्ठभागांना
     * जांभळट छटा येत होती.
     */
    surfaceTint = GreenPrimary,
    inversePrimary = GreenLight,
    inverseSurface = Color(0xFF1A1F17),
    inverseOnSurface = Color(0xFFFAFCF5),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDEEED7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFCF5),
    surfaceContainer = Color(0xFFF3FAED),
    surfaceContainerHigh = Color(0xFFECF8E6),
    surfaceContainerHighest = Color(0xFFE5F5DF),
)

private val DarkColors = darkColorScheme(
    /*
     * गडद पार्श्वभूमीवर गडद हिरवा दिसत नाही, म्हणून इथे फिकट छटा मुख्य रंग.
     * #4FCFC4 हा गडद पृष्ठभागावर (#16211B) फक्त ४.१५:१ देत होता — TextButton ची
     * अक्षरे याच रंगाची असतात आणि ती सामान्य आकाराची असल्याने ४.५:१ लागतात.
     * #4FCFC4 वर तो फरक ५.५२:१ होतो.
     */
    primary = Color(0xFF4EBE7A),
    // #021C0E फक्त ३.९९:१ देत होता — WCAG AA ला ४.५:१ लागतात. #021C0E वर ४.८४:१.
    onPrimary = Color(0xFF021C0E),
    primaryContainer = Color(0xFF17563A),
    onPrimaryContainer = Color(0xFFD6F0DE),

    secondary = Color(0xFF8FE8B4),
    onSecondary = Color(0xFF021C0E),
    secondaryContainer = Color(0xFF17563A),
    onSecondaryContainer = Color(0xFFDCF0E2),

    tertiary = AccentYellowLight,
    onTertiary = OnYellow,
    tertiaryContainer = Color(0xFF6B5400),
    onTertiaryContainer = Color(0xFFFFF4CC),

    background = SurfaceDark,
    onBackground = Color(0xFFE6F0E0),
    surface = Color(0xFF1A1F17),
    onSurface = Color(0xFFE6F0E0),
    surfaceVariant = Color(0xFF2C3A28),
    onSurfaceVariant = Color(0xFFC2D4B8),

    outline = Color(0xFF8AA87E),
    outlineVariant = Color(0xFF3A5C32),

    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),

    surfaceTint = GreenLight,
    inversePrimary = GreenPrimary,
    inverseSurface = Color(0xFFE6F0E0),
    inverseOnSurface = Color(0xFF1A1F17),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3D4F32),
    surfaceDim = Color(0xFF0F1810),
    surfaceContainerLowest = Color(0xFF0B1609),
    surfaceContainerLow = Color(0xFF182714),
    surfaceContainer = Color(0xFF1D2D18),
    surfaceContainerHigh = Color(0xFF222D3A),
    surfaceContainerHighest = Color(0xFF36462C),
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
