package com.officerdiary.ui.tools

import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.tools.CasStage
import com.officerdiary.tools.FixationPrefill
import com.officerdiary.tools.PayArrears
import com.officerdiary.tools.PayFixation
import com.officerdiary.tools.UgcCasProgression
import com.officerdiary.tools.UgcQualPath
import com.officerdiary.util.XlsxExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UgcCasProgressionScreen(navController: NavController) {
    var joinMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var path by remember { mutableStateOf(UgcQualPath.PHD) }
    var gotPhd by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var startBasicStr by remember { mutableStateOf("57700") }
    var daStr by remember { mutableStateOf("") }
    var hraStr by remember { mutableStateOf("") }
    // वेतन फरक विवरणपत्र — selected CAS promotion + From/To dates.
    var selTransition by remember { mutableStateOf(0) }
    var diffFrom by rememberSaveable { mutableStateOf<Long?>(null) }
    var diffTo by rememberSaveable { mutableStateOf<Long?>(null) }
    var showFromP by remember { mutableStateOf(false) }
    var showToP by remember { mutableStateOf(false) }

    val stages: List<CasStage> = remember(joinMillis, path, gotPhd, startBasicStr, daStr, hraStr) {
        val m = joinMillis
        if (m == null) emptyList() else UgcCasProgression.compute(
            m, path, gotPhd,
            startBasicStr.toIntOrNull() ?: 0,
            daStr.toDoubleOrNull() ?: 0.0,
            hraStr.toDoubleOrNull() ?: 0.0,
        )
    }
    // Each CAS promotion = a transition between two consecutive eligible stages, used to build the
    // month-wise देय/प्राप्त difference statement (from the promotion date to the next stage).
    val transitions: List<CasTransition> = remember(stages) {
        val elig = stages.filter { it.eligible && it.dateMillis > 0 }
        buildList {
            for (i in 0 until (elig.size - 1)) {
                val a = elig[i]; val b = elig[i + 1]
                if (b.fixedBasic > a.fixedBasic) {
                    val to = elig.getOrNull(i + 2)?.dateMillis ?: System.currentTimeMillis()
                    add(CasTransition("${a.academicLevel} → ${b.academicLevel}",
                        a.fixedBasic, b.fixedBasic, b.dateMillis, to))
                }
            }
        }
    }
    // NPS/DCPS applies only to teachers first appointed on or after 01.11.2005.
    val npsApplies = remember(joinMillis) {
        val j = joinMillis ?: return@remember false
        val nov2005 = java.util.Calendar.getInstance().apply { clear(); set(2005, 10, 1) }.timeInMillis
        j >= nov2005
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Timeline, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("प्राध्यापक CAS fixation",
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
            // कर्मचारी प्रकार — the applicable pay system decides which fixation tool opens.
            item {
                Text("कर्मचारी प्रकार निवडा. त्यानुसार लागू वेतन प्रणालीत (राज्य वेतन मॅट्रिक्स किंवा " +
                    "UGC शैक्षणिक स्तर) सर्व प्रकारच्या वेतन निश्चिती, सर्व प्रसंग व फरक विवरणपत्र (Excel) " +
                    "उपलब्ध होतील.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
            item {
                CasCategoryCard(
                    labelMr = "अशासकीय महाविद्यालय प्राध्यापक",
                    subtitleMr = "UGC शैक्षणिक वेतनस्तर १०–१५ · CAS पदोन्नती",
                    ugc = true,
                ) { navController.navigate("ugcfix") }
            }
            item {
                CasCategoryCard(
                    labelMr = "कनिष्ठ महाविद्यालय प्राध्यापक / शिक्षक",
                    subtitleMr = "राज्य वेतन मॅट्रिक्स (S-स्तर) · सर्व प्रकार",
                    ugc = false,
                ) {
                    // Hand the category to the full state fixation tool (all occasions + difference).
                    FixationPrefill.pending = FixationPrefill.Data(
                        level7th = 13, gradePay6th = 0, payBand6th = "",
                        deptMr = "", postMr = "कनिष्ठ महाविद्यालय प्राध्यापक / शिक्षक",
                    )
                    navController.navigate("payfix")
                }
            }
            /*
             * CAS प्रगती व वेतन निश्चिती आणि त्यासोबतचे वेतन फरक विवरणपत्र येथून काढून
             * टाकले आहे. हे पान आता फक्त कर्मचारी-प्रकार निवडीचे राहिले आहे — निवडलेला
             * प्रकार संबंधित वेतन निश्चिती साधनाकडे पाठवतो.
             */
            item {
                Column {
                    SectionLabelCas("नियम / संदर्भ")
                    Text(UgcCasProgression.RULE,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }

        if (showPicker) {
            val dpState = rememberDatePickerState(initialSelectedDateMillis = joinMillis)
            DatePickerDialog(
                onDismissRequest = { showPicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        joinMillis = dpState.selectedDateMillis
                        showPicker = false
                    }) { Text(stringResource(R.string.action_ok)) }
                },
                dismissButton = {
                    TextButton(onClick = { showPicker = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            ) { DatePicker(state = dpState) }
        }

        if (showFromP) {
            val st = rememberDatePickerState(initialSelectedDateMillis = diffFrom)
            DatePickerDialog(
                onDismissRequest = { showFromP = false },
                confirmButton = {
                    TextButton(onClick = { diffFrom = st.selectedDateMillis; showFromP = false }) {
                        Text(stringResource(R.string.action_ok))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showFromP = false }) { Text(stringResource(R.string.action_cancel)) }
                },
            ) { DatePicker(state = st) }
        }
        if (showToP) {
            val st = rememberDatePickerState(initialSelectedDateMillis = diffTo)
            DatePickerDialog(
                onDismissRequest = { showToP = false },
                confirmButton = {
                    TextButton(onClick = { diffTo = st.selectedDateMillis; showToP = false }) {
                        Text(stringResource(R.string.action_ok))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showToP = false }) { Text(stringResource(R.string.action_cancel)) }
                },
            ) { DatePicker(state = st) }
        }
    }
}

private data class CasTransition(
    val label: String,
    val oldBasic: Int,
    val newBasic: Int,
    val fromMillis: Long,
    val toMillis: Long,
)

/** DD.MM.YYYY (day-month-year) without the "दि." prefix, for compact date spans. */
private fun casDmy(ms: Long?): String =
    ms?.let { PayFixation.formatDateMr(it).removePrefix("दि. ") } ?: ""

@Composable
private fun CasDiffMonthCard(r: PayArrears.DiffRow) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text("${casDmy(r.startMillis)} ते ${casDmy(r.endMillis)}  (${r.days} दिवस)",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            DiffLine("देय", r.dueBasic, r.dueDa, r.dueHra, r.dueTotal)
            DiffLine("प्राप्त", r.drawnBasic, r.drawnDa, r.drawnHra, r.drawnTotal)
            DiffLine("फरक", r.diffBasic, r.diffDa, r.diffHra, r.diffTotal)
            if (r.nps > 0) {
                Text("वजा NPS (10%): − " + formatINR(r.nps),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
private fun DiffLine(label: String, basic: Long, da: Long, hra: Long, total: Long) {
    Text(
        "$label — मूळ ${formatINR(basic)} · DA ${formatINR(da)} · HRA ${formatINR(hra)} · " +
            "एकूण ${formatINR(total)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
        modifier = Modifier.padding(top = 1.dp),
    )
}

/** Employee-type entry card — opens the fixation tool applicable to that pay system. */
@Composable
private fun CasCategoryCard(
    labelMr: String,
    subtitleMr: String,
    ugc: Boolean,
    onClick: () -> Unit,
) {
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
                Text(labelMr, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(subtitleMr, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                if (ugc) {
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text("UGC",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun CasStageCard(s: CasStage) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (s.eligible) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.errorContainer,
        ),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${s.academicLevel} · AGP ${s.agp}/-",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))
                Text(s.dateMr, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
            Text(s.designationMr, style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 2.dp))
            if (s.eligible) {
                Text("निश्चित मूळ वेतन: " + formatINR(s.fixedBasic.toLong()),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 3.dp))
                if (s.preFixBasic > 0) {
                    Text("वेतन निश्चिती: ${formatINR(s.preFixBasic.toLong())} + एक वेतनवाढ → " +
                        "${s.academicLevel} मध्ये ${formatINR(s.fixedBasic.toLong())}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                        modifier = Modifier.padding(top = 1.dp))
                }
                if (s.total > s.fixedBasic) {
                    Text("एकूण मासिक वेतन (DA ${formatINR(s.da)} + HRA ${formatINR(s.hra)} सह): " +
                        formatINR(s.total),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                        modifier = Modifier.padding(top = 1.dp))
                }
                if (s.diff > 0) {
                    Text("मागील टप्प्यापेक्षा फरक: + " + formatINR(s.diff) + " / महिना",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(top = 1.dp))
                }
            }
            Text(s.noteMr, style = MaterialTheme.typography.bodySmall,
                color = if (s.eligible) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun SectionLabelCas(text: String) {
    Text(text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun CasDateField(dateMillis: Long?, onClick: () -> Unit, onClear: () -> Unit) {
    val shown = dateMillis?.let { PayFixation.formatDateMr(it) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text(
                text = shown ?: stringResource(R.string.payfix_date_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = if (shown != null) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.weight(1f),
            )
            if (dateMillis != null) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_clear),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }
        }
    }
}
