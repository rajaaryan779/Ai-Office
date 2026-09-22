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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.tools.GstIncomeTax
import com.officerdiary.tools.TdsReturn
import com.officerdiary.tools.TdsSection

private val C_GST = Color(0xFF17563A)
private val C_GST_BG = Color(0xFFDCF0E2)
private val C_IT = Color(0xFF0F5C32)
private val C_IT_BG = Color(0xFFD6F0DE)
private val C_WARN = Color(0xFF8D6E00)
private val C_WARN_BG = Color(0xFFFFF8E1)
private val C_NET = Color(0xFF1B5E20)

/**
 * GST-Income Tax — शासकीय देयकातून करावयाच्या दोन स्रोतकपाती:
 * GST TDS (CGST कलम ५१ — २%) व आयकर TDS (कलम १९४क — १% / २%).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GstIncomeTaxScreen(navController: NavController) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("गणक", "GST कपात", "आयकर कपात", "TDS विवरणपत्र", "ITR प्रपत्रे")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("GST-Income Tax",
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
                0 -> CalcTab()
                1 -> GstTab()
                2 -> ItTab()
                3 -> TdsReturnTab()
                else -> ItrTab()
            }
        }
    }
}

// ── गणक ────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalcTab() {
    var amountText by remember { mutableStateOf("") }
    var interState by remember { mutableStateOf(false) }
    var itRate by remember { mutableStateOf(2.0) }

    val amount = amountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val d = GstIncomeTax.compute(amount, interState, itRate)

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("एकाच देयकावरील दोन्ही कपाती एकत्र मोजा — GST कलम ५१ (२%) व आयकर कलम १९४क.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
        }
        item {
            ToolNumberField(
                label = "देयकाची रक्कम (GST वगळून) ₹",
                value = amountText,
                onChange = { amountText = it },
            )
        }
        item {
            Text("पुरवठ्याचा प्रकार", style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = !interState, onClick = { interState = false },
                        label = { Text("राज्यांतर्गत (१% + १%)") })
                }
                item {
                    FilterChip(selected = interState, onClick = { interState = true },
                        label = { Text("आंतरराज्य (२% IGST)") })
                }
            }
        }
        item {
            Text("आयकर कपातीचा दर — कलम १९४क", style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = itRate == 1.0, onClick = { itRate = 1.0 },
                        label = { Text("१% — वैयक्तिक / HUF") })
                }
                item {
                    FilterChip(selected = itRate == 2.0, onClick = { itRate = 2.0 },
                        label = { Text("२% — कंपनी / संस्था") })
                }
                item {
                    FilterChip(selected = itRate == 0.0, onClick = { itRate = 0.0 },
                        label = { Text("कपात नाही") })
                }
            }
        }

        item {
            AmtCard("GST स्रोतकपात — कलम ५१", d.gstTds, C_GST, C_GST_BG,
                if (!d.gstApplicable)
                    "करारमूल्य ₹२,५०,००० पेक्षा अधिक नाही — कपात लागू नाही"
                else if (interState) "२% IGST = ₹${inr(d.igst)}"
                else "१% CGST ₹${inr(d.cgst)} + १% SGST ₹${inr(d.sgst)}")
        }
        item {
            AmtCard("आयकर स्रोतकपात — कलम १९४क", d.itTds, C_IT, C_IT_BG,
                "${fmtRate(d.itRatePct)}% × ₹${inr(d.billAmount)}")
        }
        item {
            AmtCard("निव्वळ देय रक्कम", d.netPayable, C_NET, Color(0xFFE8F5E9),
                "₹${inr(d.billAmount)} − GST ₹${inr(d.gstTds)} − आयकर ₹${inr(d.itTds)}")
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = C_WARN_BG),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(GstIncomeTax.VERIFY_NOTE,
                    style = MaterialTheme.typography.bodySmall, color = C_WARN,
                    modifier = Modifier.padding(12.dp))
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun AmtCard(title: String, amount: Long, fg: Color, bg: Color, sub: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = bg),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold, color = fg)
            Text("₹${inr(amount)}", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold, color = fg)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.85f))
        }
    }
}

// ── GST कपात ───────────────────────────────────────────────────────────────

@Composable
private fun GstTab() {
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = C_GST_BG),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("वस्तू व सेवा कर — स्रोतकपात (GST TDS)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold, color = C_GST)
                    Text("केंद्रीय वस्तू व सेवा कर अधिनियम, २०१७ — कलम ५१ व २४(vi)",
                        style = MaterialTheme.typography.labelSmall, color = C_GST)
                    Spacer(Modifier.height(6.dp))
                    Text("दर २% · मर्यादा ₹२,५०,०००",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = C_GST)
                }
            }
        }
        items(GstIncomeTax.GST_RULES) { (k, v) -> RuleRow(k, v, C_GST) }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

// ── आयकर कपात ──────────────────────────────────────────────────────────────

@Composable
private fun ItTab() {
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = C_IT_BG),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("आयकर — स्रोतकपात (TDS)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold, color = C_IT)
                    Text("आयकर अधिनियम, १९६१ — कलमनिहाय दर व मर्यादा",
                        style = MaterialTheme.typography.labelSmall, color = C_IT)
                }
            }
        }
        items(GstIncomeTax.IT_SECTIONS) { s -> SectionCard(s) }
        item {
            Text("मुदती व विवरणपत्रे", style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp))
        }
        items(GstIncomeTax.IT_RULES) { (k, v) -> RuleRow(k, v, C_IT) }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = C_WARN_BG),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(GstIncomeTax.VERIFY_NOTE + " वेतनावरील प्रत्यक्ष कर गणनेसाठी " +
                    "“Income Tax Form No. 16” हे साधन वापरा.",
                    style = MaterialTheme.typography.bodySmall, color = C_WARN,
                    modifier = Modifier.padding(12.dp))
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

// ── ITR प्रपत्रे ────────────────────────────────────────────────────────────

@Composable
private fun ItrTab() {
    // स्वयंचलित निवडीसाठी उत्तरे
    var business by remember { mutableStateOf(false) }
    var presumptive by remember { mutableStateOf(false) }
    var capGains by remember { mutableStateOf(false) }
    var multiHouse by remember { mutableStateOf(false) }
    var foreign by remember { mutableStateOf(false) }
    var above50 by remember { mutableStateOf(false) }
    var director by remember { mutableStateOf(false) }
    var nonRes by remember { mutableStateOf(false) }
    var showEn by remember { mutableStateOf(false) }

    val (form, why) = GstIncomeTax.suggestItr(
        business, presumptive, capGains, multiHouse, foreign, above50, director, nonRes)

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            // Theme token: this heading sits on the plain screen background, not on C_IT_BG.
            Text("तुमच्यासाठी कोणते ITR प्रपत्र? — लागू असलेल्या बाबी निवडा",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        item {
            Column {
                CheckRow("व्यवसाय / धंद्यापासून उत्पन्न आहे", business) { business = it }
                if (business) {
                    CheckRow("अनुमानित उत्पन्न योजना (४४एडी/४४एडीए/४४एई)", presumptive) { presumptive = it }
                }
                CheckRow("भांडवली लाभ (Capital Gains) आहे", capGains) { capGains = it }
                CheckRow("एकापेक्षा अधिक गृहमालमत्ता आहे", multiHouse) { multiHouse = it }
                CheckRow("परदेशी मालमत्ता / परदेशी उत्पन्न आहे", foreign) { foreign = it }
                CheckRow("एकूण उत्पन्न ₹५० लाखांपेक्षा अधिक आहे", above50) { above50 = it }
                CheckRow("कंपनीचे संचालक / अनुक्रमित नसलेले समभाग", director) { director = it }
                CheckRow("अनिवासी (NRI) किंवा RNOR आहे", nonRes) { nonRes = it }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = C_IT_BG),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("लागू प्रपत्र", style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold, color = C_IT)
                    Text(form, style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, color = C_IT)
                    Text(why, style = MaterialTheme.typography.bodySmall, color = C_IT)
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("सर्व प्रपत्रे", style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f))
                FilterChip(selected = showEn, onClick = { showEn = !showEn },
                    label = { Text(if (showEn) "English" else "मराठी") })
            }
        }
        items(GstIncomeTax.ITR_FORMS) { f -> ItrCard(f, showEn, highlight = f.code == form) }

        item {
            Text("मुदती — कलम १३९", style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp))
        }
        items(GstIncomeTax.ITR_DUE_DATES) { (mr, en, who) ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(11.dp)) {
                    Column(Modifier.width(96.dp)) {
                        // Theme tokens: the Surface above follows the theme, so a fixed
                        // C_IT here was unreadable in dark mode.
                        Text(mr, style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary)
                        Text(en, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f))
                    }
                    Text(who, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            Text("विलंब शुल्क, व्याज व पडताळणी", style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp))
        }
        items(GstIncomeTax.ITR_PENALTIES) { (k, v) -> RuleRow(k, v, C_IT) }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = C_WARN_BG),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(GstIncomeTax.ITR_VERIFY_NOTE,
                    style = MaterialTheme.typography.bodySmall, color = C_WARN,
                    modifier = Modifier.padding(12.dp))
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ItrCard(f: com.officerdiary.tools.ItrForm, showEn: Boolean, highlight: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (highlight) C_IT_BG else MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = C_IT, shape = RoundedCornerShape(8.dp)) {
                    Text(f.code, style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold, color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Spacer(Modifier.width(10.dp))
                if (f.aliasMr != "—") {
                    Text(if (showEn) f.aliasEn else f.aliasMr,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (f.forGovtEmployee) {
                    Surface(color = Color(0xFFE8F5E9), shape = RoundedCornerShape(6.dp)) {
                        Text("शासकीय कर्मचारी", style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold, color = C_NET,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            // Theme tokens: this card is only C_IT_BG when highlighted, so a fixed accent
            // here vanished against the themed surface on every non-highlighted card.
            Text("कोणासाठी", style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(if (showEn) f.whoEn else f.whoMr, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(6.dp))
            Text("कोणासाठी नाही", style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
            Text(if (showEn) f.notEn else f.notMr, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
        }
    }
}

@Composable
private fun SectionCard(s: TdsSection) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = C_IT, shape = RoundedCornerShape(8.dp)) {
                    Text("कलम ${s.code}", style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold, color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(s.titleMr, style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            LabelValue("दर", s.rateMr)
            LabelValue("मर्यादा", s.thresholdMr)
            if (s.noteMr.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(s.noteMr, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
        }
    }
}

@Composable
private fun LabelValue(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.width(64.dp))
        Text(value, style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f))
    }
}

// ── TDS विवरणपत्रे — नमुना 24Q व 27A ───────────────────────────────────────

/**
 * नमुना 24Q व 27A ची कार्यपद्धती, टप्प्याटप्प्याने.
 *
 * प्रत्येक नमुन्याचे कार्ड टॅप करून उघडते; आत उद्देश, कोणी भरावे, मुदत, क्रमवार कार्यपद्धती
 * आणि विलंब झाल्यास होणारी शास्ती दिसते.
 */
