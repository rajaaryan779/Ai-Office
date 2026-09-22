package com.officerdiary.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.tools.VaRule
import com.officerdiary.tools.VittiyaAdhikar

private val D_GREEN = Color(0xFF1B5E20)
private val D_AMBER = Color(0xFF8D6E00)
private val D_AMBER_BG = Color(0xFFFFF8E1)
private val D_BLUE = Color(0xFF0F5C32)
private val D_BLUE_BG = Color(0xFFDCF0E2)

/**
 * एका मुंबई वित्तीय नियमाखाली प्रदान करण्यात आलेले सर्व वित्तीय अधिकार — मर्यादा
 * दि. ११.०८.२०२६ च्या सुधारित शासन निर्णयानुसार.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaRuleDetailScreen(navController: NavController, index: Int) {
    val groups = VittiyaAdhikar.BY_RULE
    val safe = index.coerceIn(0, groups.size - 1)
    val (ruleNo, rules) = groups[safe]

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Gavel, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("नियम $ruleNo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold)
                            Text("मुंबई वित्तीय नियम, १९५९",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
                        }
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
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = D_BLUE_BG),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("मुंबई वित्तीय नियम, १९५९ — नियम क्रमांक $ruleNo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold, color = D_BLUE)
                        Spacer(Modifier.height(6.dp))
                        Text("${rules.size} वित्तीय अधिकार · अ.क्र. " +
                            rules.joinToString(", ") { it.srNo },
                            style = MaterialTheme.typography.bodySmall,
                            color = D_BLUE.copy(alpha = 0.8f))
                    }
                }
            }

            items(rules, key = { it.srNo }) { r -> PowerCard(r) }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("आधार", style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(VittiyaAdhikar.GR_2026,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold)
                        Text("वित्तीय अधिकार नियम पुस्तिका १९७८, भाग-पहिला, उपविभाग एक",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(8.dp))
                        // Theme token: D_AMBER is a fixed dark amber meant for a light
                        // background, and this Card follows the theme.
                        Text(VittiyaAdhikar.SUPERSESSION_NOTE,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun PowerCard(r: VaRule) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(8.dp)) {
                    Text("अ.क्र. ${r.srNo}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text("नियम ${r.ruleNo}", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f))
                if (r.renumbered) {
                    Surface(color = D_AMBER_BG, shape = RoundedCornerShape(6.dp)) {
                        Text("पूर्वी अ.क्र. ${r.oldSrNo}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold, color = D_AMBER,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(r.titleMr, style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium)

            Spacer(Modifier.height(10.dp))
            Text("सक्षम प्राधिकारी व प्रदान मर्यादा",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            r.authorities.forEach { a ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(a.authorityMr, style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(a.limitMr, style = MaterialTheme.typography.bodySmall,
                            // Theme token: D_GREEN is a fixed dark green with no matching
                            // light background here, so it vanished on the dark surface.
                            color = if (a.baseAmount != null) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                            textAlign = TextAlign.End, modifier = Modifier.weight(1.15f))
                    }
                }
            }

            if (r.noteMr.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text("अटी", style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(r.noteMr, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
            }
        }
    }
}
