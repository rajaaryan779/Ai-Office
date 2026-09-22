package com.officerdiary.ui.tools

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Diversity3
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.tools.FixationPrefill

internal data class NgCategory(
    val labelMr: String,
    val subtitleMr: String,
    /**
     * Destination this category hands off to. Almost every category is fixed on the state pay
     * matrix, so "payfix" is the default; university teaching posts sit on the UGC academic
     * levels instead and go to the CAS tool.
     */
    val route: String = "payfix",
)

/*
 * राज्य शासनाची कार्यालये व त्यांतील पदे येथे पुन्हा दिलेली नाहीत — ती “वेतन निश्चिती”
 * साधनातील विभाग/पद निवडीत RPS-२०१९ अधिसूचनेनुसार (११० कार्यालये, ६,१०३ पदे) आधीच आहेत.
 * येथे फक्त स्थानिक स्वराज्य संस्था, महामंडळे व अनुदानित/अशासकीय आस्थापना.
 * जिल्हा परिषद शाळा “जिल्हा परिषद” प्रवर्गात, तर प्राध्यापक “प्राध्यापक CAS प्रगती” साधनात
 * येत असल्याने त्यांची पुनरावृत्ती टाळली आहे.
 */
private const val NG_STATE_MATRIX = "राज्य वेतन मॅट्रिक्स (S-स्तर) · सर्व प्रकार"
private const val NG_OWN_SCALE =
    "स्वतंत्र वेतनश्रेणी — संबंधित संस्थेच्या ठराव / शासन निर्णयानुसार; मूळ वेतन स्वतः भरा"

/*
 * विद्यापीठे. अध्यापकांची (प्राध्यापक / सहयोगी व सहायक प्राध्यापक) वेतननिश्चिती UGC (वेतन)
 * नियमावली २०१८ नुसार शैक्षणिक वेतनस्तर १० ते १५ मध्ये होते — ती “प्राध्यापक CAS प्रगती”
 * साधनात आहे. विद्यापीठांतील शिक्षकेतर कर्मचारी (कुलसचिव, उप-कुलसचिव, सहायक कुलसचिव,
 * अधीक्षक, लिपिक इ.) मात्र राज्य वेतन मॅट्रिक्सवरच निश्चित होतात.
 */
private const val NG_UNIV_NONTEACH =
    "शिक्षकेतर कर्मचारी — राज्य वेतन मॅट्रिक्स (S-स्तर); अध्यापकांसाठी UGC स्तर वापरा"
private const val NG_UNIV_TEACHING =
    "UGC शैक्षणिक वेतनस्तर १० ते १५ — “प्राध्यापक CAS प्रगती” साधन उघडेल"
private const val NG_CENTRAL_MATRIX =
    "केंद्रीय वेतन मॅट्रिक्स (७ वा केंद्रीय वेतन आयोग) — मूळ वेतन स्वतः भरा"

