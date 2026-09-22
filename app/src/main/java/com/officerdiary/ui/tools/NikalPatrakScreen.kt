package com.officerdiary.ui.tools

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Grading
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import java.io.File

private const val NIKAL_XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
// Primary: CCE result workbook for 2025-26 with built-in formulas.
private const val NIKAL_2025 = "nikalpatr_2025_26.xlsx"
// Simpler earlier template.
private const val NIKAL_SIMPLE = "nikal_patrak.xlsx"

/**
 * प्राथमिक शिक्षक निकालपत्र — bundles the CCE (सातत्यपूर्ण सर्वंकष मूल्यमापन) result-sheet Excel
 * workbook (सन 2025-26) with built-in formulas and lets the teacher open it in a spreadsheet app
 * or share a copy. Marks are entered in the term sheets; totals, percentage, grade and the annual
 * result compute automatically.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NikalPatrakScreen(navController: NavController) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Grading, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("प्राथमिक शिक्षक निकालपत्र",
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
            // ── Abstract / overview ──
            item {
                NikalCard("निकालपत्र — CCE (सन 2025-26)") {
                    Text("सातत्यपूर्ण सर्वंकष मूल्यमापन (CCE) पद्धतीचे तयार निकालपत्र. ९ विषयांचे गुण " +
                        "प्रथम व द्वितीय सत्रात भरल्यावर वार्षिक निकाल सूत्राद्वारे आपोआप तयार होतो.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
                    Spacer(Modifier.height(8.dp))
                    NikalBullet("शीट्स: सूचना (Legend) · प्रथम सत्र · द्वितीय सत्र · वार्षिक निकालपत्र")
                    NikalBullet("विषय (९): मराठी, हिंदी, इंग्रजी, गणित, सा.विज्ञान/परि.अ., समाजशास्त्र, कला, " +
                        "कार्यानुभव, शा.शिक्षण व आरोग्य")
                    NikalBullet("प्रत्येक विषय: आकारिक (६०) + संकलित (४०) = एकूण (१००); कमाल एकूण = ९०० (९ × १००)")
                }
            }
            // ── How to use ──
            item {
                NikalCard("कसे वापरावे") {
                    NikalBullet("फक्त पिवळ्या (Yellow) सेल्समध्ये गुण भरा — आकारिक व संकलित; मूळ नोंदवहीतून पडताळा.")
                    NikalBullet("एकूण, टक्केवारी व श्रेणी हे स्तंभ सूत्राद्वारे आपोआप मोजले जातात — बदलू नका.")
                    NikalBullet("प्रथम व द्वितीय सत्र भरल्यावर 'वार्षिक निकालपत्र' शीट आपोआप अद्ययावत होते " +
                        "(वार्षिक = दोन सत्रांची सरासरी).")
                    NikalBullet("विद्यार्थ्यांची नावे मूळ हजेरीपटाशी पडताळा व उर्वरित ओळी भरा.")
                }
            }
            // ── Grade criteria ──
            item {
                NikalCard("श्रेणी निकष (Grade)") {
                    NikalBullet("अ-१ : ९१-१००%   ·   अ-२ : ८१-९०%   ·   ब-१ : ७१-८०%")
                    NikalBullet("ब-२ : ६१-७०%   ·   क-१ : ५१-६०%   ·   क-२ : ४१-५०%")
                    NikalBullet("ड : ३३-४०%   ·   इ-१ : २१-३२%   ·   इ-२ : २०% किंवा कमी")
                }
            }

            // ── Primary: 2025-26 formula workbook ──
            item {
                Button(
                    onClick = { openOrShareNikal(context, NIKAL_2025, "Nikalpatr_2025-26.xlsx", share = false) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("निकालपत्र उघडा (सन 2025-26, सूत्रांसह)", fontWeight = FontWeight.SemiBold)
                }
            }
            item {
                OutlinedButton(
                    onClick = { openOrShareNikal(context, NIKAL_2025, "Nikalpatr_2025-26.xlsx", share = true) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.FileDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("शेअर करा / प्रत जतन करा", fontWeight = FontWeight.SemiBold)
                }
            }
            // ── Secondary: simpler template ──
            item {
                OutlinedButton(
                    onClick = { openOrShareNikal(context, NIKAL_SIMPLE, "Nikal_Patrak.xlsx", share = false) },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("साधा निकाल नमुना उघडा (जुना)")
                }
            }
            item {
                Text("टीप: उघडण्यासाठी Excel किंवा Google Sheets सारखे अ‍ॅप आवश्यक आहे. सूत्रे या अ‍ॅप्समध्ये " +
                    "आपोआप पुन्हा मोजली जातात.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = 4.dp))
            }
        }
    }
}

@Composable
private fun NikalCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
private fun NikalBullet(text: String) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text("•  ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
    }
}

/** Copy a bundled template to cache and open it (or the share sheet) via FileProvider. */
private fun openOrShareNikal(context: Context, asset: String, outName: String, share: Boolean) {
    try {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val out = File(dir, outName)
        context.assets.open(asset).use { input -> out.outputStream().use { input.copyTo(it) } }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", out)
        val action = if (share) Intent.ACTION_SEND else Intent.ACTION_VIEW
        val intent = Intent(action).apply {
            if (share) {
                type = NIKAL_XLSX_MIME
                putExtra(Intent.EXTRA_STREAM, uri)
            } else {
                setDataAndType(uri, NIKAL_XLSX_MIME)
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, if (share) "शेअर करा" else "उघडा"))
    } catch (_: Throwable) {
        // Ignored: no handler app or copy failure; the user can install a spreadsheet app.
    }
}