@Composable
private fun TdsReturnTab() {
    var openCode by remember { mutableStateOf(GstIncomeTax.TDS_RETURNS.first().code) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                "वेतनातून कापलेल्या कराचे त्रैमासिक विवरणपत्र व त्यासोबतचे नियंत्रण-पत्रक. " +
                    "नमुन्यावर टॅप करून संपूर्ण कार्यपद्धती पहा.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
            )
        }
        items(GstIncomeTax.TDS_RETURNS) { r ->
            TdsReturnCard(r, expanded = openCode == r.code) {
                openCode = if (openCode == r.code) "" else r.code
            }
        }
        item {
            Text(
                GstIncomeTax.TDS_RETURN_NOTE,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun TdsReturnCard(r: TdsReturn, expanded: Boolean, onToggle: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
        colors = CardDefaults.cardColors(
            containerColor = if (expanded) C_IT_BG else MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = C_IT, shape = RoundedCornerShape(8.dp)) {
                    Text(r.code, style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold, color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(r.titleMr, style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Text(r.purposeMr, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))

            if (expanded) {
                Spacer(Modifier.height(12.dp))
                TdsLine("कोणी भरावे", r.whoMr)
                TdsLine("मुदत", r.whenMr)

                Spacer(Modifier.height(10.dp))
                Text("कार्यपद्धती", style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold, color = C_IT)
                Spacer(Modifier.height(6.dp))
                r.stepsMr.forEachIndexed { i, step ->
                    Row(Modifier.padding(bottom = 6.dp)) {
                        Text("${i + 1}.", style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold, color = C_IT,
                            modifier = Modifier.width(24.dp))
                        Text(step, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f))
                    }
                }

                Spacer(Modifier.height(6.dp))
                TdsLine("विलंब / शास्ती", r.penaltyMr)
                if (r.noteMr.isNotBlank()) TdsLine("टीप", r.noteMr)
            }
        }
    }
}

@Composable
private fun TdsLine(label: String, body: String) {
    Column(Modifier.padding(bottom = 8.dp)) {
        // C_IT हा स्थिर गडद निळा; SectionCard मधून बोलावले जाते तेव्हा तो
        // colorScheme.surface वर पडतो — गडद थीममध्ये दिसेनासा होतो.
        Text(label, style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        Text(body, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f))
    }
}

/**
 * The container follows the theme, so the title must too — a fixed accent passed in by the
 * caller (C_GST / C_IT) was unreadable against the dark-mode surface. The [accent] parameter
 * is kept for call-site clarity but no longer drives the title colour.
 */
@Composable
private fun RuleRow(title: String, body: String, accent: Color) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(3.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun fmtRate(r: Double): String =
    if (r % 1.0 == 0.0) r.toInt().toString() else r.toString()

private fun inr(n: Long): String {
    val s = n.toString()
    if (s.length <= 3) return s
    val head = s.dropLast(3); val tail = s.takeLast(3)
    val sb = StringBuilder(); var c = 0
    for (i in head.indices.reversed()) {
        sb.append(head[i]); c++
        if (c % 2 == 0 && i != 0) sb.append(',')
    }
    return sb.reverse().toString() + "," + tail
}
