package com.officerdiary.ui.tools

import android.widget.Toast
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import com.officerdiary.tools.KoshagarAakshep
import com.officerdiary.tools.KoshagarParipatrak
import com.officerdiary.util.PdfOpener
import java.io.File

private val K_BLUE = Color(0xFF17563A)
private val K_BLUE_BG = Color(0xFFDCF0E2)
private val K_AMBER = Color(0xFF8D6E00)

/**
 * कोषागार-उपकोषागार आक्षेप — the 22 देयक प्रकार under which treasury objections are raised,
 * with each type's तपासणी सूची opened from the bundled source document, plus the
 * दि. २४.०७.२०१५ परिपत्रक on the दक्षता to be taken while passing bills.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KoshagarAakshepScreen(navController: NavController) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("आक्षेप प्रकार", "परिपत्रक", "मूळ दस्तऐवज")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.FactCheck, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("कोषागार-उपकोषागार आक्षेप",
                            style = MaterialTheme.typography.titleMedium,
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
                0 -> TopicsTab(navController)
                1 -> ParipatrakTab()
                else -> SourceTab()
            }
        }
    }
}

// ── Tab 1: 22 आक्षेप प्रकार ─────────────────────────────────────────────────────

@Composable
private fun TopicsTab(navController: NavController) {
    val topics = KoshagarAakshep.TOPICS
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = K_BLUE_BG),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("आक्षेपांची देयक प्रकारानुसार यादी",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold, color = K_BLUE)
                    Text("List of Objections",
                        style = MaterialTheme.typography.labelSmall,
                        color = K_BLUE.copy(alpha = 0.8f))
                    Spacer(Modifier.height(6.dp))
                    Text("${topics.size} देयक प्रकार · एकूण ${KoshagarAakshep.TOTAL_OBJECTIONS} आक्षेप",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold, color = K_BLUE)
                    Spacer(Modifier.height(3.dp))
                    Text("प्रकारावर टॅप करा — त्या प्रकाराची तपासणी सूची (चेकलिस्ट) प्राधिकारासह उघडेल.",
                        style = MaterialTheme.typography.bodySmall,
                        color = K_BLUE.copy(alpha = 0.85f))
                }
            }
        }
        itemsIndexed(topics, key = { _, t -> t.srNo }) { idx, t ->
            Card(
                modifier = Modifier.fillMaxWidth()
                    .clickable { navController.navigate("aakshep/$idx") },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(color = MaterialTheme.colorScheme.primary, shape = CircleShape,
                        modifier = Modifier.size(34.dp)) {
                        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("${t.srNo}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.titleMr, style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold)
                        Text("${t.pageCount} पान · तपासणी सूची",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                    Surface(color = K_BLUE_BG, shape = RoundedCornerShape(8.dp)) {
                        Column(
                            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("${t.count}", style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold, color = K_BLUE)
                            Text("आक्षेप", style = MaterialTheme.typography.labelSmall,
                                color = K_BLUE.copy(alpha = 0.8f))
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
            }
        }
        item {
            Text("स्रोत: कोषागार-उपकोषागार आक्षेप संकलन — पृष्ठ १ वरील यादीनुसार. " +
                "प्रत्येक प्रकाराची तपासणी सूची मूळ दस्तऐवजातील पानांवरून जशीच्या तशी दाखवली जाते.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.padding(vertical = 8.dp))
        }
    }
}

// ── Tab 2: दि. २४.०७.२०१५ परिपत्रक ──────────────────────────────────────────────

@Composable
private fun ParipatrakTab() {
    val ctx = LocalContext.current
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
                    Text(KoshagarParipatrak.SUBJECT,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.height(5.dp))
                    listOf(KoshagarParipatrak.NUMBER, KoshagarParipatrak.DEPT,
                        KoshagarParipatrak.DATE, KoshagarParipatrak.READ).forEach {
                        Text(it, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                    }
                }
            }
        }
        item {
            Text(KoshagarParipatrak.PREAMBLE, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
        }
        item { SectionHead("अ) प्रशासकीय विभागांनी निधी वितरित करताना आदेशामध्ये समाविष्ट करावयाच्या बाबी") }
        itemsIndexed(KoshagarParipatrak.DEPARTMENT_CHECKS) { i, s -> CheckRow(i + 1, s, K_BLUE) }
        item { SectionHead("ब) कोषागारांनी घ्यावयाची दक्षता") }
        itemsIndexed(KoshagarParipatrak.TREASURY_CHECKS) { i, s -> CheckRow(i + 1, s, K_AMBER) }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = K_BLUE_BG),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(KoshagarParipatrak.CLOSING,
                    style = MaterialTheme.typography.bodySmall, color = K_BLUE,
                    modifier = Modifier.padding(12.dp))
            }
        }
        item {
            OutlinedButton(
                onClick = { PdfOpener.open(ctx, KoshagarAakshep.PDF_CIRCULAR) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("मूळ परिपत्रक उघडा (PDF)", fontWeight = FontWeight.SemiBold) }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun SectionHead(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun CheckRow(n: Int, text: String, accent: Color) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(11.dp)) {
            Surface(color = accent, shape = CircleShape, modifier = Modifier.size(22.dp)) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("$n", style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// ── Tab 3: मूळ दस्तऐवज ──────────────────────────────────────────────────────────

@Composable
private fun SourceTab() {
    val ctx = LocalContext.current
    val docs = listOf(
        Triple("उपकोषागार बिल ऑडिट — परिपत्रक दि. २४.०७.२०१५",
            "कोषागारात देयके पारित करताना घ्यावयाची दक्षता",
            KoshagarAakshep.PDF_CIRCULAR),
    )
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(docs) { (title, sub, asset) ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp))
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
                        OutlinedButton(onClick = { shareKoshAsset(ctx, asset) },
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
            Text("कोषागार-उपकोषागार आक्षेप संकलनातील सर्व २२ प्रकारांच्या तपासणी सूची " +
                "“आक्षेप प्रकार” टॅबमध्ये मराठी मजकूर स्वरूपात उपलब्ध आहेत — त्यामुळे मूळ स्कॅन " +
                "प्रत ॲपमध्ये ठेवलेली नाही.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

private fun shareKoshAsset(ctx: Context, asset: String) {
    try {
        val dir = File(ctx.cacheDir, "pdfs").apply { mkdirs() }
        val out = File(dir, asset)
        if (!out.exists() || out.length() == 0L) {
            ctx.assets.open("pdfs/$asset").use { i -> out.outputStream().use { i.copyTo(it) } }
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", out)
        ctx.startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }, "शेअर करा",
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (e: Exception) {
        // Asset copy / FileProvider / no-share-app failures all land here. Without
        // feedback the share button looked like it simply did nothing.
        android.util.Log.w("KoshagarAakshep", "share failed for $asset", e)
        Toast.makeText(ctx, "शेअर करता आले नाही", Toast.LENGTH_SHORT).show()
    }
}
