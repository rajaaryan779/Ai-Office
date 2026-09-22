package com.officerdiary.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.runtime.Composable
import androidx.navigation.NavController

/**
 * Balance Sheet — ताळेबंद निर्मिती साधन (assets/talebandh_balance_sheet.html), hosted as-is.
 *
 * The page builds a ताळेबंद from देयता (liabilities) and मालमत्ता (assets) heads and prints it;
 * its in-page print button is routed to the Android print framework by the small bridge added at
 * the top of the page, and the toolbar 🖨 does the same.
 */
@Composable
fun BalanceSheetScreen(navController: NavController) {
    WebToolScreen(
        navController = navController,
        titleMr = "Balance Sheet",
        icon = Icons.Filled.Balance,
        asset = "talebandh_balance_sheet.html",
        origin = "https://talebandh.local/",
        printJobName = "Talebandh_Balance_Sheet",
    )
}
