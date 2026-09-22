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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapVerticalCircle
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
import com.officerdiary.tools.PayMatrix
import com.officerdiary.tools.TribalCpc
import com.officerdiary.tools.TribalFixation
import com.officerdiary.tools.TribalInput
import com.officerdiary.tools.TribalMethod
import com.officerdiary.tools.TribalOutput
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TribalFixationScreen(navController: NavController, formId: String? = null) {
    val context = LocalContext.current
    val (autoSaveState, autoSave) = useFormAutoSave(
        initialFormId = formId,
        formType = "TribalFixation",
        onSave = { data, existingId ->
            try {
                FormRepository.saveForm(
                    formType = "TribalFixation",
                    title = "Tribal Fixation — Level ${data["currentLevel"] ?: "Entry"}",
                    data = data,
                    existingId = existingId,
                )
            } catch (e: Exception) {
                FormSaveResult.Failure(e.message ?: "Unknown error")
            }
        }
    )

    var cpc by remember { mutableStateOf(TribalCpc.SEVENTH) }
    var method by remember { mutableStateOf(TribalMethod.NOTIONAL_INCREMENT) }
    var basicStr by rememberSaveable { mutableStateOf("") }
    var gradeStr by rememberSaveable { mutableStateOf("") }
    var higherGradeStr by rememberSaveable { mutableStateOf("") }
    var currentLevel by rememberSaveable { mutableStateOf(9) }
    var higherLevel by rememberSaveable { mutableStateOf(10) }
    var effectiveDateMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    // Difference-statement (arrears) inputs — arrears run from the actual tribal-area joining
    // date (above) to the To date (defaults to today), month treated as a fixed 30 days.
    var diffToMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var showToPicker by rememberSaveable { mutableStateOf(false) }
    var diffDaRate by remember { mutableStateOf(DaCalculator.RATES.last()) }
    var diffHraPctStr by rememberSaveable { mutableStateOf("") }

    val output: TribalOutput? by remember {
        derivedStateOf {
            val basic = basicStr.toIntOrNull() ?: 0
            if (basic <= 0) null
            else TribalFixation.calculate(
                TribalInput(
                    cpc = cpc,
                    basicPay = basic,
                    currentLevel = currentLevel,
                    higherLevel = higherLevel,
                    gradePay = gradeStr.toIntOrNull() ?: 0,
                    higherGradePay = higherGradeStr.toIntOrNull() ?: 0,
                    method = method,
                    effectiveDateMillis = effectiveDateMillis,
                )
            )
        }
    }

    fun buildFormData() = mapOf(
        "cpc" to cpc.name,
        "method" to method.name,
        "basic" to basicStr,
        "grade" to gradeStr,
        "higherGrade" to higherGradeStr,
        "currentLevel" to currentLevel,
        "higherLevel" to higherLevel,
        "effectiveDate" to (effectiveDateMillis ?: ""),
        // Difference-statement inputs were absent, so they never survived a save.
        "diffDaRate" to diffDaRate.effectiveLabelMr,
        "diffHraPct" to diffHraPctStr,
        "diffTo" to (diffToMillis?.toString() ?: ""),
    )

    // Restore a saved form when opened from "सेव केलेली नोंद".
    useFormRestore(formId) { d ->
        // "cpc" व "method" जतन होत होते पण पुनर्संचयित होत नव्हते — त्यामुळे जतन केलेले
        // विवरणपत्र डीफॉल्ट पद्धतीनुसार पुन्हा मोजले जात होते व रक्कम बदलत होती.
        runCatching { TribalCpc.valueOf(d.str("cpc", cpc.name)) }.getOrNull()?.let { cpc = it }
        runCatching { TribalMethod.valueOf(d.str("method", method.name)) }.getOrNull()?.let { method = it }
        basicStr = d.str("basic"); gradeStr = d.str("grade")
        higherGradeStr = d.str("higherGrade")
        currentLevel = d.int("currentLevel", currentLevel)
        higherLevel = d.int("higherLevel", higherLevel)
        effectiveDateMillis = d.millis("effectiveDate")
        DaCalculator.RATES.firstOrNull { it.effectiveLabelMr == d.str("diffDaRate") }
            ?.let { diffDaRate = it }
        diffHraPctStr = d.str("diffHraPct")
        diffToMillis = d.millis("diffTo")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.SwapVerticalCircle, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.tribal_title),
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
                TribalSectionLabel(stringResource(R.string.tribal_cpc_label))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TribalCpc.entries.toList()) { c ->
                        FilterChip(
                            selected = cpc == c,
                            onClick = { cpc = c; autoSave.markDirty(buildFormData()) },
                            label = { Text(c.labelMr) },
                        )
                    }
                }
            }
            item {
                TribalSectionLabel(stringResource(R.string.tribal_joining_date_label))
                TribalDateField(
                    dateMillis = effectiveDateMillis,
                    onClick = { showDatePicker = true },
                    onClear = { effectiveDateMillis = null; autoSave.markDirty(buildFormData()) },
                )
            }

            when (cpc) {
                TribalCpc.SEVENTH -> {
                    item {
                        TribalSectionLabel(stringResource(R.string.tribal_current_level_label))
                        LevelChips(currentLevel) {
                            currentLevel = it
                            if (higherLevel <= it) higherLevel = (it + 1).coerceAtMost(PayMatrix.MAX_LEVEL)
                            autoSave.markDirty(buildFormData())
                        }
                    }
                    item {
                        TribalSectionLabel(stringResource(R.string.tribal_higher_level_label))
                        LevelChips(higherLevel) {
                            higherLevel = it.coerceAtLeast(currentLevel + 1)
                            autoSave.markDirty(buildFormData())
                        }
                    }
                    item {
                        ToolNumberField(
                            label = stringResource(R.string.payfix_current_basic_label),
                            value = basicStr, onChange = { basicStr = it; autoSave.markDirty(buildFormData()) },
                        )
                    }
                }
                TribalCpc.SIXTH -> {
                    item {
                        ToolNumberField(
                            label = stringResource(R.string.payfix_band_pay_label),
                            value = basicStr, onChange = { basicStr = it; autoSave.markDirty(buildFormData()) },
                        )
                    }
                    item {
                        ToolNumberField(
                            label = stringResource(R.string.payfix_grade_pay_label),
                            value = gradeStr, onChange = { gradeStr = it; autoSave.markDirty(buildFormData()) },
                        )
                    }
                    item {
                        ToolNumberField(
                            label = stringResource(R.string.tribal_higher_grade_label),
                            value = higherGradeStr, onChange = { higherGradeStr = it; autoSave.markDirty(buildFormData()) },
                        )
                    }
                }
            }

            output?.let { out ->
                item { Spacer(Modifier.height(4.dp)) }
                item {
                    ResultPrimaryCard(
                        titleMr = out.titleMr,
                        headlineLabelMr = out.resultLabelMr,
                        headlineValue = formatINR(out.newBasicPay.toLong()),
                        rows = buildList {
                            out.effectiveDateMr?.let { add(stringResource(R.string.payfix_date_label) to it) }
                            out.nextIncrementDateMr?.let { add(stringResource(R.string.payfix_next_incr_date) to it) }
                            out.steps.forEach { add(it) }
                        },
                        footerNoteMr = out.warningMr,
                    )
                }
                item {
                    Column {
                        TribalSectionLabel(stringResource(R.string.tribal_rule_title))
                        Text(out.ruleMr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                    }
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
                            out.effectiveDateMr?.let {
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.payfix_date_label)), XlsxExporter.text(it)))
                            }
                            out.nextIncrementDateMr?.let {
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.payfix_next_incr_date)), XlsxExporter.text(it)))
                            }
                            out.steps.forEach { (label, value) ->
                                val digits = value.filter { it.isDigit() }
                                val cell = if (digits.isNotEmpty() && value.startsWith("₹"))
                                    XlsxExporter.rupee(digits.toLong()) else XlsxExporter.text(value)
                                add(listOf(XlsxExporter.text(label), cell))
                            }
                            add(listOf(XlsxExporter.label(out.resultLabelMr), XlsxExporter.rupee(out.newBasicPay.toLong())))
                            add(emptyList())
                            add(listOf(XlsxExporter.label(ctx.getString(R.string.tribal_rule_title))))
                            add(listOf(XlsxExporter.text(out.ruleMr)))
                        }
                        XlsxExporter.writeAndShare(ctx, "Tribal_Fixation", "Tribal Fixation", rows)
                    }
                }

                // ── थकबाकी / फरक विवरणपत्र — posting date onwards ──
                val oldBasicForDiff = when (cpc) {
                    TribalCpc.SIXTH -> (basicStr.toIntOrNull() ?: 0) + (gradeStr.toIntOrNull() ?: 0)
                    else -> basicStr.toIntOrNull() ?: 0
                }
                val newBasicForDiff = out.newBasicPay
                if (newBasicForDiff > oldBasicForDiff && oldBasicForDiff > 0) {
                    item {
                        TribalSectionLabel(stringResource(R.string.payfix_diff_title))
                        Text(stringResource(R.string.payfix_diff_da_label),
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            items(DaCalculator.RATES) { rate: DaRate ->
                                FilterChip(selected = diffDaRate == rate, onClick = { diffDaRate = rate; autoSave.markDirty(buildFormData()) },
                                    label = { Text("${rate.percent.toInt()}%") })
                            }
                        }
                    }
                    item {
                        ToolNumberField(stringResource(R.string.payfix_diff_hra_label), diffHraPctStr, prefix = null) {
                            diffHraPctStr = it
                        }
                    }
                    item {
                        TribalSectionLabel(stringResource(R.string.payfix_diff_to_label))
                        TribalDateField(
                            dateMillis = diffToMillis ?: System.currentTimeMillis(),
                            onClick = { showToPicker = true },
                            onClear = { diffToMillis = null; autoSave.markDirty(buildFormData()) },
                        )
                    }
                    val diffHraPct = diffHraPctStr.toDoubleOrNull() ?: 0.0
                    val joinDate = effectiveDateMillis
                    val toDate = diffToMillis ?: System.currentTimeMillis()
                    if (joinDate == null) {
                        item {
                            Text(stringResource(R.string.tribal_diff_joining_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 4.dp))
                        }
                    } else if (toDate >= joinDate) {
                        // Arrears run from the actual tribal-area joining date to the To date, each
                        // month treated as a fixed 30 days (part-months prorated on /30).
                        val stmt = PayArrears.statementForRange(
                            oldBasicForDiff.toLong(), newBasicForDiff.toLong(),
                            diffDaRate.percent, diffHraPct, joinDate, toDate,
                            npsApplicable = true,
                        )
                        // DD.MM.YYYY (day-month-year) without the "दि." prefix, for compact spans.
                        fun dmy(ms: Long?): String =
                            ms?.let { PayFixation.formatDateMr(it).removePrefix("दि. ") } ?: ""
                        item {
                            Text(stringResource(R.string.payfix_diff_range_note,
                                PayFixation.formatDateMr(joinDate), PayFixation.formatDateMr(toDate), "${stmt.months}"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 4.dp))
                        }
                        item {
                            SecondaryInfoCard(
                                titleMr = stringResource(R.string.payfix_diff_summary_title),
                                rows = listOf(
                                    stringResource(R.string.payfix_diff_col_diff_basic) to formatINR(stmt.totalDiffBasic),
                                    stringResource(R.string.payfix_diff_col_diff_da) to formatINR(stmt.totalDiffDa),
                                    stringResource(R.string.payfix_diff_col_diff_hra) to formatINR(stmt.totalDiffHra),
                                    stringResource(R.string.payfix_diff_months_count) to "${stmt.months}",
                                    stringResource(R.string.tribal_diff_total_days) to "${stmt.totalDays}",
                                    stringResource(R.string.payfix_diff_total) to formatINR(stmt.totalDiffTotal),
                                    stringResource(R.string.payfix_diff_nps_total) to ("− " + formatINR(stmt.totalNps)),
                                    stringResource(R.string.payfix_diff_net) to formatINR(stmt.netPayable),
                                ),
                            )
                        }
                        item {
                            SecondaryInfoCard(
                                titleMr = stringResource(R.string.payfix_diff_statement_title),
                                // Each row shown in DD.MM.YYYY ते DD.MM.YYYY (day-month-year) form.
                                rows = stmt.rows.map { r ->
                                    (dmy(r.startMillis) + " ते " + dmy(r.endMillis)) to
                                        (formatINR(r.drawnTotal) + " → " + formatINR(r.dueTotal) +
                                            "  (+" + formatINR(r.diffTotal) + ")")
                                },
                            )
                        }
                        item {
                            val ctx = LocalContext.current
                            ExportExcelButton {
                                val rows = buildList {
                                    add(listOf(XlsxExporter.header(ctx.getString(R.string.payfix_diff_title))))
                                    add(listOf(XlsxExporter.text(ctx.getString(R.string.payfix_diff_from_label)), XlsxExporter.text(dmy(joinDate))))
                                    add(listOf(XlsxExporter.text(ctx.getString(R.string.payfix_diff_to_label)), XlsxExporter.text(dmy(toDate))))
                                    add(listOf(XlsxExporter.text(ctx.getString(R.string.da_rate_pct)), XlsxExporter.text("${diffDaRate.percent}%")))
                                    add(listOf(XlsxExporter.text(ctx.getString(R.string.payfix_diff_hra_label)), XlsxExporter.text("${diffHraPct.toInt()}%")))
                                    add(emptyList())
                                    // सर्व साधनांसाठी एकच अधिकृत रचना — पहा DiffStatementSheet.
                                    addAll(DiffStatementSheet.build(
                                        stmt,
                                        periodLabel = ctx.getString(R.string.tribal_diff_col_period),
                                        periodOf = { dmy(it.startMillis) + " – " + dmy(it.endMillis) },
                                    ))
                                }
                                XlsxExporter.writeAndShare(ctx, "Tribal_Difference", "Difference", rows)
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
                                    formType = "TribalFixation",
                                    title = "एकस्तर वेतननिश्चिती",
                                    data = buildFormData(),
                                    createdAt = System.currentTimeMillis(),
                                    updatedAt = System.currentTimeMillis(),
                                ),
                                fieldLabels = listOf(
                                                    "cpc" to "वेतन आयोग",
                                                    "method" to "पद्धत",
                                                    "basic" to "मूळ वेतन",
                                                    "grade" to "grade",
                                                    "higherGrade" to "higherGrade",
                                                    "currentLevel" to "currentLevel",
                                                    "higherLevel" to "higherLevel",
                                                    "effectiveDate" to "दिनांक",
                                                    "diffDaRate" to "diffDaRate",
                                                    "diffHraPct" to "diffHraPct",
                                ),
                            )
                        },
                        isSaving = autoSaveState.status == FormSyncStatus.SAVING,
                    )
                }
            } ?: run {
                item {
                    Text(stringResource(R.string.tribal_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 16.dp))
                }
            }
        }

        if (showDatePicker) {
            val dpState = rememberDatePickerState(initialSelectedDateMillis = effectiveDateMillis)
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        effectiveDateMillis = dpState.selectedDateMillis
                        autoSave.markDirty(buildFormData())
                        showDatePicker = false
                    }) { Text(stringResource(R.string.action_ok)) }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            ) { DatePicker(state = dpState) }
        }

        if (showToPicker) {
            val toState = rememberDatePickerState(
                initialSelectedDateMillis = diffToMillis ?: System.currentTimeMillis(),
            )
            DatePickerDialog(
                onDismissRequest = { showToPicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        diffToMillis = toState.selectedDateMillis
                        showToPicker = false
                    }) { Text(stringResource(R.string.action_ok)) }
                },
                dismissButton = {
                    TextButton(onClick = { showToPicker = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            ) { DatePicker(state = toState) }
        }
    }
}

@Composable
private fun TribalSectionLabel(text: String) {
    Text(text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun LevelChips(selected: Int, onSelect: (Int) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(PayMatrix.allLevels()) { lvl ->
            FilterChip(
                selected = selected == lvl,
                onClick = { onSelect(lvl) },
                label = { Text("S-$lvl") },
            )
        }
    }
}

@Composable
private fun TribalDateField(dateMillis: Long?, onClick: () -> Unit, onClear: () -> Unit) {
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
