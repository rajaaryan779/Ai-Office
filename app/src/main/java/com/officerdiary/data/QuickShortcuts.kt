package com.officerdiary.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Elderly
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.SwapVerticalCircle
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.ui.graphics.vector.ImageVector

data class QuickShortcut(
    val id: String,
    val labelMr: String,
    val icon: ImageVector,
    val route: String,
)

val QuickShortcuts: List<QuickShortcut> = listOf(
    QuickShortcut("ai", "AI सहाय्यक", Icons.Filled.SmartToy, "chat"),
)

data class ToolShortcut(
    val id: String,
    val labelMr: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val route: String,
)

val DashboardTools: List<ToolShortcut> = listOf(
    ToolShortcut("payfix", "वेतन निश्चिती",
        androidx.compose.material.icons.Icons.Filled.SwapVerticalCircle, "payfix"),
    ToolShortcut("tax", "आयकर",
        androidx.compose.material.icons.Icons.Filled.Calculate, "tax"),
    ToolShortcut("da", "महागाई भत्ता",
        androidx.compose.material.icons.Icons.Filled.Percent, "da"),
    ToolShortcut("gpf", "GPF व्याज",
        androidx.compose.material.icons.Icons.Filled.Savings, "gpf"),
    ToolShortcut("gratuity", "उपदान",
        androidx.compose.material.icons.Icons.Filled.WorkHistory, "gratuity"),
    ToolShortcut("pension", "निवृत्तिवेतन",
        androidx.compose.material.icons.Icons.Filled.Elderly, "pension"),
)
