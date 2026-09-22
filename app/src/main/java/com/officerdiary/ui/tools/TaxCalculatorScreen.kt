package com.officerdiary.ui.tools

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.data.FormRepository
import com.officerdiary.data.FormSaveResult
import com.officerdiary.data.FormSyncStatus
import com.officerdiary.data.SavedForm
import com.officerdiary.data.bool
import com.officerdiary.data.str
import com.officerdiary.data.useFormAutoSave
import com.officerdiary.data.useFormRestore
import com.officerdiary.tools.FinancialYear
import com.officerdiary.tools.Form16Builder
import com.officerdiary.tools.Regime
import com.officerdiary.tools.TaxCalculator
import com.officerdiary.tools.TaxInput
import com.officerdiary.tools.TaxOutput
import com.officerdiary.ui.FormSaveExportButtons
import com.officerdiary.ui.FormSyncErrorBanner
import com.officerdiary.ui.FormSyncStatusIndicator
import com.officerdiary.util.FormExporter
import com.officerdiary.util.XlsxExporter
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaxCalculatorScreen(navController: NavController, formId: String? = null) {
    val context = LocalContext.current
    val (autoSaveState, autoSave) = useFormAutoSave(
        formType = "TaxCalculator",
        initialFormId = formId,
        onSave = { data, existingId ->
            try {
                FormRepository.saveForm(
                    formType = "TaxCalculator",
                    title = "Income Tax — Regime ${data["regime"] ?: "New"}",
                    data = data,
                    existingId = existingId,
                )
            } catch (e: Exception) {
                FormSaveResult.Failure(e.message ?: "Unknown error")
            }
        }
    )

    var fy by remember { mutableStateOf(FinancialYear.FY_2025_26) }
    var regime by remember { mutableStateOf(Regime.NEW) }
    var gross by rememberSaveable { mutableStateOf("") }
    var s80c by rememberSaveable { mutableStateOf("") }
    var s80d by rememberSaveable { mutableStateOf("") }
    var hra by rememberSaveable { mutableStateOf("") }
    var loan24b by rememberSaveable { mutableStateOf("") }
    var other by rememberSaveable { mutableStateOf("") }
    // NPS: employer 80CCD(2) applies to both regimes; employee 80CCD(1B) is old-regime only.
    var npsEmployer by rememberSaveable { mutableStateOf("") }
    var npsEmployee by rememberSaveable { mutableStateOf("") }
    // Form 16 identity fields (employee-supplied).
    var empName by rememberSaveable { mutableStateOf("") }
    var pan by rememberSaveable { mutableStateOf("") }
    var tan by rememberSaveable { mutableStateOf("") }
    var employerName by rememberSaveable { mutableStateOf("") }
    // 12-month salary & TDS (April → March) — feeds the annual gross and Form 16.
    /*
     * १२ महिन्यांचे वेतन व TDS — एकूण २४ खाने, सर्व हाताने टंकलेले.
     *
     * हे plain remember होते, त्यामुळे फोन फिरवताच सगळे पुसले जात होते, तर
     * शेजारची खाने (नाव, PAN, TAN) टिकत होती. यादीसाठी rememberSaveable ला
     * स्वतःचा Saver लागतो — इथे यादी एका ओळीत जोडून/तोडून साठवली जाते.
     * वेगळे चिन्ह () वापरले आहे जेणेकरून रकमेतील अक्षरांशी संघर्ष होणार नाही.
     */
    val monthListSaver = listSaver<SnapshotStateList<String>, String>(
        save = { it.toList() },
        restore = { mutableStateListOf(*it.toTypedArray()) },
    )
    val monthSalary = rememberSaveable(saver = monthListSaver) {
        mutableStateListOf(*Array(12) { "" })
    }
    val monthTds = rememberSaveable(saver = monthListSaver) {
        mutableStateListOf(*Array(12) { "" })
    }
    var useMonthly by rememberSaveable { mutableStateOf(true) }

    val monthlySalaryTotal by remember {
        derivedStateOf { monthSalary.sumOf { it.toDoubleOrNull() ?: 0.0 } }
    }
    val monthlyTdsTotal by remember {
        derivedStateOf { monthTds.sumOf { it.toDoubleOrNull() ?: 0.0 } }
    }
    // Annual gross: the 12-month total when that mode is on and filled, else the typed figure.
    val effectiveGross by remember {
        derivedStateOf {
            if (useMonthly && monthlySalaryTotal > 0) monthlySalaryTotal
            else gross.toDoubleOrNull() ?: 0.0
        }
    }

    val output by remember {
        derivedStateOf {
            val g = effectiveGross
            if (g <= 0) null
            else TaxCalculator.calculate(
                TaxInput(
                    grossAnnual = g,
                    regime = regime,
                    fy = fy,
                    section80C = s80c.toDoubleOrNull() ?: 0.0,
                    section80D = s80d.toDoubleOrNull() ?: 0.0,
                    hraExemption = hra.toDoubleOrNull() ?: 0.0,
                    homeLoanInterest24b = loan24b.toDoubleOrNull() ?: 0.0,
                    otherDeductions = other.toDoubleOrNull() ?: 0.0,
                    npsEmployer80CCD2 = npsEmployer.toDoubleOrNull() ?: 0.0,
                    npsEmployee80CCD1B = npsEmployee.toDoubleOrNull() ?: 0.0,
                )
            )
        }
    }

    fun buildFormData() = mapOf(
        "fy" to fy.name,
        "regime" to regime.name,
        "gross" to gross,
        "s80c" to s80c,
        "s80d" to s80d,
        "hra" to hra,
        "loan24b" to loan24b,
        "other" to other,
        "npsEmployer" to npsEmployer,
        "npsEmployee" to npsEmployee,
        "empName" to empName,
        "pan" to pan,
        "tan" to tan,
        "employerName" to employerName,
        // The 12-month table is the primary income input in the default (monthly) mode,
        // so it has to round-trip through save/reload like every other field.
        "useMonthly" to useMonthly,
        "monthSalary" to monthSalary.toList(),
        "monthTds" to monthTds.toList(),
    )

    // Restore a saved form when opened from "सेव केलेली नोंद".
    useFormRestore(formId) { d ->
        fy = runCatching { FinancialYear.valueOf(d.str("fy", fy.name)) }.getOrDefault(fy)
        regime = runCatching { Regime.valueOf(d.str("regime", regime.name)) }.getOrDefault(regime)
        gross = d.str("gross"); s80c = d.str("s80c"); s80d = d.str("s80d")
        hra = d.str("hra"); loan24b = d.str("loan24b"); other = d.str("other")
        npsEmployer = d.str("npsEmployer"); npsEmployee = d.str("npsEmployee")
        empName = d.str("empName"); pan = d.str("pan"); tan = d.str("tan")
        employerName = d.str("employerName")
        useMonthly = d.bool("useMonthly", useMonthly)
        (d["monthSalary"] as? List<*>)?.forEachIndexed { i, v ->
            if (i < monthSalary.size) monthSalary[i] = v as? String ?: ""
        }
        (d["monthTds"] as? List<*>)?.forEachIndexed { i, v ->
            if (i < monthTds.size) monthTds[i] = v as? String ?: ""
        }
    }

    /*
     * पडद्यावर रिकाम्या जागी टॅप केल्यास कीबोर्ड खाली जातो.
     * indication = null — अन्यथा पूर्ण पडद्यावर ripple उमटते.
     */
    val focusManager = LocalFocusManager.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { focusManager.clearFocus() },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Calculate, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.tax_title),
                                style = MaterialTheme.typography.titleLarge,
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
                    Text(stringResource(R.string.tax_fy_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = fy == FinancialYear.FY_2024_25,
                            onClick = { fy = FinancialYear.FY_2024_25; autoSave.markDirty(buildFormData()) },
                            label = { Text("२०२४-२५") })
                        FilterChip(selected = fy == FinancialYear.FY_2025_26,
                            onClick = { fy = FinancialYear.FY_2025_26; autoSave.markDirty(buildFormData()) },
                            label = { Text("२०२५-२६") })
                    }
                }
                item {
                    Text(stringResource(R.string.tax_regime_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = regime == Regime.NEW,
                            onClick = { regime = Regime.NEW; autoSave.markDirty(buildFormData()) },
                            label = { Text(stringResource(R.string.tax_regime_new)) })
                        FilterChip(selected = regime == Regime.OLD,
                            onClick = { regime = Regime.OLD; autoSave.markDirty(buildFormData()) },
                            label = { Text(stringResource(R.string.tax_regime_old)) })
                    }
                }
                // ── १२ महिन्यांचे वेतन / 12-Month Salary (feeds Form 16) ──
                item {
                    MonthlySalaryCard(
                        salary = monthSalary,
                        tds = monthTds,
                        useMonthly = useMonthly,
                        onUseMonthly = { useMonthly = it; autoSave.markDirty(buildFormData()) },
                        salaryTotal = monthlySalaryTotal,
                        tdsTotal = monthlyTdsTotal,
                        onChanged = { autoSave.markDirty(buildFormData()) },
                    )
                }
                if (!(useMonthly && monthlySalaryTotal > 0)) {
                    item {
                        NumberField(
                            label = stringResource(R.string.tax_gross_label),
                            value = gross,
                            onChange = { gross = it.filter { ch -> ch.isDigit() }; autoSave.markDirty(buildFormData()) },
                        )
                    }
                }
                item {
                    NumberField(
                        label = stringResource(R.string.tax_nps_employer),
                        value = npsEmployer,
                        onChange = { npsEmployer = it.filter { ch -> ch.isDigit() }; autoSave.markDirty(buildFormData()) },
                    )
                    Text(
                        text = stringResource(R.string.tax_nps_employer_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 2.dp, start = 4.dp),
                    )
                }
                if (regime == Regime.OLD) {
                    item {
                        Text(stringResource(R.string.tax_old_deductions_header),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp))
                    }
                    item {
                        NumberField(
                            label = stringResource(R.string.tax_80c),
                            value = s80c, onChange = { s80c = it.filter { ch -> ch.isDigit() }; autoSave.markDirty(buildFormData()) },
                        )
                    }
                    item {
                        NumberField(
                            label = stringResource(R.string.tax_80d),
                            value = s80d, onChange = { s80d = it.filter { ch -> ch.isDigit() }; autoSave.markDirty(buildFormData()) },
                        )
                    }
                    item {
                        NumberField(
                            label = stringResource(R.string.tax_nps_employee),
                            value = npsEmployee, onChange = { npsEmployee = it.filter { ch -> ch.isDigit() }; autoSave.markDirty(buildFormData()) },
                        )
                    }
                    item {
                        NumberField(
                            label = stringResource(R.string.tax_hra),
                            value = hra, onChange = { hra = it.filter { ch -> ch.isDigit() }; autoSave.markDirty(buildFormData()) },
                        )
                    }
                    item {
                        NumberField(
                            label = stringResource(R.string.tax_loan24b),
                            value = loan24b, onChange = { loan24b = it.filter { ch -> ch.isDigit() }; autoSave.markDirty(buildFormData()) },
                        )
                    }
                    item {
                        NumberField(
                            label = stringResource(R.string.tax_other),
                            value = other, onChange = { other = it.filter { ch -> ch.isDigit() }; autoSave.markDirty(buildFormData()) },
                        )
                    }
                }
                output?.let { out ->
                    item { Spacer(Modifier.height(4.dp)) }
                    item { ResultCard(out) }
                    // Against the TDS actually deducted month-wise: what is still payable / refundable.
                    if (monthlyTdsTotal > 0) {
                        item {
                            val balance = out.totalTax - monthlyTdsTotal
                            SecondaryInfoCard(
                                titleMr = stringResource(R.string.tax_months_title),
                                rows = buildList {
                                    add(stringResource(R.string.tax_months_tds_paid) to formatRupee(monthlyTdsTotal))
                                    add(stringResource(R.string.tax_total_tax_label) to formatRupee(out.totalTax))
                                    if (balance >= 0) {
                                        add(stringResource(R.string.tax_months_balance) to formatRupee(balance))
                                    } else {
                                        add(stringResource(R.string.tax_months_refund) to formatRupee(-balance))
                                    }
                                },
                            )
                        }
                    }
                    item { SlabBreakdown(out) }
                    item {
                        val ctx = LocalContext.current
                        ExportExcelButton {
                            val items = listOf(
                                ctx.getString(R.string.tax_fy_label) to XlsxExporter.text(out.fyLabelMr),
                                ctx.getString(R.string.tax_regime_label) to XlsxExporter.text(out.regimeLabelMr),
                                ctx.getString(R.string.tax_total_deductions) to XlsxExporter.rupee(out.totalDeductions),
                                ctx.getString(R.string.tax_taxable_income) to XlsxExporter.rupee(out.taxableIncome),
                                ctx.getString(R.string.tax_base_tax) to XlsxExporter.rupee(out.baseTax),
                                ctx.getString(R.string.tax_rebate_87a) to XlsxExporter.rupee(out.rebate87A),
                                ctx.getString(R.string.tax_cess) to XlsxExporter.rupee(out.cess),
                                ctx.getString(R.string.tax_total_tax_label) to XlsxExporter.rupee(out.totalTax),
                                ctx.getString(R.string.tax_net_annual) to XlsxExporter.rupee(out.netAnnual),
                                ctx.getString(R.string.tax_net_monthly) to XlsxExporter.rupee(out.netMonthly),
                                ctx.getString(R.string.tax_effective_rate) to XlsxExporter.number(out.effectiveRatePct, 2),
                            )
                            val rows = XlsxExporter.kvSheet(
                                title = ctx.getString(R.string.tax_title),
                                itemHeader = ctx.getString(R.string.export_col_item),
                                valueHeader = ctx.getString(R.string.export_col_amount),
                                items = items,
                            )
                            XlsxExporter.writeAndShare(ctx, "IncomeTax", "Income Tax", rows)
                        }
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                    item {
                        Form16Section(
                            empName = empName,
                            onEmpName = { empName = it; autoSave.markDirty(buildFormData()) },
                            pan = pan,
                            onPan = {
                                pan = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(10)
                                autoSave.markDirty(buildFormData())
                            },
                            tan = tan,
                            onTan = {
                                tan = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(10)
                                autoSave.markDirty(buildFormData())
                            },
                            employerName = employerName,
                            onEmployerName = { employerName = it; autoSave.markDirty(buildFormData()) },
                            monthlySalary = monthSalary.map { it.toDoubleOrNull() ?: 0.0 },
                            monthlyTds = monthTds.map { it.toDoubleOrNull() ?: 0.0 },
                            input = TaxInput(
                                grossAnnual = effectiveGross,
                                regime = regime, fy = fy,
                                section80C = s80c.toDoubleOrNull() ?: 0.0,
                                section80D = s80d.toDoubleOrNull() ?: 0.0,
                                hraExemption = hra.toDoubleOrNull() ?: 0.0,
                                homeLoanInterest24b = loan24b.toDoubleOrNull() ?: 0.0,
                                otherDeductions = other.toDoubleOrNull() ?: 0.0,
                                npsEmployer80CCD2 = npsEmployer.toDoubleOrNull() ?: 0.0,
                                npsEmployee80CCD1B = npsEmployee.toDoubleOrNull() ?: 0.0,
                            ),
                            out = out,
                        )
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
                                        formType = "TaxCalculator",
                                        title = "आयकर गणक",
                                        data = buildFormData(),
                                        createdAt = System.currentTimeMillis(),
                                        updatedAt = System.currentTimeMillis(),
                                    ),
                                    fieldLabels = listOf(
                                                        "fy" to "fy",
                                                        "regime" to "करप्रणाली",
                                                        "gross" to "एकूण उत्पन्न",
                                                        "hra" to "घरभाडे भत्ता",
                                                        "other" to "other",
                                                        "npsEmployer" to "npsEmployer",
                                                        "npsEmployee" to "npsEmployee",
                                                        "empName" to "कर्मचाऱ्याचे नाव",
                                                        "pan" to "PAN",
                                                        "tan" to "tan",
                                    ),
                                )
                            },
                            isSaving = autoSaveState.status == FormSyncStatus.SAVING,
                        )
                    }
                } ?: run {
                    item {
                        Text(
                            text = stringResource(R.string.tax_enter_income_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 24.dp),
                        )
                    }
                }
            }
        }

    }
}

