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
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import java.io.File

private const val XLSX_MIME =
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

/**
 * Generic screen for a bundled Excel workbook tool: an abstract (what the sheets are and how to
 * use them) plus Open / Share actions. The workbook keeps its own formulas, which recalculate in
 * Excel or Google Sheets.
 *
 * @param asset   file under assets/, e.g. "vibhagiya_chaukashi.xlsx"
 * @param outName file name the user sees when opening/sharing
 * @param sheets  sheet names, shown in the abstract
 * @param howTo   step lines for the "कसे वापरावे" card
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExcelToolScreen(
    navController: NavController,
    titleMr: String,
    icon: ImageVector,
    asset: String,
    outName: String,
    summaryMr: String,
    sheets: List<String>,
    howTo: List<String>,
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
            item {
                ExcelCard(titleMr) {
                    Text(summaryMr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
                    if (sheets.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        ExcelBullet("शीट्स: " + sheets.joinToString(" · "))
                    }
                }
            }
            if (howTo.isNotEmpty()) {
                item {
                    ExcelCard("कसे वापरावे") {
                        howTo.forEach { ExcelBullet(it) }
                    }
                }
            }
            item {
                Button(
                    onClick = { openOrShareXlsx(context, asset, outName, share = false) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("उघडा (Excel)", fontWeight = FontWeight.SemiBold)
                }
            }
            item {
                OutlinedButton(
                    onClick = { openOrShareXlsx(context, asset, outName, share = true) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.FileDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("शेअर करा / प्रत जतन करा", fontWeight = FontWeight.SemiBold)
                }
            }
            noteMr?.let {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("⚠  $it",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(12.dp))
                    }
                }
            }
            item {
                Text("टीप: उघडण्यासाठी Excel किंवा Google Sheets सारखे अ‍ॅप आवश्यक आहे.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = 4.dp))
            }
        }
    }
}

@Composable
private fun ExcelCard(title: String, content: @Composable () -> Unit) {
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
private fun ExcelBullet(text: String) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text("•  ", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
    }
}

/** Copy the bundled workbook to cache and open it (or the share sheet) via FileProvider. */
private fun openOrShareXlsx(context: Context, asset: String, outName: String, share: Boolean) {
    try {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val out = File(dir, outName)
        context.assets.open(asset).use { input -> out.outputStream().use { input.copyTo(it) } }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", out)
        val action = if (share) Intent.ACTION_SEND else Intent.ACTION_VIEW
        val intent = Intent(action).apply {
            if (share) {
                type = XLSX_MIME
                putExtra(Intent.EXTRA_STREAM, uri)
            } else {
                setDataAndType(uri, XLSX_MIME)
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, if (share) "शेअर करा" else "उघडा"))
    } catch (_: Throwable) {
        // Ignored: no handler app or copy failure; the user can install a spreadsheet app.
    }
}

/** विभागीय चौकशी अल्बम — case-wise and stage-wise departmental-enquiry tracker. */
@Composable
fun VibhagiyaChaukashiScreen(navController: NavController) {
    ExcelToolScreen(
        navController = navController,
        titleMr = "विभागीय चौकशी अल्बम",
        icon = Icons.Filled.Gavel,
        asset = "vibhagiya_chaukashi.xlsx",
        outName = "Vibhagiya_Chaukashi.xlsx",
        summaryMr = "विभागीय चौकशी प्रकरणांची प्रकरणनिहाय व टप्पानिहाय (१६ टप्पे) स्वयंचलित नोंदवही — " +
            "प्रत्येक प्रकरणाची मूलभूत माहिती, टप्प्यांच्या दिनांकासह प्रगती, अंतिम निकाल व एकत्रित डॅशबोर्ड.",
        sheets = listOf("सूचना", "टप्पा तपशील (Auto)", "प्रकरण मास्टर (Auto)", "डॅशबोर्ड (Auto)"),
        howTo = listOf(
            "\"टप्पा तपशील (Auto)\" पानावर प्रत्येक प्रकरण-टप्पा ओळीत स्थिती व दिनांक भरा.",
            "\"प्रकरण मास्टर (Auto)\" मधील पूर्ण झालेले टप्पे व चालू/पुढील टप्पा आपोआप अद्ययावत होतात.",
            "चौकशी बंद / हस्तांतरित झाल्यास प्रकरण मास्टरमध्ये स्थिती नोंदवा.",
            "अंतिम निकाल (दोषी / निर्दोष / अंशतः दोषी) व अंतिम आदेशाचा तपशील संबंधित रकान्यांत भरा.",
            "\"डॅशबोर्ड (Auto)\" वर सर्व प्रकरणांचा एकत्रित आढावा दिसतो.",
        ),
        noteMr = "टप्प्यांची यादी व मुदती म.ना.से. (शिस्त व अपील) नियम, १९७९ वरील सर्वसाधारण संदर्भासाठी " +
            "आहेत — प्रत्यक्ष प्रकरणात लागू नियम व शासन निर्णय पडताळून घ्यावेत.",
    )
}

