package com.officerdiary.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.officerdiary.tools.GratuityCalculator
import com.officerdiary.tools.GratuityType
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GratuityCalculatorScreen(navController: NavController, formId: String? = null) {
    val context = LocalContext.current
    val (autoSaveState, autoSave) = useFormAutoSave(
        initialFormId = formId,
        formType = "GratuityCalculator",
        onSave = { data, existingId ->
            try {
                FormRepository.saveForm(
                    formType = "GratuityCalculator",
                    title = "Gratuity — ${data["years"]} years",
                    data = data,
                    existingId = existingId,
                )
            } catch (e: Exception) {
                FormSaveResult.Failure(e.message ?: "Unknown error")
            }
        }
    )

    var gratuityType by remember { mutableStateOf(GratuityType.RETIREMENT) }
    var basicStr by rememberSaveable { mutableStateOf("") }
    var daStr by rememberSaveable { mutableStateOf("") }
    var yearsStr by rememberSaveable { mutableStateOf("") }
    var monthsStr by rememberSaveable { mutableStateOf("0") }

    val basic by remember(basicStr) { derivedStateOf { basicStr.toLongOrNull() ?: 0L } }
    val daPct by remember(daStr) { derivedStateOf { daStr.toDoubleOrNull() ?: 0.0 } }
    val years by remember(yearsStr) { derivedStateOf { yearsStr.toIntOrNull() ?: 0 } }
    val monthsExtra by remember(monthsStr) { derivedStateOf { monthsStr.toIntOrNull() ?: 0 } }

    fun buildFormData() = mapOf(
        "gratuityType" to gratuityType.name,
        "basic" to basicStr,
        "da" to daStr,
        "years" to yearsStr,
        "months" to monthsStr,
    )

    // Restore a saved form when opened from "सेव केलेली नोंद".
    useFormRestore(formId) { d ->
        runCatching { GratuityType.valueOf(d.str("gratuityType", gratuityType.name)) }
            .getOrNull()?.let { gratuityType = it }
        basicStr = d.str("basic"); daStr = d.str("da")
        yearsStr = d.str("years"); monthsStr = d.str("months")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WorkHistory, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.gratuity_title),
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
                Text(stringResource(R.string.gratuity_type_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GratuityType.entries.forEach { t ->
                        FilterChip(
                            selected = gratuityType == t,
                            onClick = { gratuityType = t; autoSave.markDirty(buildFormData()) },
                            label = { Text(t.labelMr) },
                        )
                    }
                }
            }
            item {
                ToolNumberField(
                    label = stringResource(R.string.gratuity_basic_label),
                    value = basicStr, onChange = { basicStr = it; autoSave.markDirty(buildFormData()) },
                )
            }
            item {
                ToolDecimalField(
                    label = stringResource(R.string.gratuity_da_label),
                    value = daStr, onChange = { daStr = it; autoSave.markDirty(buildFormData()) }, suffix = "%",
                )
            }
            item {
                ToolNumberField(
                    label = stringResource(R.string.gratuity_years_label),
                    value = yearsStr, prefix = null, onChange = { yearsStr = it; autoSave.markDirty(buildFormData()) },
                )
            }
            item {
                ToolNumberField(
                    label = stringResource(R.string.gratuity_months_label),
                    value = monthsStr, prefix = null, onChange = { monthsStr = it; autoSave.markDirty(buildFormData()) },
                )
            }
            if (basic > 0 && daStr.isNotBlank() && (years > 0 || monthsExtra > 0)) {
                val out = GratuityCalculator.compute(gratuityType, basic, daPct, years, monthsExtra)
                val noteMr = buildString {
                    if (out.cappedAtCeiling) append("एकूण उपदान ₹२० लाख कमाल मर्यादेपर्यंत मर्यादित.\n")
                    append(out.ruleMr)
                }
                item {
                    ResultPrimaryCard(
                        titleMr = out.type.labelMr,
                        headlineLabelMr = stringResource(R.string.gratuity_payable_label),
                        headlineValue = formatINR(out.payableGratuity),
                        rows = listOf(
                            stringResource(R.string.gratuity_basic_label) to formatINR(out.basic),
                            stringResource(R.string.gratuity_da_amount) to formatINR(out.da),
                            stringResource(R.string.gratuity_emolument) to formatINR(out.emolument),
                            stringResource(R.string.gratuity_half_years) to "${out.sixMonthlyPeriods}",
                            stringResource(R.string.gratuity_formula_label) to out.multipleLabelMr,
                            stringResource(R.string.gratuity_raw) to formatINR(out.rawGratuity),
                        ),
                        footerNoteMr = noteMr,
                    )
                }
                item {
                    val ctx = LocalContext.current
                    ExportExcelButton {
                        val rows = XlsxExporter.kvSheet(
                            title = ctx.getString(R.string.gratuity_title) + " — " + out.type.labelMr,
                            itemHeader = ctx.getString(R.string.export_col_item),
                            valueHeader = ctx.getString(R.string.export_col_amount),
                            items = listOf(
                                ctx.getString(R.string.gratuity_basic_label) to XlsxExporter.rupee(out.basic),
                                ctx.getString(R.string.gratuity_da_amount) to XlsxExporter.rupee(out.da),
                                ctx.getString(R.string.gratuity_emolument) to XlsxExporter.rupee(out.emolument),
                                ctx.getString(R.string.gratuity_half_years) to XlsxExporter.number(out.sixMonthlyPeriods.toDouble(), 0),
                                ctx.getString(R.string.gratuity_raw) to XlsxExporter.rupee(out.rawGratuity),
                                ctx.getString(R.string.gratuity_payable_label) to XlsxExporter.rupee(out.payableGratuity),
                            ),
                        )
                        XlsxExporter.writeAndShare(ctx, "Gratuity", "Gratuity", rows)
                    }
                }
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
                                    formType = "GratuityCalculator",
                                    title = "उपदान गणक",
                                    data = buildFormData(),
                                    createdAt = System.currentTimeMillis(),
                                    updatedAt = System.currentTimeMillis(),
                                ),
                                fieldLabels = listOf(
                                                    "gratuityType" to "gratuityType",
                                                    "basic" to "मूळ वेतन",
                                                    "da" to "महागाई भत्ता",
                                                    "years" to "वर्षे",
                                                    "months" to "महिने",
                                ),
                            )
                        },
                        isSaving = autoSaveState.status == FormSyncStatus.SAVING,
                    )
                }
            } else {
                item {
                    Text(stringResource(R.string.gratuity_enter_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 16.dp))
                }
            }
        }
    }
}