/** Financial-year salary months, April → March, matching Form 16's month-wise table. */
private val FY_MONTHS_MR = listOf(
    "एप्रिल / April", "मे / May", "जून / June", "जुलै / July",
    "ऑगस्ट / August", "सप्टेंबर / September", "ऑक्टोबर / October", "नोव्हेंबर / November",
    "डिसेंबर / December", "जानेवारी / January", "फेब्रुवारी / February", "मार्च / March",
)

/**
 * १२ महिन्यांचे वेतन — month-wise gross salary and TDS for the financial year. The total is used
 * as the annual gross (when enabled) and the same figures are carried into Form No. 16.
 */
@Composable
private fun MonthlySalaryCard(
    salary: MutableList<String>,
    tds: MutableList<String>,
    useMonthly: Boolean,
    onUseMonthly: (Boolean) -> Unit,
    salaryTotal: Double,
    tdsTotal: Double,
    /** Notifies the caller so edits to this table reach auto-save like every other field. */
    onChanged: () -> Unit = {},
) {
    var fillValue by rememberSaveable { mutableStateOf("") }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(stringResource(R.string.tax_months_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.tax_months_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = useMonthly, onCheckedChange = onUseMonthly)
                Text(stringResource(R.string.tax_months_use_toggle),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f))
            }
            // Quick fill: same salary in every month (the common case for a fixed pay).
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp),
            ) {
                OutlinedTextField(
                    value = fillValue,
                    onValueChange = { fillValue = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.tax_months_fill_all)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    prefix = { Text("₹") },
                )
                Button(
                    onClick = {
                        if (fillValue.isNotBlank()) {
                            repeat(12) { salary[it] = fillValue }
                            onChanged()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                ) { Text("✓") }
            }
            Spacer(Modifier.height(4.dp))
            // Column header.
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(stringResource(R.string.tax_months_col_month),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.1f))
                Text(stringResource(R.string.tax_months_col_salary),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.tax_months_col_tds),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
            FY_MONTHS_MR.forEachIndexed { i, m ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(m, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1.1f))
                    OutlinedTextField(
                        value = salary[i],
                        onValueChange = { salary[i] = it.filter { c -> c.isDigit() }; onChanged() },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        textStyle = MaterialTheme.typography.bodySmall,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    OutlinedTextField(
                        value = tds[i],
                        onValueChange = { tds[i] = it.filter { c -> c.isDigit() }; onChanged() },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        textStyle = MaterialTheme.typography.bodySmall,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.tax_months_total),
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(formatRupee(salaryTotal),
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary)
                    }
                    if (tdsTotal > 0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.tax_months_tds_paid),
                                style = MaterialTheme.typography.bodyMedium)
                            Text(formatRupee(tdsTotal),
                                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        prefix = { Text("₹") },
    )
}