internal val NG_CATEGORIES = listOf(
    // ── स्थानिक स्वराज्य संस्था ──
    NgCategory("जिल्हा परिषद — सर्व कर्मचारी व शिक्षक", NG_STATE_MATRIX),
    NgCategory("पंचायत समिती — सर्व कर्मचारी व शिक्षक", NG_STATE_MATRIX),
    NgCategory("महानगरपालिका — सर्व कर्मचारी व शिक्षक", NG_STATE_MATRIX),
    NgCategory("नगरपालिका / नगरपरिषद — सर्व कर्मचारी व शिक्षक", NG_STATE_MATRIX),
    NgCategory("नगर पंचायत — सर्व कर्मचारी", NG_STATE_MATRIX),
    NgCategory("ग्रामपंचायत — ग्रामसेवक व कर्मचारी", NG_STATE_MATRIX),
    NgCategory("जिल्हा सैनिक बोर्ड", NG_STATE_MATRIX),
    NgCategory("कटक मंडळ (Cantonment Board)",
        "स्वतंत्र वेतनश्रेणी — कटक मंडळाच्या आदेशानुसार; मूळ वेतन स्वतः भरा"),

    // ── अनुदानित / अशासकीय शैक्षणिक आस्थापना ──
    NgCategory("अनुदानित विद्यालय / शाळा — शिक्षक व शिक्षकेतर", NG_STATE_MATRIX),
    NgCategory("अशासकीय विद्यालय / शाळा — शिक्षक व शिक्षकेतर", NG_STATE_MATRIX),
    NgCategory("आश्रमशाळा — शिक्षक व कर्मचारी", NG_STATE_MATRIX),
    NgCategory("अनुदानित / अशासकीय महाविद्यालय — शिक्षकेतर कर्मचारी",
        "राज्य वेतन मॅट्रिक्स (S-स्तर) · प्राध्यापकांसाठी “प्राध्यापक CAS प्रगती” साधन वापरा"),

    // ── विद्यापीठे ──
    NgCategory("विद्यापीठ / महाविद्यालय — अध्यापक (UGC वेतनश्रेणी)",
        NG_UNIV_TEACHING, route = "ugccas"),
    NgCategory("अकृषी राज्य सार्वजनिक विद्यापीठ — शिक्षकेतर कर्मचारी", NG_UNIV_NONTEACH),
    NgCategory("कृषी विद्यापीठ — शिक्षकेतर कर्मचारी", NG_UNIV_NONTEACH),
    NgCategory("आरोग्य विज्ञान विद्यापीठ — शिक्षकेतर कर्मचारी", NG_UNIV_NONTEACH),
    NgCategory("तंत्रशास्त्र विद्यापीठ — शिक्षकेतर कर्मचारी", NG_UNIV_NONTEACH),
    NgCategory("पशु व मत्स्य विज्ञान विद्यापीठ — शिक्षकेतर कर्मचारी", NG_UNIV_NONTEACH),
    NgCategory("संस्कृत विद्यापीठ — शिक्षकेतर कर्मचारी", NG_UNIV_NONTEACH),
    NgCategory("मुक्त विद्यापीठ — शिक्षकेतर कर्मचारी", NG_UNIV_NONTEACH),
    NgCategory("महिला विद्यापीठ — शिक्षकेतर कर्मचारी", NG_UNIV_NONTEACH),
    NgCategory("राष्ट्रीय विधी विद्यापीठ — शिक्षकेतर कर्मचारी", NG_UNIV_NONTEACH),
    NgCategory("क्रीडा विद्यापीठ — शिक्षकेतर कर्मचारी", NG_UNIV_NONTEACH),
    NgCategory("कौशल्य विद्यापीठ — शिक्षकेतर कर्मचारी", NG_UNIV_NONTEACH),
    NgCategory("अभिमत विद्यापीठ (Deemed) — सर्व कर्मचारी", NG_OWN_SCALE),
    NgCategory("खाजगी / स्वयं-अर्थसहाय्यित विद्यापीठ — सर्व कर्मचारी", NG_OWN_SCALE),
    NgCategory("केंद्रीय विद्यापीठ — सर्व कर्मचारी", NG_CENTRAL_MATRIX),

    // ── महामंडळे व इतर आस्थापना (स्वतंत्र वेतनश्रेणी) ──
    NgCategory("शासकीय महामंडळ / मंडळ (सर्व प्रकार)", NG_OWN_SCALE),
    NgCategory("एस.टी. महामंडळ (MSRTC)", NG_OWN_SCALE),
    NgCategory("महावितरण / महानिर्मिती / महापारेषण", NG_OWN_SCALE),
    NgCategory("MIDC / म्हाडा / सिडको", NG_OWN_SCALE),
    NgCategory("पाटबंधारे / जलसंपदा महामंडळ", NG_OWN_SCALE),
    NgCategory("कृषि उत्पन्न बाजार समिती / मार्केट यार्ड", NG_OWN_SCALE),
    NgCategory("सहकारी संस्था", NG_OWN_SCALE),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NonGovFixationScreen(navController: NavController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Diversity3, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.nongovfix_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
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
                Text(
                    text = stringResource(R.string.nongovfix_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            items(NG_CATEGORIES) { cat ->
                CategoryCard(cat) {
                    // Hand the category label to the full state fixation tool, which already
                    // covers every occasion + difference statement + Excel on the S-level matrix.
                    // The UGC tool works on its own academic levels and takes no prefill.
                    if (cat.route == "payfix") {
                        FixationPrefill.pending = FixationPrefill.Data(
                            level7th = 13, gradePay6th = 0, payBand6th = "",
                            deptMr = "", postMr = cat.labelMr,
                        )
                    }
                    navController.navigate(cat.route)
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(cat: NgCategory, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(cat.labelMr, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(cat.subtitleMr, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary)
        }
    }
}
