package com.officerdiary.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.runtime.Composable
import androidx.navigation.NavController

/**
 * महाराष्ट्र नागरी सेवा (सर्वसाधारण शर्ती) नियम, १९८१ — संपूर्ण पुस्तिका
 * (Firebase Storage books/ — पूर्वी assets/mcs_sarvasadharan_sharti_1981.html).
 */
@Composable
fun McsSarvasadharanShartiScreen(navController: NavController) {
    WebToolScreen(
        navController = navController,
        titleMr = "म.ना.से. (सर्वसाधारण शर्ती) नियम, १९८१",
        icon = Icons.Filled.Gavel,
        asset = "mcs_sarvasadharan_sharti_1981.html",
        remoteBook = true, // Firebase Storage books/ मधून — APK मध्ये नाही
        origin = "https://mcssharti.local/",
        printJobName = "MCS_Sarvasadharan_Sharti_1981",
    )
}