/** सर्व बांधकाम पत्रक — automated civil-engineering works estimate. */
@Composable
fun SarvBandhkamPatrakScreen(navController: NavController) {
    ExcelToolScreen(
        navController = navController,
        titleMr = "सर्व बांधकाम पत्रक",
        icon = Icons.Filled.Engineering,
        asset = "sarv_bandhkam_patrak.xlsx",
        outName = "Sarv_Bandhkam_Patrak.xlsx",
        summaryMr = "स्थापत्य अभियांत्रिकी कामांचे स्वयंचलित अंदाजपत्रक — PWD, जिल्हा परिषद, पंचायत समिती, " +
            "नगरपरिषद, महानगरपालिका व वन विभाग या सर्व अंमलबजावणी यंत्रणांसाठी समान नमुना. फक्त पिवळ्या " +
            "घरात माहिती भरा; उर्वरित सर्व रक्कम सूत्राद्वारे आपोआप मोजली जाते.",
        sheets = listOf("मुखपृष्ठ", "सारांश", "CC रस्ता", "इतर रस्ता", "नाली बांधकाम",
            "समाजमंदिर-सभागृह", "कंपाउंड भिंत", "पेव्हर ब्लॉक", "तारेचे कुंपण", "ग्रीन जिम",
            "तांत्रिक मंजुरी प्रक्रिया"),
        howTo = listOf(
            "मुखपृष्ठावर अंमलबजावणी यंत्रणा, विभाग, गाव/वॉर्ड, कामाचे नाव, योजना व अंदाजपत्रक क्र. भरा.",
            "संबंधित कामाच्या पत्रकावर (उदा. CC रस्ता) फक्त पिवळ्या घरात परिमाण व दर भरा.",
            "प्रत्येक बाबीची रक्कम (परिमाण × दर) आपोआप मोजली जाते.",
            "\"सारांश\" पत्रकावर प्रत्येक कामाची एकूण रक्कम संबंधित पत्रकावरून आपोआप घेतली जाते.",
            "\"तांत्रिक मंजुरी प्रक्रिया\" पत्रकावर मान्यतेचे टप्पे दिले आहेत.",
        ),
        noteMr = "दर व रक्कम संबंधित विभागाच्या चालू दरसूची (DSR) व लागू शासन निर्णयानुसार पडताळून घ्याव्यात.",
    )
}

