package com.officerdiary.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Savings
import androidx.compose.runtime.Composable
import androidx.navigation.NavController

/**
 * महाराष्ट्र सर्वसाधारण भविष्य निर्वाह निधी नियम — मार्गदर्शक
 * (Firebase Storage books/ — पूर्वी assets/gpf_niyam_margdarshak.html). GPF व्याज गणकासाठी पहा [GpfCalculatorScreen].
 */
@Composable
fun GpfNiyamScreen(navController: NavController) {
    WebToolScreen(
        navController = navController,
        titleMr = "GPF नियम मार्गदर्शक",
        icon = Icons.Filled.Savings,
        asset = "gpf_niyam_margdarshak.html",
        remoteBook = true, // Firebase Storage books/ मधून — APK मध्ये नाही
        origin = "https://gpfniyam.local/",
        printJobName = "GPF_Niyam_Margdarshak",
    )
}
