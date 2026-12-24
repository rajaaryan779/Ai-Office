package com.officerdiary.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.runtime.Composable
import androidx.navigation.NavController

/**
 * महाराष्ट्र कोषागार नियम, १९६८ व कोषागार नियमपुस्तिका — दोन्ही ग्रंथ एकाच शोधता येणाऱ्या
 * संचात (Firebase Storage books/ — पूर्वी assets/kosagar_niyam.html).
 *
 * खंड-१ मूळ नियम नियम-क्रमांकानुसार, तर नियमपुस्तिका प्रकरण व परिच्छेद-क्रमांकानुसार दाखवते.
 * कोषागार-उपकोषागार आक्षेपांसाठी पहा [KoshagarAakshepScreen].
 */
@Composable
fun KoshagarNiyamScreen(navController: NavController) {
    WebToolScreen(
        navController = navController,
        titleMr = "कोषागार नियम व नियमपुस्तिका",
        icon = Icons.Filled.AccountBalance,
        asset = "kosagar_niyam.html",
        remoteBook = true, // Firebase Storage books/ मधून — APK मध्ये नाही
        origin = "https://koshagarniyam.local/",
        printJobName = "Koshagar_Niyam_1968",
    )
}
