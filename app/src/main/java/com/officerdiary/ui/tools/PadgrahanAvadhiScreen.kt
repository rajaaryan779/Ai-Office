package com.officerdiary.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoveDown
import androidx.compose.runtime.Composable
import androidx.navigation.NavController

/**
 * पदग्रहण अवधी — joining-time calculator for Maharashtra government employees
 * (assets/padgrahan_avadhi.html), hosted as-is in a WebView.
 *
 * The page is self-contained: it keeps no state of its own, so it needs neither the
 * window.storage shim nor a print bridge — only the WebView host.
 */
@Composable
fun PadgrahanAvadhiScreen(navController: NavController) {
    WebToolScreen(
        navController = navController,
        titleMr = "पदग्रहण अवधी",
        icon = Icons.Filled.MoveDown,
        asset = "padgrahan_avadhi.html",
        origin = "https://padgrahan.local/",
        printJobName = "Padgrahan_Avadhi",
    )
}
