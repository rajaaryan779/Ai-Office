package com.officerdiary.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.runtime.Composable
import androidx.navigation.NavController

/**
 * विभागीय चौकशी नियमपुस्तिका — परस्परसंवादी मार्गदर्शक
 * (Firebase Storage books/ — पूर्वी assets/enquiry_manual.html).
 *
 * चौकशीचे नमुने Excel मध्ये भरण्यासाठी पहा [VibhagiyaChaukashiScreen].
 */
@Composable
fun EnquiryManualScreen(navController: NavController) {
    WebToolScreen(
        navController = navController,
        titleMr = "विभागीय चौकशी नियमपुस्तिका",
        icon = Icons.Filled.Gavel,
        asset = "enquiry_manual.html",
        remoteBook = true, // Firebase Storage books/ मधून — APK मध्ये नाही
        origin = "https://enquirymanual.local/",
        printJobName = "Vibhagiya_Chaukashi_Niyampustika",
    )
}
