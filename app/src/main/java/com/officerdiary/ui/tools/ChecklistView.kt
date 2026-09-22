package com.officerdiary.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.tools.ChecklistSection
import com.officerdiary.util.XlsxExporter

/**
 * Reusable interactive checklist screen — tappable items with a progress counter and an
 * XLSX export. Shared by the construction-audit and medical-bill checklists.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChecklistView(
    navController: NavController,
    title: String,
    subtitle: String,
    sections: List<ChecklistSection>,
    icon: ImageVector,
    exportFileName: String,
    exportSheet: String,
    /** Optional extra content rendered above the checklist sections (e.g. a GR list). */
    preSections: (LazyListScope.() -> Unit)? = null,
) {
    val checked = remember { mutableStateMapOf<String, Boolean>() }
    val total = sections.sumOf { it.items.size }
    val done = checked.count { it.value }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(stringResource(R.string.audit_progress, done, total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                Text(subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            preSections?.invoke(this)
            items(sections) { section ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(section.titleMr,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.padding(top = 2.dp))
                        section.items.forEachIndexed { idx, itemText ->
                            val key = "${section.id}:$idx"
                            val isChecked = checked[key] ?: false
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Checkbox(checked = isChecked, onCheckedChange = { checked[key] = it })
                                Text(
                                    text = itemText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f).padding(top = 12.dp),
                                )
                            }
                        }
                    }
                }
            }
            item {
                val ctx = LocalContext.current
                ExportExcelButton {
                    val rows = buildList {
                        add(listOf(XlsxExporter.header(title)))
                        add(listOf(XlsxExporter.text(ctx.getString(R.string.audit_progress, done, total))))
                        add(emptyList())
                        sections.forEach { section ->
                            add(listOf(XlsxExporter.header(section.titleMr)))
                            section.items.forEachIndexed { idx, itemText ->
                                val mark = if (checked["${section.id}:$idx"] == true) "✓" else "☐"
                                add(listOf(XlsxExporter.text(mark), XlsxExporter.text(itemText)))
                            }
                            add(emptyList())
                        }
                    }
                    XlsxExporter.writeAndShare(ctx, exportFileName, exportSheet, rows)
                }
            }
            item { Spacer(Modifier.padding(bottom = 8.dp)) }
        }
    }
}
