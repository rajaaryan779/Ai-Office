package com.officerdiary.ui.tools

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.School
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
import androidx.compose.runtime.derivedStateOf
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
import com.officerdiary.tools.DiffStatementSheet
import com.officerdiary.tools.DaCalculator
import com.officerdiary.tools.DaRate
import com.officerdiary.tools.PayArrears
import com.officerdiary.tools.PayFixation
import com.officerdiary.tools.UgcFixation
import com.officerdiary.util.XlsxExporter
import com.officerdiary.data.useFormAutoSave
import com.officerdiary.data.useFormRestore
import com.officerdiary.data.str
import com.officerdiary.data.bool
import com.officerdiary.data.int
import com.officerdiary.data.millis
import com.officerdiary.data.FormRepository
import com.officerdiary.data.FormSaveResult
import com.officerdiary.data.SavedForm
import com.officerdiary.data.FormSyncStatus
import com.officerdiary.ui.FormSyncErrorBanner
import com.officerdiary.ui.FormSyncStatusIndicator
import com.officerdiary.ui.FormSaveExportButtons
import com.officerdiary.util.FormExporter

/**
 * UGC (अशासकीय महाविद्यालय प्राध्यापक) pay fixation — academic pay levels 10–15 with CAS
 * promotion, plus the same day-prorated difference statement and Excel export the state
 * fixation tool produces.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UgcFixationScreen(navController: NavController, formId: String? = null) {
    val context = LocalContext.current
    val (autoSaveState, autoSave) = useFormAutoSave(
        initialFormId = formId,
        formType = "UgcFixation",
        onSave = { data, existingId ->
            try {
                FormRepository.saveForm(
                    formType = "UgcFixation",
                    title = "UGC Fixation — Level ${data["currentIdx"] ?: "Entry"}",
                    data = data,
                    existingId = existingId,
                )
            } catch (e: Exception) {
                FormSaveResult.Failure(e.message ?: "Unknown error")
            }
        }
    )

    var occasion by remember { mutableStateOf(UgcFixation.Occasion.CAS_PROMOTION) }
    var currentIdx by rememberSaveable { mutableStateOf(0) }
    var nextIdx by rememberSaveable { mutableStateOf(1) }
    var basicStr by rememberSaveable { mutableStateOf("") }
    var effectiveDateMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    var diffDaRate by remember { mutableStateOf(DaCalculator.RATES.last()) }
    var diffHraPctStr by rememberSaveable { mutableStateOf("") }
    var diffFromMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var diffToMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var showFromPicker by rememberSaveable { mutableStateOf(false) }
    var showToPicker by rememberSaveable { mutableStateOf(false) }

    val result: UgcFixation.Result? by remember {
        derivedStateOf {
            val basic = basicStr.toIntOrNull() ?: 0
            if (occasion != UgcFixation.Occasion.INITIAL && basic <= 0) null
            else UgcFixation.calculate(occasion, currentIdx, nextIdx, basic)
        }
    }

    fun buildFormData() = mapOf(
        "occasion" to occasion.name,
        "currentIdx" to currentIdx,
        "nextIdx" to nextIdx,
        "basic" to basicStr,
        "effectiveDate" to (effectiveDateMillis ?: ""),
        // Difference-statement inputs were absent, so they never survived a save.
        "diffDaRate" to diffDaRate.effectiveLabelMr,
        "diffHraPct" to diffHraPctStr,
        "diffFrom" to (diffFromMillis?.toString() ?: ""),
        "diffTo" to (diffToMillis?.toString() ?: ""),
    )

    // Restore a saved form when opened from "सेव केलेली नोंद".
    useFormRestore(formId) { d ->
        // "occasion" जतन होत होते पण पुनर्संचयित होत नव्हते, त्यामुळे जतन केलेले
        // विवरणपत्र पुन्हा उघडल्यावर ते नेहमी डीफॉल्ट परिस्थितीनुसार (CAS_PROMOTION)
        // पुन्हा मोजले जात होते — म्हणजे चुकीची रक्कम.
        runCatching { UgcFixation.Occasion.valueOf(d.str("occasion", occasion.name)) }
            .getOrNull()?.let { occasion = it }
        // जतन केलेल्या नोंदीतील निर्देशांक थेट LEVELS[] ला दिला जातो. जुन्या किंवा
        // खराब नोंदीत तो यादीबाहेरचा असल्यास पडदा उघडताच ॲप बंद पडत होते.
        currentIdx = d.int("currentIdx", currentIdx).coerceIn(0, UgcFixation.LEVELS.lastIndex)
        nextIdx = d.int("nextIdx", nextIdx).coerceIn(0, UgcFixation.LEVELS.lastIndex)
        basicStr = d.str("basic")
        effectiveDateMillis = d.millis("effectiveDate")
        DaCalculator.RATES.firstOrNull { it.effectiveLabelMr == d.str("diffDaRate") }
            ?.let { diffDaRate = it }
        diffHraPctStr = d.str("diffHraPct")
        diffFromMillis = d.millis("diffFrom")
        diffToMillis = d.millis("diffTo")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.School, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ugcfix_title),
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
        FormSyncErrorBanner(autoSaveState)
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                FormSyncStatusIndicator(autoSaveState)
            }
            item {
                UgcSectionLabel(stringResource(R.string.ugcfix_occasion_label))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(UgcFixation.Occasion.entries.toList()) { occ ->
                        FilterChip(
                            selected = occasion == occ,
                            onClick = { occasion = occ; autoSave.markDirty(buildFormData()) },
                            label = { Text(occ.labelMr) },
                        )
                    }
                }
            }
            item {
                UgcSectionLabel(stringResource(R.string.ugcfix_current_level_label))
                UgcLevelPicker(currentIdx) {
                    currentIdx = it
                    if (nextIdx <= it) nextIdx = (it + 1).coerceAtMost(UgcFixation.LEVELS.lastIndex)
                    autoSave.markDirty(buildFormData())
                }
            }
            item {
                Text(
                    text = UgcFixation.LEVELS[currentIdx].labelMr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                )
            }
            if (occasion == UgcFixation.Occasion.CAS_PROMOTION ||
                occasion == UgcFixation.Occasion.REVERSION) {
                item {
                    UgcSectionLabel(
                        if (occasion == UgcFixation.Occasion.REVERSION)
                            stringResource(R.string.ugcfix_lower_level_label)
                        else stringResource(R.string.ugcfix_next_level_label),
                    )
                    UgcLevelPicker(nextIdx) { nextIdx = it; autoSave.markDirty(buildFormData()) }
                    Text(
                        text = UgcFixation.LEVELS[nextIdx].labelMr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            if (occasion != UgcFixation.Occasion.INITIAL) {
                item {
                    ToolNumberField(stringResource(R.string.ugcfix_basic_label), basicStr) {
                        basicStr = it.filter { ch -> ch.isDigit() }
                        autoSave.markDirty(buildFormData())
                    }
                }
            }
            item {
                UgcSectionLabel(stringResource(R.string.ugcfix_date_label))
                UgcDateField(effectiveDateMillis, { showDatePicker = true }, { effectiveDateMillis = null; autoSave.markDirty(buildFormData()) })
            }

            result?.let { out ->
                item { Spacer(Modifier.height(4.dp)) }
                item {
                    ResultPrimaryCard(
                        titleMr = out.titleMr,
                        headlineLabelMr = out.resultLabelMr,
                        headlineValue = formatINR(out.newBasic.toLong()),
                        rows = out.steps,
                        footerNoteMr = out.warningMr,
                    )
                }
                item {
                    SecondaryInfoCard(
                        titleMr = stringResource(R.string.ugcfix_rule_title),
                        rows = listOf(UgcFixation.RULE to ""),
                    )
                }
                item {
                    val ctx = LocalContext.current
                    ExportExcelButton {
                        val rows = buildList {
                            add(listOf(XlsxExporter.header(out.titleMr)))
                            add(listOf(
                                XlsxExporter.label(ctx.getString(R.string.export_col_item)),
                                XlsxExporter.label(ctx.getString(R.string.export_col_amount)),
                            ))
                            out.steps.forEach { (label, value) ->
                                val digits = value.filter { it.isDigit() }
                                val cell = if (digits.isNotEmpty() && value.startsWith("₹"))
                                    XlsxExporter.rupee(digits.toLong()) else XlsxExporter.text(value)
                                add(listOf(XlsxExporter.text(label), cell))
                            }
                            add(listOf(XlsxExporter.label(out.resultLabelMr),
                                XlsxExporter.rupee(out.newBasic.toLong())))
                            add(emptyList())
                            add(listOf(XlsxExporter.label("नियम / Rule")))
                            add(listOf(XlsxExporter.text(UgcFixation.RULE)))
                        }
                        XlsxExporter.writeAndShare(ctx, "UGC_Fixation", "UGC Fixation", rows)
                    }
                }

                // ── Difference (arrears) statement — only when the fixation raises pay ──
                val oldBasic = basicStr.toIntOrNull() ?: 0
                val diffEligible = occasion == UgcFixation.Occasion.INCREMENT ||
                    occasion == UgcFixation.Occasion.CAS_PROMOTION
                if (diffEligible && oldBasic > 0 && out.newBasic > oldBasic) {
                    item {
                        UgcSectionLabel(stringResource(R.string.payfix_diff_title))
                        Text(stringResource(R.string.payfix_diff_da_label),
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            items(DaCalculator.RATES) { rate: DaRate ->
                                FilterChip(
                                    selected = diffDaRate == rate,
                                    onClick = { diffDaRate = rate; autoSave.markDirty(buildFormData()) },
                                    label = { Text("${rate.percent.toInt()}%") },
                                )
                            }
                        }
                    }
                    item {
                        ToolNumberField(stringResource(R.string.payfix_diff_hra_label), diffHraPctStr,
                            prefix = null) { diffHraPctStr = it.filter { ch -> ch.isDigit() }; autoSave.markDirty(buildFormData()) }
                    }
                    val diffHraPct = diffHraPctStr.toDoubleOrNull() ?: 0.0
                    val effectiveFrom = diffFromMillis ?: effectiveDateMillis
                    val effectiveTo = diffToMillis ?: System.currentTimeMillis()
                    item {
                        UgcSectionLabel(stringResource(R.string.payfix_diff_from_label))
                        UgcDateField(effectiveFrom, { showFromPicker = true }, { diffFromMillis = null; autoSave.markDirty(buildFormData()) })
                    }
                    item {
                        UgcSectionLabel(stringResource(R.string.payfix_diff_to_label))
                        UgcDateField(effectiveTo, { showToPicker = true }, { diffToMillis = null; autoSave.markDirty(buildFormData()) })
                    }
                    val inRange = effectiveFrom != null && effectiveTo >= effectiveFrom
                    if (inRange && effectiveFrom != null) {
                        val stmt = PayArrears.statementForRange(
                            oldBasic.toLong(), out.newBasic.toLong(),
                            diffDaRate.percent, diffHraPct, effectiveFrom, effectiveTo,
                            npsApplicable = true,
                        )
                        item {
                            Text(
                                text = stringResource(
                                    R.string.payfix_diff_range_note,
                                    PayFixation.formatDateMr(effectiveFrom),
                                    PayFixation.formatDateMr(effectiveTo),
                                    "${stmt.months}",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        item {
                            SecondaryInfoCard(
                                titleMr = stringResource(R.string.payfix_diff_summary_title),
                                rows = listOf(
                                    stringResource(R.string.payfix_diff_col_diff_basic) to formatINR(stmt.totalDiffBasic),
                                    stringResource(R.string.payfix_diff_col_diff_da) to formatINR(stmt.totalDiffDa),
                                    stringResource(R.string.payfix_diff_col_diff_hra) to formatINR(stmt.totalDiffHra),
                                    stringResource(R.string.payfix_diff_days_count) to "${stmt.totalDays}",
                                    stringResource(R.string.payfix_diff_total) to formatINR(stmt.totalDiffTotal),
                                    stringResource(R.string.payfix_diff_nps_total) to ("− " + formatINR(stmt.totalNps)),
                                    stringResource(R.string.payfix_diff_net_with_nps) to formatINR(stmt.netPayable),
                                    stringResource(R.string.payfix_diff_net_without_nps) to formatINR(stmt.totalDiffTotal),
                                ),
                            )
                        }
                        item {
                            SecondaryInfoCard(
                                titleMr = stringResource(R.string.payfix_diff_statement_title),
                                rows = stmt.rows.map { r ->
                                    val label = if (r.days < r.daysInMonth)
                                        "${r.monthLabel}  (${r.days}/${r.daysInMonth} दिवस)"
                                    else r.monthLabel
                                    label to (formatINR(r.drawnTotal) + " → " + formatINR(r.dueTotal) +
                                        "  (+" + formatINR(r.diffTotal) + ")")
                                },
                            )
                        }
                        item {
                            val ctx = LocalContext.current
                            ExportExcelButton {
                                val rows = buildList {
                                    add(listOf(XlsxExporter.header(ctx.getString(R.string.payfix_diff_title))))
                                    add(listOf(
                                        XlsxExporter.text(ctx.getString(R.string.ugcfix_title)),
                                        XlsxExporter.text(out.titleMr),
                                    ))
                                    add(listOf(
                                        XlsxExporter.text(ctx.getString(R.string.da_rate_pct)),
                                        XlsxExporter.text("${diffDaRate.percent}%"),
                                        XlsxExporter.text(ctx.getString(R.string.payfix_diff_hra_label)),
                                        XlsxExporter.text("${diffHraPct.toInt()}%"),
                                    ))
                                    add(listOf(
                                        XlsxExporter.text(ctx.getString(R.string.payfix_diff_from_label)),
                                        XlsxExporter.text(PayFixation.formatDateMr(effectiveFrom)),
                                        XlsxExporter.text(ctx.getString(R.string.payfix_diff_to_label)),
                                        XlsxExporter.text(PayFixation.formatDateMr(effectiveTo)),
                                    ))
                                    add(emptyList())
                                    // सर्व साधनांसाठी एकच अधिकृत रचना — पहा DiffStatementSheet.
                                    addAll(DiffStatementSheet.build(stmt))
                                }
                                XlsxExporter.writeAndShare(ctx, "UGC_Difference", "Difference", rows)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
                item {
                    /*
                     * जतन व निर्यात.
                     *
                     * हा पडदा पूर्वी फक्त आपोआप होणाऱ्या जतनावर अवलंबून होता, जे शेवटच्या
                     * बदलानंतर ५ सेकंदांनी होते. त्याआधी वापरकर्ता मागे गेला तर सर्व
                     * आकडेमोड निमूटपणे हरवत असे आणि जबरदस्तीने जतन करण्याचा मार्गच नव्हता.
                     *
                     * saveNow() आधी प्रलंबित जतन पूर्ण करते, मगच पुढे नेते — उलट क्रमाने
                     * केल्यास तेच जतन रद्द होऊन शेवटचे बदल हरवतील.
                     */
                    FormSaveExportButtons(
                        onSave = {
                            autoSave.saveNow(buildFormData()) {
                                navController.navigate("savedforms")
                            }
                        },
                        onExport = {
                            FormExporter.exportAsExcel(
                                context = context,
                                form = SavedForm(
                                    formType = "UgcFixation",
                                    title = "UGC वेतननिश्चिती",
                                    data = buildFormData(),
                                    createdAt = System.currentTimeMillis(),
                                    updatedAt = System.currentTimeMillis(),
                                ),
                                fieldLabels = listOf(
                                                    "occasion" to "प्रसंग",
                                                    "currentIdx" to "सध्याचा स्तर",
                                                    "nextIdx" to "पुढील स्तर",
                                                    "basic" to "मूळ वेतन",
                                                    "effectiveDate" to "दिनांक",
                                                    "diffDaRate" to "diffDaRate",
                                                    "diffHraPct" to "diffHraPct",
                                                    "diffFrom" to "diffFrom",
                                                    "diffTo" to "diffTo",
                                ),
                            )
                        },
                        isSaving = autoSaveState.status == FormSyncStatus.SAVING,
                    )
                }
            } ?: run {
                item {
                    Text(
                        text = stringResource(R.string.ugcfix_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
        }

        if (showDatePicker) {
            UgcPickerDialog(effectiveDateMillis, { showDatePicker = false }) {
                effectiveDateMillis = it; autoSave.markDirty(buildFormData()); showDatePicker = false
            }
        }
        if (showFromPicker) {
            UgcPickerDialog(diffFromMillis ?: effectiveDateMillis, { showFromPicker = false }) {
                diffFromMillis = it; autoSave.markDirty(buildFormData()); showFromPicker = false
            }
        }
        if (showToPicker) {
            UgcPickerDialog(diffToMillis ?: System.currentTimeMillis(), { showToPicker = false }) {
                diffToMillis = it; autoSave.markDirty(buildFormData()); showToPicker = false
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UgcPickerDialog(initial: Long?, onDismiss: () -> Unit, onPicked: (Long?) -> Unit) {
    val dpState = rememberDatePickerState(initialSelectedDateMillis = initial)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onPicked(dpState.selectedDateMillis) }) {
                Text(stringResource(R.string.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    ) { DatePicker(state = dpState) }
}

@Composable
private fun UgcSectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun UgcLevelPicker(selectedIdx: Int, onSelected: (Int) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
    ) {
        items(UgcFixation.LEVELS.indices.toList()) { idx ->
            val isSel = selectedIdx == idx
            Surface(
                modifier = Modifier.size(width = 64.dp, height = 40.dp).clickable { onSelected(idx) },
                shape = RoundedCornerShape(8.dp),
                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                tonalElevation = if (isSel) 4.dp else 1.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = UgcFixation.LEVELS[idx].key,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSel) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun UgcDateField(dateMillis: Long?, onClick: () -> Unit, onClear: () -> Unit) {
    val shown = dateMillis?.let { PayFixation.formatDateMr(it) }
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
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
