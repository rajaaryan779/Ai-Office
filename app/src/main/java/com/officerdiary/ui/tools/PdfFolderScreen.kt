package com.officerdiary.ui.tools

import android.content.Context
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import com.officerdiary.util.PdfOpener
import java.io.File

/** One bundled reference document inside a folder. */
data class FolderDoc(
    val titleMr: String,
    val subtitleMr: String,
    /** File name under assets/pdfs/. */
    val asset: String,
)

/**
 * A simple document folder — a titled screen listing bundled reference PDFs, each of which can be
 * opened in a PDF viewer or shared. Used for the statutory / circular collections attached to the
 * individual tools (कायदा व नियम, विमाछत्र, हालचाल नोंदवही …).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfFolderScreen(
    navController: NavController,
    titleMr: String,
    subtitleMr: String,
    icon: ImageVector,
    docs: List<FolderDoc>,
    noteMr: String? = null,
) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(titleMr,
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
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (subtitleMr.isNotBlank()) {
                item {
                    Text(subtitleMr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                }
            }
            items(docs) { d -> DocCard(d, context) }
            noteMr?.let {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp))
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun DocCard(d: FolderDoc, context: Context) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { PdfOpener.open(context, d.asset) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(d.titleMr, style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold)
                    Text(d.subtitleMr, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.Button(
                    onClick = { PdfOpener.open(context, d.asset) },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("उघडा") }
                androidx.compose.material3.OutlinedButton(
                    onClick = { sharePdf(context, d.asset) },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.FileDownload, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("शेअर")
                }
            }
        }
    }
}

/** Copy the bundled PDF to cache and hand it to the share sheet. */
private fun sharePdf(context: Context, asset: String) {
    try {
        val out = File(context.cacheDir, "pdfs/$asset").apply { parentFile?.mkdirs() }
        if (!out.exists() || out.length() == 0L) {
            context.assets.open("pdfs/$asset").use { input ->
                out.outputStream().use { input.copyTo(it) }
            }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", out)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "शेअर करा"))
    } catch (_: Throwable) {
        // Ignored: no handler app or copy failure.
    }
}

// ── Concrete folders ────────────────────────────────────────────────────────

/** कायदा व नियम — the statutory basis of local-fund audit. */
@Composable
fun LocalFundLawScreen(navController: NavController) {
    PdfFolderScreen(
        navController = navController,
        titleMr = "कायदा व नियम",
        subtitleMr = "स्थानिक निधी लेखापरीक्षेचा वैधानिक आधार — मूळ अधिनियम व नियम.",
        icon = Icons.Filled.Folder,
        docs = listOf(
            FolderDoc(
                "महाराष्ट्र स्थानिक निधी लेखापरीक्षा अधिनियम, १९३०",
                "मुंबई अधिनियम क्र. २५ / १९३० — दि. २५.०४.२०१३ पर्यंत सुधारित",
                "local_fund_audit_act_1930.pdf",
            ),
            FolderDoc(
                "मुंबई स्थानिक निधी लेखापरीक्षा नियम, १९३१",
                "दि. ३१.१२.१९९१ पर्यंत सुधारित — नमुना १ ते ७ सह",
                "local_fund_audit_rules_1931.pdf",
            ),
        ),
        noteMr = "स्रोत: महाराष्ट्र शासन, विधि व न्याय विभाग / वित्त विभाग यांची अधिकृत प्रकाशने.",
    )
}

/*
 * विमाछत्र, कुटुंब निवृत्तिवेतन व वेतनवाढ आता विषय (Topics) मध्ये आहेत — पहा
 * com.officerdiary.data.LocalTopics (local_vimachatra, local_kutumbnivrutti,
 * local_kalpanik_vetanvadh_2025). तीच PDF तिथून उघडतात, त्यामुळे ती स्वतंत्र
 * साधन-फोल्डर राहिलेली नाहीत.
 */

/*
 * गणवेश / शिलाई-धुलाई भत्ता आता विषय (Topics) मध्ये "वर्ग ४ शिलाई व धुलाई भत्ता" या
 * बंडल केलेल्या फोल्डरमध्ये आहे — पहा com.officerdiary.data.LocalTopics. ते आता
 * स्वतंत्र साधन-फोल्डर राहिलेले नाही.
 */

/*
 * हालचाल नोंदवही now lives in the विषय (Topics) tab as a bundled topic — see
 * com.officerdiary.data.LocalTopics. It is no longer a tool folder.
 */
