package com.officerdiary.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.tools.CollegeGrantChecklist

@Composable
fun CollegeGrantChecklistScreen(navController: NavController) {
    ChecklistView(
        navController = navController,
        title = stringResource(R.string.collegegrant_title),
        subtitle = stringResource(R.string.collegegrant_subtitle),
        sections = CollegeGrantChecklist.SECTIONS,
        icon = Icons.Filled.School,
        exportFileName = "College_Grant_Checklist",
        exportSheet = "Grant",
    )
}
