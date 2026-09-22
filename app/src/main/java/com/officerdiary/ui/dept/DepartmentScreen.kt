package com.officerdiary.ui.dept

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.data.MaharashtraDepartments
import com.officerdiary.ui.topics.TopicsScreen

@Composable
fun DepartmentScreen(navController: NavController, deptId: String) {
    val dept = MaharashtraDepartments.firstOrNull { it.id == deptId }
    if (dept == null) {
        // Without an app bar this error state was a dead end: no back arrow, so the only
        // way out was the system gesture.
        Column(Modifier.fillMaxSize()) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            }
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.dept_not_found),
                    style = MaterialTheme.typography.titleMedium)
            }
        }
        return
    }
    TopicsScreen(navController = navController, deptNameMr = dept.nameMr)
}
