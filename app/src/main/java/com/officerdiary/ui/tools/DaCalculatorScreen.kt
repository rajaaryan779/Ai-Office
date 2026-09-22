package com.officerdiary.ui.tools

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.officerdiary.tools.DaCalculator
import com.officerdiary.tools.DaRate
import com.officerdiary.tools.PayFixation
import com.officerdiary.util.XlsxExporter
import com.officerdiary.data.useFormAutoSave
import com.officerdiary.data.useFormRestore
import com.officerdiary.data.str
import com.officerdiary.data.bool
import com.officerdiary.data.millis
import com.officerdiary.data.FormRepository
import com.officerdiary.data.FormSaveResult
import com.officerdiary.data.SavedForm
import com.officerdiary.data.FormSyncStatus
import com.officerdiary.ui.FormSyncErrorBanner
import com.officerdiary.ui.FormSyncStatusIndicator
import com.officerdiary.ui.FormSaveExportButtons
import com.officerdiary.util.FormExporter
import androidx.compose.foundation.layout.height

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaCalculatorScreen(navController: NavController, formId: String? = null) {
    val context = LocalContext.current
    var basicStr by rememberSaveable { mutableStateOf("") }
    // The current (revised) rate is the DA "due"; the previous rate is the DA "drawn".
    var selectedRate by remember { mutableStateOf(DaCalculator.RATES.last()) }
    var oldRate by remember { mutableStateOf(DaCalculator.RATES[DaCalculator.RATES.size - 2]) }
    // Difference period is picked as a From → To date range and paid by the day.
    var fromMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var toMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var showFromPicker by rememberSaveable { mutableStateOf(false) }
    var showToPicker by rememberSaveable { mutableStateOf(false) }
    // Off by default: many employees are on the old (GPF) pension, for whom no NPS is deducted.
    var npsOn by rememberSaveable { mutableStateOf(false) }

    val (autoSaveState, autoSave) = useFormAutoSave(
        initialFormId = formId,
        formType = "DaCalculator",
        onSave = { data, existingId ->
            try {
                FormRepository.saveForm(
                    formType = "DaCalculator",
                    title = "DA Calculator — ${selectedRate.effectiveLabelMr}",
                    data = data,
                    existingId = existingId,
                )
            } catch (e: Exception) {
                FormSaveResult.Failure(e.message ?: "Unknown error")
            }
        }
    )

    fun buildFormData() = mapOf(
        "basic" to basicStr,
        "selectedRate" to selectedRate.effectiveLabelMr,
        "selectedRatePercent" to selectedRate.percent,
        "oldRate" to oldRate.effectiveLabelMr,
        "fromDate" to (fromMillis?.toString() ?: ""),
        "toDate" to (toMillis?.toString() ?: ""),
        "npsOn" to npsOn,
    )

    // Restore a saved form when opened from "सेव केलेली नोंद".
    useFormRestore(formId) { d ->
        basicStr = d.str("basic")
        DaCalculator.RATES.firstOrNull { it.effectiveLabelMr == d.str("selectedRate") }
            ?.let { selectedRate = it }
        DaCalculator.RATES.firstOrNull { it.effectiveLabelMr == d.str("oldRate") }
            ?.let { oldRate = it }
        fromMillis = d.millis("fromDate")
        toMillis = d.millis("toDate")
        npsOn = d.bool("npsOn", npsOn)
    }

    val basic by remember(basicStr) { derivedStateOf { basicStr.toLongOrNull() ?: 0L } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Percent, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.da_title),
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
                ToolNumberField(
                    label = stringResource(R.string.da_basic_label),
                    value = basicStr,
                    onChange = { newVal ->
                        basicStr = newVal
                        autoSave.markDirty(buildFormData())
                    },
                )
            }
            item {
                Text(stringResource(R.string.da_rate_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.padding(top = 4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DaCalculator.RATES) { rate: DaRate ->
                        FilterChip(
                            selected = selectedRate == rate,
                            onClick = {
                                selectedRate = rate
                                autoSave.markDirty(buildFormData())
                            },
                            label = { Text(rate.effectiveLabelMr) },
                        )
                    }
                }
            }
            if (basic > 0) {
                val out = DaCalculator.compute(basic, selectedRate.percent)
                item {
                    ResultPrimaryCard(
                        titleMr = "${selectedRate.effectiveLabelMr} पर्यंत",
                        headlineLabelMr = stringResource(R.string.da_monthly_label),
                        headlineValue = formatINR(out.monthlyDa),
                        rows = listOf(
                            stringResource(R.string.da_basic_label_short) to formatINR(out.basic),
                            stringResource(R.string.da_rate_pct) to "${out.ratePct} %",
                            stringResource(R.string.da_annual_label) to formatINR(out.annualDa),
                            stringResource(R.string.da_total_emolument) to formatINR(out.totalEmolument),
                            stringResource(R.string.da_nps_deduction) to
                                formatINR(DaCalculator.npsEmployeeContribution(out.basic, out.ratePct)),
                        ),
                    )
                }
                item {
                    Text(stringResource(R.string.da_arrears_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp))
                }
                item {
                    Text(stringResource(R.string.da_old_rate_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(DaCalculator.RATES) { rate ->
                            FilterChip(
                                selected = oldRate == rate,
                                onClick = {
                                    oldRate = rate
                                    autoSave.markDirty(buildFormData())
                                },
                                label = { Text("${rate.percent.toInt()}%") },
                            )
                        }
                    }
                }
                // From → To date range for the arrears period.
                val effectiveFrom = fromMillis
                val effectiveTo = toMillis ?: System.currentTimeMillis()
                item {
                    Text(stringResource(R.string.da_diff_period_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold)
                }
                item {
                    Text(stringResource(R.string.da_diff_from),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                    DateField(
                        dateMillis = effectiveFrom,
                        onClick = { showFromPicker = true },
                        onClear = { fromMillis = null; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    Text(stringResource(R.string.da_diff_to),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                    DateField(
                        dateMillis = effectiveTo,
                        onClick = { showToPicker = true },
                        onClear = { toMillis = null; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.da_diff_nps_toggle),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f))
                        Switch(checked = npsOn, onCheckedChange = {
                            npsOn = it
                            autoSave.markDirty(buildFormData())
                        })
                    }
                }

                val validRange = effectiveFrom != null && effectiveTo >= effectiveFrom
                if (validRange && effectiveFrom != null && oldRate.percent < selectedRate.percent) {
                    val stmt = DaCalculator.differenceStatement(
                        basic, oldRate.percent, selectedRate.percent,
                        effectiveFrom, effectiveTo, npsApplicable = npsOn,
                    )
                    item {
                        Text(
                            text = stringResource(
                                R.string.da_diff_range_note,
                                PayFixation.formatDateMr(effectiveFrom),
                                PayFixation.formatDateMr(effectiveTo),
                                "${stmt.months}",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                    item {
                        SecondaryInfoCard(
                            titleMr = stringResource(R.string.da_arrears_result_title),
                            rows = buildList {
                                add(stringResource(R.string.da_arrears_per_month) to formatINR(stmt.perMonthDiff))
                                add(stringResource(R.string.da_arrears_months_count) to "${stmt.months}")
                                add(stringResource(R.string.da_diff_days_count) to "${stmt.totalDays}")
                                add(stringResource(R.string.da_arrears_total) to formatINR(stmt.totalDifference))
                                if (npsOn) {
                                    add(stringResource(R.string.da_diff_nps_total) to ("− " + formatINR(stmt.totalNps)))
                                }
                                add(stringResource(R.string.payfix_diff_net_plain) to formatINR(stmt.netPayable))
                            },
                        )
                    }
                    // On-screen month-wise "drawn → due (+difference)" statement.
                    item {
                        SecondaryInfoCard(
                            titleMr = stringResource(R.string.da_arrears_statement_title),
                            rows = stmt.rows.map { r ->
                                // Flag part-months so a pro-rated figure is never mistaken for
                                // a full month's arrears.
                                val label = if (r.days < r.daysInMonth)
                                    "${r.monthLabel}  (${r.days}/${r.daysInMonth} दिवस)"
                                else r.monthLabel
                                label to (formatINR(r.daDrawn) + " → " + formatINR(r.daDue) +
                                    "  (+" + formatINR(r.difference) + ")")
                            },
                        )
                    }
                    item {
                        val ctx = LocalContext.current
                        ExportExcelButton {
                            val rows = buildList {
                                add(listOf(XlsxExporter.header(ctx.getString(R.string.da_arrears_statement_title))))
                                add(listOf(
                                    XlsxExporter.text(ctx.getString(R.string.da_basic_label_short)),
                                    XlsxExporter.rupee(basic),
                                ))
                                add(listOf(
                                    XlsxExporter.text(ctx.getString(R.string.da_old_rate_label)),
                                    XlsxExporter.text("${oldRate.percent}% → ${selectedRate.percent}%"),
                                ))
                                add(listOf(
                                    XlsxExporter.text(ctx.getString(R.string.da_diff_from)),
                                    XlsxExporter.text(PayFixation.formatDateMr(effectiveFrom)),
                                    XlsxExporter.text(ctx.getString(R.string.da_diff_to)),
                                    XlsxExporter.text(PayFixation.formatDateMr(effectiveTo)),
                                ))
                                add(listOf(
                                    XlsxExporter.text(ctx.getString(R.string.da_diff_days_count)),
                                    XlsxExporter.text("${stmt.totalDays}"),
                                    XlsxExporter.text(ctx.getString(R.string.da_arrears_months_count)),
                                    XlsxExporter.text("${stmt.months}"),
                                ))
                                add(emptyList())
                                add(listOfNotNull(
                                    XlsxExporter.header(ctx.getString(R.string.export_col_month)),
                                    XlsxExporter.header(ctx.getString(R.string.payfix_diff_col_days)),
                                    XlsxExporter.header(ctx.getString(R.string.da_arrears_drawn)),
                                    XlsxExporter.header(ctx.getString(R.string.da_arrears_due)),
                                    XlsxExporter.header(ctx.getString(R.string.da_arrears_diff)),
                                    if (npsOn) XlsxExporter.header(ctx.getString(R.string.da_diff_nps_total)) else null,
                                    XlsxExporter.header(ctx.getString(R.string.payfix_diff_col_voucher)),
                                    XlsxExporter.header(ctx.getString(R.string.payfix_diff_col_date)),
                                ))
                                stmt.rows.forEach { r ->
                                    add(listOfNotNull(
                                        XlsxExporter.text(r.monthLabel),
                                        XlsxExporter.text("${r.days}/${r.daysInMonth}"),
                                        XlsxExporter.rupee(r.daDrawn),
                                        XlsxExporter.rupee(r.daDue),
                                        XlsxExporter.rupee(r.difference),
                                        if (npsOn) XlsxExporter.rupee(r.nps) else null,
                                        XlsxExporter.text(""),
                                        XlsxExporter.text(""),
                                    ))
                                }
                                add(listOfNotNull(
                                    XlsxExporter.label(ctx.getString(R.string.da_arrears_total)),
                                    XlsxExporter.text("${stmt.totalDays}"),
                                    XlsxExporter.rupee(stmt.totalDrawn),
                                    XlsxExporter.rupee(stmt.totalDue),
                                    XlsxExporter.rupee(stmt.totalDifference),
                                    if (npsOn) XlsxExporter.rupee(stmt.totalNps) else null,
                                    XlsxExporter.text(""),
                                    XlsxExporter.text(""),
                                ))
                                add(listOf(
                                    XlsxExporter.label(ctx.getString(R.string.payfix_diff_net_plain)),
                                    XlsxExporter.rupee(stmt.netPayable),
                                ))
                            }
                            XlsxExporter.writeAndShare(ctx, "DA_Difference_Statement", "DA Difference", rows)
                        }
                    }
                }
                item {
                    FormSaveExportButtons(
                        // Flush the pending debounce before leaving: navigating first
                        // would cancel it and drop the user's most recent edits.
                        onSave = {
                            autoSave.saveNow(buildFormData()) { navController.navigate("savedforms") }
                        },
                        onExport = {
                            FormExporter.exportAsExcel(
                                context = context,
                                form = SavedForm(
                                    formType = "DaCalculator",
                                    title = "DA Calculator — ${selectedRate.effectiveLabelMr}",
                                    data = buildFormData(),
                                    createdAt = System.currentTimeMillis(),
                                    updatedAt = System.currentTimeMillis(),
                                ),
                                fieldLabels = listOf(
                                    "basic" to "आधार वेतन",
                                    "selectedRate" to "महंगाई दर",
                                    "oldRate" to "जुनी दर",
                                    "fromDate" to "कालावधी - सुरुवात",
                                    "toDate" to "कालावधी - शेवट",
                                    "npsOn" to "NPS लागू",
                                ),
                            )
                        },
                        isSaving = autoSaveState.status == FormSyncStatus.SAVING,
                    )
                }
            } else {
                item {
                    Text(stringResource(R.string.da_enter_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 16.dp))
                }
            }
        }

        if (showFromPicker) {
            val dpState = rememberDatePickerState(initialSelectedDateMillis = fromMillis)
            DatePickerDialog(
                onDismissRequest = { showFromPicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        fromMillis = dpState.selectedDateMillis
                        autoSave.markDirty(buildFormData())
                        showFromPicker = false
                    }) { Text(stringResource(R.string.action_ok)) }
                },
                dismissButton = {
                    TextButton(onClick = { showFromPicker = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            ) { DatePicker(state = dpState) }
        }

        if (showToPicker) {
            val dpState = rememberDatePickerState(initialSelectedDateMillis = toMillis ?: System.currentTimeMillis())
            DatePickerDialog(
                onDismissRequest = { showToPicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        toMillis = dpState.selectedDateMillis
                        autoSave.markDirty(buildFormData())
                        showToPicker = false
                    }) { Text(stringResource(R.string.action_ok)) }
                },
                dismissButton = {
                    TextButton(onClick = { showToPicker = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            ) { DatePicker(state = dpState) }
        }
    }
}

/** Clickable, read-only date field the employee taps to pick a date. */
@Composable
private fun DateField(dateMillis: Long?, onClick: () -> Unit, onClear: () -> Unit) {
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
                text = shown ?: stringResource(R.string.da_diff_date_hint),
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
