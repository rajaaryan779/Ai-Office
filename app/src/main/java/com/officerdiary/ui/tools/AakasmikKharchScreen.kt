package com.officerdiary.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.runtime.Composable
import androidx.navigation.NavController

/**
 * महाराष्ट्र आकस्मिक खर्च नियम, १९६५ — संपूर्ण पुस्तिका
 * (Firebase Storage books/ — पूर्वी assets/aakasmik_kharch_niyam_1965.html).
 */
@Composable
fun AakasmikKharchScreen(navController: NavController) {
    WebToolScreen(
        navController = navController,
        titleMr = "आकस्मिक खर्च नियम, १९६५",
        icon = Icons.Filled.ReceiptLong,
        asset = "aakasmik_kharch_niyam_1965.html",
        remoteBook = true, // Firebase Storage books/ मधून — APK मध्ये नाही
        origin = "https://aakasmik.local/",
        printJobName = "Aakasmik_Kharch_Niyam_1965",
    )
}
