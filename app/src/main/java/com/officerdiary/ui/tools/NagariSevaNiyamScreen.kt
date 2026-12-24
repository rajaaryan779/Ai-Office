package com.officerdiary.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.runtime.Composable
import androidx.navigation.NavController

/**
 * महाराष्ट्र नागरी सेवा नियम, १९८१ — संपूर्ण पुस्तिका
 * (Firebase Storage books/ — पूर्वी assets/nagari_seva_niyam_1981.html).
 */
@Composable
fun NagariSevaNiyamScreen(navController: NavController) {
    WebToolScreen(
        navController = navController,
        titleMr = "महाराष्ट्र नागरी सेवा नियम, १९८१",
        icon = Icons.Filled.Badge,
        asset = "nagari_seva_niyam_1981.html",
        remoteBook = true, // Firebase Storage books/ मधून — APK मध्ये नाही
        origin = "https://nagariseva.local/",
        printJobName = "Nagari_Seva_Niyam_1981",
    )
}
