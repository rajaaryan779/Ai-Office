package com.officerdiary.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.tools.AnukampaChecklist

@Composable
fun AnukampaChecklistScreen(navController: NavController) {
    ChecklistView(
        navController = navController,
        title = stringResource(R.string.anukampa_title),
        subtitle = stringResource(R.string.anukampa_subtitle),
        sections = AnukampaChecklist.SECTIONS,
        icon = Icons.Filled.Groups,
        exportFileName = "Anukampa_Checklist",
        exportSheet = "Anukampa",
    )
}
