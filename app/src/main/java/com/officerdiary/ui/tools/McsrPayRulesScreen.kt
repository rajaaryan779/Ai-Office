package com.officerdiary.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.runtime.Composable
import androidx.navigation.NavController

/**
 * म.ना.से. (वेतन) नियम, १९८१ — महाराष्ट्र नागरी सेवा (वेतन) नियम, संपूर्ण पुस्तिका
 * (Firebase Storage books/ — पूर्वी assets/mahanagari_seva_vetan_niyam_1981.html), जशीच्या तशी दाखवली जाते.
 *
 * पानाची स्वतःची अनुक्रमणिका व नियम-नेव्हिगेशन आहे; टूलबारवरील 🖨 मुद्रणासाठी Android
 * print framework वापरते. रजा नियमांसाठी पहा [McsrLeaveRulesScreen].
 */
@Composable
fun McsrPayRulesScreen(navController: NavController) {
    WebToolScreen(
        navController = navController,
        titleMr = "म.ना.से. (वेतन) नियम, १९८१",
        icon = Icons.Filled.MenuBook,
        asset = "mahanagari_seva_vetan_niyam_1981.html",
        remoteBook = true, // Firebase Storage books/ मधून — APK मध्ये नाही
        origin = "https://mnsevetan.local/",
        printJobName = "MNSE_Vetan_Niyam_1981",
    )
}
