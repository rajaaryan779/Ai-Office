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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.tools.AakshepCheck
import com.officerdiary.tools.AakshepChecklists
import com.officerdiary.tools.KoshagarAakshep
import com.officerdiary.util.PdfOpener

private val A_TEAL = Color(0xFF17563A)
private val A_TEAL_BG = Color(0xFFDCF0E2)

/**
 * तपासणी सूची for one देयक प्रकार, as native Marathi text in the source document's own
 * three-column layout — अ.क्र. | तपासणी बाब | प्राधिकार.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AakshepTopicScreen(navController: NavController, index: Int) {
    val ctx = LocalContext.current
    val topics = KoshagarAakshep.TOPICS
    val topic = topics[index.coerceIn(0, topics.size - 1)]
    val checks = AakshepChecklists.BY_TOPIC[topic.srNo].orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("${topic.srNo}. ${topic.titleMr}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold, maxLines = 2)
                        Text("${topic.count} आक्षेप · तपासणी सूची",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (topic.noteMr.isNotBlank()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(topic.noteMr, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(12.dp))
                    }
                }
            }

            if (checks.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = A_TEAL_BG),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("या प्रकाराची तपासणी सूची मूळ संकलनात उपलब्ध नाही.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold, color = A_TEAL,
                            modifier = Modifier.padding(14.dp))
                    }
                }
            } else {
                item { ChecklistHeader() }
                items(checks, key = { it.srNo }) { c -> CheckRowText(c) }
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("एकूण ${checks.size} बाबी · स्रोत: कोषागार-उपकोषागार आक्षेप संकलन. " +
                        "प्राधिकार स्तंभातील नियम / शासन निर्णय मूळ दस्तऐवजाप्रमाणे जसेच्या तसे.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ChecklistHeader() {
    Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(8.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text("अ.क्र.", style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.width(44.dp))
            Text("तपासणी बाब", style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.weight(1f))
            Text("प्राधिकार", style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary,
                textAlign = TextAlign.End, modifier = Modifier.width(96.dp))
        }
    }
}

@Composable
private fun CheckRowText(c: AakshepCheck) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp)) {
            // Theme token: A_TEAL is a fixed dark teal paired elsewhere with A_TEAL_BG;
            // here it sits on the theme surface, so it disappeared in dark mode.
            Text(c.srNo, style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(44.dp))
            Text(c.itemMr, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f))
            Text(c.authorityMr.ifBlank { "—" },
                style = MaterialTheme.typography.labelSmall,
                color = if (c.authorityMr.isBlank())
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End, modifier = Modifier.width(96.dp))
        }
    }
}

