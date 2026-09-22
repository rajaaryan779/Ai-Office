package com.officerdiary.ui.tools

import android.content.Intent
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import com.officerdiary.tools.NaisargikVadh
import com.officerdiary.tools.VaEn
import com.officerdiary.tools.VaRule
import com.officerdiary.tools.VittiyaAdhikar
import com.officerdiary.util.PdfOpener
import java.io.File

// Colour language for the calculator: base is neutral, सरळ वाढ green, चक्रवाढ amber.
private val CLR_BASE = Color(0xFF546E7A)
private val CLR_BASE_BG = Color(0xFFEDF3E4)
private val CLR_SIMPLE = Color(0xFF1B5E20)
private val CLR_SIMPLE_BG = Color(0xFFE8F5E9)
private val CLR_COMPOUND = Color(0xFF8D6E00)
private val CLR_COMPOUND_BG = Color(0xFFFFF8E1)
private val CLR_GROW = Color(0xFF17563A)

/**
 * वित्तीय अधिकार — मुंबई वित्तीय नियम १९५९ अंतर्गत प्रदान वित्तीय अधिकार.
 *
 * नियम tab: tap a मुंबई वित्तीय नियम number to open every financial power delegated under it.
 * गणक tab: applies the 5% नैसर्गिक वाढ of the दि.१९.०१.२०१६ GR to any sanctioned limit.
 * शासन निर्णय tab: the three source GRs, bundled offline.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VittiyaAdhikarScreen(navController: NavController) {
    var tab by remember { mutableIntStateOf(0) }
    // ५% नैसर्गिक वाढ गणक काढून टाकला — दि. ११.०८.२०२६ च्या शासन निर्णयाने ती वाढ निष्प्रभावित.
    val tabs = listOf("नियम", "शासन निर्णय")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("वित्तीय अधिकार",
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
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                tabs.forEachIndexed { i, t ->
                    Tab(selected = tab == i, onClick = { tab = i },
                        text = { Text(t, fontWeight = FontWeight.SemiBold) })
                }
            }
            when (tab) {
                0 -> RulesTab(navController)
                else -> GrTab()
            }
        }
    }
}

// ── Tab 1: मुंबई वित्तीय नियम १९५९ ──────────────────────────────────────────────

@Composable
private fun RulesTab(navController: NavController) {
    val groups = VittiyaAdhikar.BY_RULE

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("मुंबई वित्तीय नियम, १९५९",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.height(3.dp))
                    Text("वित्तीय अधिकार नियम पुस्तिका १९७८, भाग-पहिला, उपविभाग एक — " +
                        "नियम क्रमांकावर टॅप करून त्या नियमाखालील अधिकार पहा.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CLR_SIMPLE_BG),
                shape = RoundedCornerShape(12.dp),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("सुधारित मर्यादा — ${VittiyaAdhikar.GR_2026}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold, color = CLR_SIMPLE)
                    Spacer(Modifier.height(3.dp))
                    Text(VittiyaAdhikar.SUPERSESSION_NOTE,
                        style = MaterialTheme.typography.bodySmall, color = CLR_SIMPLE)
                }
            }
        }
        item {
            Text("नियम क्रमांक", style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        itemsIndexed(groups, key = { _, it -> it.first }) { idx, (ruleNo, rules) ->
            RuleGroupCard(
                ruleNo = ruleNo,
                rules = rules,
                onOpen = { navController.navigate("varule/$idx") },
            )
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun RuleGroupCard(
    ruleNo: String,
    rules: List<VaRule>,
    onOpen: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(10.dp),
            ) {
                Column(
                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("नियम", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
                    Text(ruleNo, style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("मुंबई वित्तीय नियम $ruleNo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold, maxLines = 2)
                Text("${rules.size} वित्तीय अधिकार · अ.क्र. " +
                    rules.joinToString(", ") { it.srNo },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            if (rules.any { it.hasMoneyLimit }) {
                // Theme token: CLR_GROW is a fixed dark teal, unreadable on the dark surface.
                Text("★", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        }
    }
}

// ── Tab 3: शासन निर्णय ──────────────────────────────────────────────────────────

private val GRS = listOf(
    Triple("★ सुधारित वित्तीय अधिकार — दि. ११ ऑगस्ट २०२६  (चालू)",
        "शा.नि. क्र. विअप्र-२०२६/प्र.क्र.२२/विनियम — उपविभाग एक ते पाच; परिच्छेद १३ अन्वये यापूर्वीचे सर्व आदेश निष्प्रभावित",
        "va_revised_2026.pdf"),
    Triple("वित्तीय अधिकार नियम — नैसर्गिक वाढ  (निष्प्रभावित)",
        "शा.नि. दि. १९.०१.२०१६ — प्रदान वित्तीय मर्यादेत दरवर्षी ५% वाढ",
        "va_naisargik_vadh_2016.pdf"),
    Triple("१७ एप्रिल २०१५ — वित्तीय अधिकार  (निष्प्रभावित)",
        "वित्तीय अधिकार नियम पुस्तिका १९७८, भाग-पहिला, उपविभाग एक ते पाच",
        "va_17_april_2015.pdf"),
    Triple("वित्त विभाग — दि. २०.०९.२०१९  (निष्प्रभावित)",
        "उपविभाग पाच, परिच्छेद १३४(१), १३४(२) व १३४(३) मधील सुधारणा",
        "va_vitta_vibhag_2019.pdf"),
)

@Composable
private fun GrTab() {
    val ctx = LocalContext.current
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(GRS) { (title, sub, asset) ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold)
                            Text(sub, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { PdfOpener.open(ctx, asset) },
                            modifier = Modifier.weight(1f)) {
                            Text("उघडा", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(onClick = { shareAsset(ctx, asset) },
                            modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Share, contentDescription = null,
                                modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("शेअर")
                        }
                    }
                }
            }
        }
        item {
            Text("हे तिन्ही शासन निर्णय ॲपसोबतच साठवलेले आहेत — इंटरनेटशिवाय उघडतात.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.padding(top = 6.dp))
        }
    }
}

private fun shareAsset(ctx: android.content.Context, asset: String) {
    try {
        val dir = File(ctx.cacheDir, "pdfs").apply { mkdirs() }
        val out = File(dir, asset)
        if (!out.exists() || out.length() == 0L) {
            ctx.assets.open("pdfs/$asset").use { i -> out.outputStream().use { i.copyTo(it) } }
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", out)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(intent, "शेअर करा")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        // Asset copy / FileProvider / no-share-app failures all land here. Without
        // feedback the share button looked like it simply did nothing.
        android.util.Log.w("VittiyaAdhikar", "share failed for $asset", e)
        android.widget.Toast.makeText(ctx, "शेअर करता आले नाही",
            android.widget.Toast.LENGTH_SHORT).show()
    }
}