/** कृषी सहाय्यक पत्रक — automated agriculture works estimate. */
@Composable
fun KrishiSahayakPatrakScreen(navController: NavController) {
    ExcelToolScreen(
        navController = navController,
        titleMr = "कृषी सहाय्यक पत्रक",
        icon = Icons.Filled.Agriculture,
        asset = "krishi_sahayak_patrak.xlsx",
        outName = "Krishi_Sahayak_Patrak.xlsx",
        summaryMr = "कृषी विभागाच्या कामांचे स्वयंचलित अंदाजपत्रक — जलसंधारण, शेततळे, शेडनेट, कांदाचाळ, " +
            "गोदाम इ. कामांसाठी. गाव, लाभार्थी शेतकरी, गट क्र. व योजनेच्या तपशिलासह; फक्त पिवळ्या घरात " +
            "माहिती भरा, उर्वरित रक्कम आपोआप मोजली जाते.",
        sheets = listOf("मुखपृष्ठ", "सारांश", "जलसंधारण-नाला बांध", "शेततळे-विहीर",
            "शेडनेट-पॉलीहाऊस", "कांदाचाळ-शीतगृह", "गोदाम-गांडूळखत", "तांत्रिक मंजुरी प्रक्रिया"),
        howTo = listOf(
            "मुखपृष्ठावर गाव, तालुका, जिल्हा, लाभार्थी शेतकऱ्याचे नाव, गट/सर्व्हे क्र. व योजना भरा.",
            "संबंधित कामाच्या पत्रकावर फक्त पिवळ्या घरात परिमाण व दर भरा.",
            "प्रत्येक बाबीची रक्कम आपोआप मोजली जाते; \"सारांश\" पत्रकावर कामनिहाय एकूण खर्च दिसतो.",
            "\"तांत्रिक मंजुरी प्रक्रिया\" पत्रकावर मान्यतेचे टप्पे दिले आहेत.",
        ),
        noteMr = "दर व अनुदान मर्यादा संबंधित योजनेच्या अद्ययावत शासन निर्णयानुसार (GR) पडताळून घ्याव्यात.",
    )
}

/** आरक्षण बिंदुनामावली — 100-point roster generator by category. */
@Composable
fun AarakshanScreen(navController: NavController) {
    ExcelToolScreen(
        navController = navController,
        titleMr = "आरक्षण बिंदुनामावली",
        icon = Icons.Filled.Groups,
        asset = "aarakshan_bindunamavali.xlsx",
        outName = "Aarakshan_Bindunamavali.xlsx",
        summaryMr = "सर्व प्रवर्गनिहाय आरक्षण बिंदुनामावली — एकूण मंजूर पदसंख्या टाकल्यावर १०० बिंदूंचा " +
            "रोस्टर, प्रवर्गनिहाय बिंदू व दिव्यांग (RPWD ४%) क्षैतिज आरक्षण आपोआप तयार होते.",
        sheets = listOf("सूचना", "इनपुट-सारांश", "100-बिंदू रोस्टर (Auto)", "दिव्यांग सारांश (Auto)"),
        howTo = listOf(
            "\"इनपुट-सारांश\" पानावर पिवळ्या घरात (सेल C2) एकूण मंजूर पदसंख्या टाका.",
            "\"100-बिंदू रोस्टर (Auto)\" मध्ये बिंदू १ ते १०० चा प्रवर्ग आपोआप ठरतो.",
            "प्रत्येक बिंदूपुढील \"मंजूर पदसंख्येत समाविष्ट?\" स्तंभ पदसंख्येनुसार आपोआप ठरतो.",
            "\"दिव्यांग क्षैतिज\" स्तंभ RPWD Act, 2016 नुसार ४% निकषाप्रमाणे आपोआप गणला जातो.",
            "नाव, जात प्रवर्ग, नियुक्ती दिनांक हे रकाने प्रत्यक्ष उमेदवार निवडीनंतर कार्यालयाने भरावेत.",
            "गणन पद्धत: \"सर्वाधिक तूट\" (Largest-Remainder / cumulative-deficit) पद्धत.",
        ),
        noteMr = "ही संगणकीय पद्धत सर्वसाधारण, प्रमाणशीर व पारदर्शक गणनेसाठी आहे. प्रत्यक्ष शासकीय " +
            "भरतीकरिता वापरण्यापूर्वी लागू आरक्षण अधिनियम व शासन निर्णयांशी पडताळणी करावी.",
    )
}
