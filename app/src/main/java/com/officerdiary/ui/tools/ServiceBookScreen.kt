package com.officerdiary.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.runtime.Composable
import androidx.navigation.NavController

/**
 * सेवा पुस्तक — service-book scan album (assets/seva_pustak.html), section by section.
 * Scans are kept privately on the device in this tool's own IndexedDB store.
 */
@Composable
fun SevaPustakScreen(navController: NavController) {
    WebToolScreen(
        navController = navController,
        titleMr = "सेवा पुस्तक",
        icon = Icons.Filled.CollectionsBookmark,
        asset = "seva_pustak.html",
        origin = "https://sevapustak.local/",
    )
}

/**
 * अर्जित रजा — earned & medical leave auto-calculator (assets/arjit_raja.html).
 * Half-yearly credits (15 EL / 10 ML on 1 Jan & 1 Jul), leave taken, and the running balance.
 */
@Composable
fun ArjitRajaScreen(navController: NavController) {
    WebToolScreen(
        navController = navController,
        titleMr = "अर्जित रजा",
        icon = Icons.Filled.EventAvailable,
        asset = "arjit_raja.html",
        origin = "https://arjitraja.local/",
    )
}
