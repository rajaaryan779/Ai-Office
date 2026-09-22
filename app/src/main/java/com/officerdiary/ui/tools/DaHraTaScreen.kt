package com.officerdiary.ui.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.tools.DaHraTaTable
import com.officerdiary.tools.RateGroup
import com.officerdiary.util.XlsxExporter

private enum class DhtTab(val labelMr: String) {
    CALC("महागाई भत्ता गणक"),
    DA("महागाई भत्ता (DA)"),
    HRA("घरभाडे भत्ता (HRA)"),
    TA("प्रवास भत्ता (TA)"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaHraTaScreen(navController: NavController) {
    var tab by remember { mutableStateOf(DhtTab.CALC) }
    val groups = when (tab) {
        DhtTab.CALC -> emptyList()
        DhtTab.DA -> DaHraTaTable.daGroups()
        DhtTab.HRA -> DaHraTaTable.hraGroups()
        DhtTab.TA -> DaHraTaTable.taGroups()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.TableChart, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("DA HRA TA",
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DhtTab.entries.toList()) { t ->
                        FilterChip(
                            selected = tab == t,
                            onClick = { tab = t },
                            label = { Text(t.labelMr) },
                        )
                    }
                }
            }
            if (tab == DhtTab.CALC) {
                // महागाई भत्ता गणक — the DA calculator now lives inside this tool.
                // गणवेश / शिलाई-धुलाई भत्ता आता विषय (Topics) मध्ये "वर्ग ४ शिलाई व धुलाई भत्ता"
                // या फोल्डरमध्ये आहे — पहा com.officerdiary.data.LocalTopics.
                item { DaCalculatorEntryCard { navController.navigate("da") } }
            }

            groups.forEach { g ->
                item { RateGroupCard(g) }
            }

            if (groups.isNotEmpty()) item {
                val ctx = LocalContext.current
                ExportExcelButton {
                    val rows = buildList {
                        add(listOf(XlsxExporter.header("DA / HRA / TA दर तक्ता — ${tab.labelMr}")))
                        add(listOf(XlsxExporter.text(
                            "सूचना: दर सूचक आहेत; संबंधित शासन निर्णयानुसार पडताळणी करा.")))
                        groups.forEach { g ->
                            add(emptyList())
                            add(listOf(XlsxExporter.header(g.titleMr)))
                            add(listOf(
                                XlsxExporter.header("बाब"),
                                XlsxExporter.header("दर"),
                                XlsxExporter.header("शासन निर्णय"),
                            ))
                            g.rows.forEach { r ->
                                add(listOf(
                                    XlsxExporter.text(r.itemMr),
                                    XlsxExporter.text(r.rateMr),
                                    XlsxExporter.text(r.grMr),
                                ))
                            }
                            g.noteMr?.let { add(listOf(XlsxExporter.text("टीप: $it"))) }
                        }
                    }
                    XlsxExporter.writeAndShare(ctx, "DA_HRA_TA_Table", "DA HRA TA", rows)
                }
            }
            item {
                Text(
                    text = "मूळ शासन निर्णयांसाठी: Topics → 'घरभाडे,स्थानिक पूरकभत्ता' व " +
                        "'प्रवास भत्ता व कायम प्रवास भत्ता' विभाग पहा.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
            // पडताळणीची सूचना प्रत्येक टॅबच्या शेवटी — पूर्वी ती दर तक्त्यांच्या आधी वर येत
            // होती आणि खरा मजकूर खाली ढकलत होती.
            item { VerifyNoteCard() }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

/**
 * महागाई भत्ता गणक — entry into the DA calculator, which is now reached from inside this tool
 * instead of its own home tile.
 */
@Composable
private fun DaCalculatorEntryCard(onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Percent, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("महागाई भत्ता गणक",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                Text("मूळ वेतनावर DA, थकबाकी व महिनानिहाय फरक विवरणपत्र",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary)
        }
    }
}

/** Entry card for a bundled reference-document folder attached to this tool. */
@Composable
private fun DaFolderCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Folder, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun VerifyNoteCard() {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = "⚠  या तक्त्यातील दर सूचक आहेत. आकडेवारी अचूक असल्याचा दावा नाही. " +
                "प्रत्येक दराची आपआपल्या विभागाच्या संबंधित शासन निर्णयानुसार पडताळणी करावी.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Composable
private fun RateGroupCard(group: RateGroup) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(group.titleMr,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            // Header row.
            RateTableRow("बाब", "दर", "शासन निर्णय", header = true)
            group.rows.forEach { r ->
                RateTableRow(r.itemMr, r.rateMr, r.grMr)
            }
            group.noteMr?.let {
                Spacer(Modifier.height(6.dp))
                Text("ℹ  $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun RateTableRow(item: String, rate: String, gr: String, header: Boolean = false) {
    val weight = if (header) FontWeight.SemiBold else FontWeight.Normal
    val color = if (header) MaterialTheme.colorScheme.onSurface
    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(item, style = MaterialTheme.typography.bodySmall, fontWeight = weight,
            color = color, modifier = Modifier.weight(1.3f))
        Text(rate, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium,
            color = if (header) color else MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1.2f))
        Text(gr, style = MaterialTheme.typography.bodySmall, fontWeight = weight,
            color = color, modifier = Modifier.weight(1.3f))
    }
}