@Composable
private fun TextInputField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    isError: Boolean = false,
    supporting: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        supportingText = supporting?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Form 16 (Part B) generator — identity fields + Excel export for either regime. */
@Composable
private fun Form16Section(
    empName: String, onEmpName: (String) -> Unit,
    pan: String, onPan: (String) -> Unit,
    tan: String, onTan: (String) -> Unit,
    employerName: String, onEmployerName: (String) -> Unit,
    monthlySalary: List<Double>,
    monthlyTds: List<Double>,
    input: TaxInput,
    out: TaxOutput,
) {
    val ctx = LocalContext.current
    val panError = pan.isNotEmpty() && !Form16Builder.isValidPan(pan)
    val tanError = tan.isNotEmpty() && !Form16Builder.isValidTan(tan)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.form16_title),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.form16_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            TextInputField(stringResource(R.string.form16_emp_name), empName, onEmpName)
            TextInputField(stringResource(R.string.form16_pan), pan, onPan,
                isError = panError, supporting = if (panError) "उदा. ABCDE1234F" else null)
            TextInputField(stringResource(R.string.form16_tan), tan, onTan,
                isError = tanError, supporting = if (tanError) "उदा. MUMB12345C" else null)
            TextInputField(stringResource(R.string.form16_employer), employerName, onEmployerName)
            Button(
                onClick = {
                    val msg = when {
                        empName.isBlank() -> ctx.getString(R.string.form16_err_name)
                        !Form16Builder.isValidPan(pan) -> ctx.getString(R.string.form16_err_pan)
                        !Form16Builder.isValidTan(tan) -> ctx.getString(R.string.form16_err_tan)
                        else -> null
                    }
                    if (msg != null) {
                        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                    } else {
                        val rows = Form16Builder.build(
                            Form16Builder.Identity(empName.trim(), pan, tan, employerName.trim()),
                            input, out, monthlySalary, monthlyTds,
                        )
                        val ok = XlsxExporter.writeAndShare(ctx, "Form16_${pan.trim().uppercase()}", "Form 16", rows)
                        if (!ok) Toast.makeText(ctx, ctx.getString(R.string.form16_err_export), Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Icon(Icons.Filled.Description, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.form16_generate), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ResultCard(out: TaxOutput) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "${out.regimeLabelMr} · ${out.fyLabelMr}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.tax_total_tax_label),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
            )
            Text(
                text = formatRupee(out.totalTax),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.tax_monthly_tds, formatRupee(out.monthlyTds)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
            )
            Spacer(Modifier.height(12.dp))
            DetailRow(stringResource(R.string.tax_total_deductions), formatRupee(out.totalDeductions))
            DetailRow(stringResource(R.string.tax_taxable_income), formatRupee(out.taxableIncome))
            DetailRow(stringResource(R.string.tax_base_tax), formatRupee(out.baseTax))
            if (out.rebate87A > 0) {
                DetailRow(stringResource(R.string.tax_rebate_87a), "− " + formatRupee(out.rebate87A))
            }
            DetailRow(stringResource(R.string.tax_cess), formatRupee(out.cess))
            Spacer(Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(10.dp)) {
                    DetailRow(stringResource(R.string.tax_net_annual), formatRupee(out.netAnnual), bold = true)
                    DetailRow(stringResource(R.string.tax_net_monthly), formatRupee(out.netMonthly), bold = true)
                    DetailRow(stringResource(R.string.tax_effective_rate),
                        String.format(Locale.ENGLISH, "%.2f", out.effectiveRatePct) + " %")
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f),
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal)
        Text(value, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun SlabBreakdown(out: TaxOutput) {
    if (out.slabs.isEmpty()) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(stringResource(R.string.tax_slab_breakdown_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            out.slabs.forEach { slab ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(slab.rangeLabel, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = formatRupee(slab.taxableInThisSlab) + "  @  " +
                                String.format(Locale.ENGLISH, "%.0f", slab.rate * 100) + " %",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        )
                    }
                    Text(
                        text = formatRupee(slab.tax),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

private val inrFormat = NumberFormat.getNumberInstance(Locale("en", "IN"))
private fun formatRupee(amount: Double): String =
    "₹" + inrFormat.format(amount.toLong())
