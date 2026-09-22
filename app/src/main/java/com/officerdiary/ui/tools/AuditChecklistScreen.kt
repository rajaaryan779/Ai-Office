package com.officerdiary.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.tools.AuditChecklist

@Composable
fun AuditChecklistScreen(navController: NavController) {
    ChecklistView(
        navController = navController,
        title = stringResource(R.string.audit_title),
        subtitle = stringResource(R.string.audit_subtitle),
        sections = AuditChecklist.SECTIONS,
        icon = Icons.Filled.Engineering,
        exportFileName = "Audit_Checklist",
        exportSheet = "Audit",
    )
}
