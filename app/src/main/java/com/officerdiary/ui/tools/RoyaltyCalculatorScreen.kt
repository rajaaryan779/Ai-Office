package com.officerdiary.ui.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Landscape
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.data.FormRepository
import com.officerdiary.data.FormSaveResult
import com.officerdiary.data.FormSyncStatus
import com.officerdiary.data.SavedForm
import com.officerdiary.data.bool
import com.officerdiary.data.millis
import com.officerdiary.data.str
import com.officerdiary.data.useFormAutoSave
import com.officerdiary.data.useFormRestore
import com.officerdiary.tools.RoyaltyCalculator
import com.officerdiary.tools.RoyaltyMaterial
import com.officerdiary.ui.FormSaveExportButtons
import com.officerdiary.ui.FormSyncErrorBanner
import com.officerdiary.ui.FormSyncStatusIndicator
import com.officerdiary.util.FormExporter
import com.officerdiary.util.XlsxExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoyaltyCalculatorScreen(navController: NavController, formId: String? = null) {
    val context = LocalContext.current
    val (autoSaveState, autoSave) = useFormAutoSave(
        initialFormId = formId,
        formType = "RoyaltyCalculator",
        onSave = { data, existingId ->
            try {
                FormRepository.saveForm(
                    formType = "RoyaltyCalculator",
                    title = "Royalty — ${data["city"] ?: "Entry"}",
                    data = data,
                    existingId = existingId,
                )
            } catch (e: Exception) {
                FormSaveResult.Failure(e.message ?: "Unknown error")
            }
        }
    )

    var material by remember { mutableStateOf(RoyaltyCalculator.MATERIALS.first()) }
    var cityStr by rememberSaveable { mutableStateOf("") }
    var quantityStr by rememberSaveable { mutableStateOf("") }
    var rateStr by rememberSaveable { mutableStateOf(material.sampleRate.toString()) }
    var leadStr by rememberSaveable { mutableStateOf("") }
    var leadRateStr by rememberSaveable { mutableStateOf("") }
    var cessStr by rememberSaveable { mutableStateOf("") }
    var recoveredStr by rememberSaveable { mutableStateOf("") }

    val quantity by remember(quantityStr) { derivedStateOf { quantityStr.toDoubleOrNull() ?: 0.0 } }
    val rate by remember(rateStr) { derivedStateOf { rateStr.toLongOrNull() ?: 0L } }
    val leadKm by remember(leadStr) { derivedStateOf { leadStr.toDoubleOrNull() ?: 0.0 } }
    val leadRate by remember(leadRateStr) { derivedStateOf { leadRateStr.toLongOrNull() ?: 0L } }
    val cess by remember(cessStr) { derivedStateOf { cessStr.toDoubleOrNull() ?: 0.0 } }
    val recovered by remember(recoveredStr) { derivedStateOf { recoveredStr.toLongOrNull() ?: 0L } }

    fun buildFormData() = mapOf(
        "material" to material.id,
        "city" to cityStr,
        "quantity" to quantityStr,
        "rate" to rateStr,
        "lead" to leadStr,
        "leadRate" to leadRateStr,
        "cess" to cessStr,
        "recovered" to recoveredStr,
    )

    // Restore a saved form when opened from "सेव केलेली नोंद".
    useFormRestore(formId) { d ->
        RoyaltyCalculator.MATERIALS.firstOrNull { it.id == d.str("material") }
            ?.let { material = it }
        cityStr = d.str("city"); quantityStr = d.str("quantity")
        rateStr = d.str("rate"); leadStr = d.str("lead")
        leadRateStr = d.str("leadRate"); cessStr = d.str("cess")
        recoveredStr = d.str("recovered")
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
                            Icon(Icons.Filled.Landscape, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.royalty_title),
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
                    Text(stringResource(R.string.royalty_material_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(RoyaltyCalculator.MATERIALS) { m: RoyaltyMaterial ->
                            FilterChip(
                                selected = material.id == m.id,
                                onClick = { material = m; rateStr = m.sampleRate.toString(); autoSave.markDirty(buildFormData()) },
                                label = { Text(m.nameMr) },
                            )
                        }
                    }
                }
                item {
                    ToolTextField(
                        label = stringResource(R.string.royalty_city_label),
                        value = cityStr, onChange = { cityStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    ToolDecimalField(
                        label = stringResource(R.string.royalty_quantity_label, material.unit.labelMr),
                        value = quantityStr, onChange = { quantityStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.royalty_rate_label, material.unit.labelMr),
                        value = rateStr, onChange = { rateStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    ToolDecimalField(
                        label = stringResource(R.string.royalty_lead_label),
                        value = leadStr, onChange = { leadStr = it; autoSave.markDirty(buildFormData()) }, suffix = "कि.मी.",
                    )
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.royalty_lead_rate_label, material.unit.labelMr),
                        value = leadRateStr, onChange = { leadRateStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    Text(stringResource(R.string.royalty_rate_verify_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                        modifier = Modifier.padding(horizontal = 4.dp))
                }
                item {
                    ToolDecimalField(
                        label = stringResource(R.string.royalty_cess_label),
                        value = cessStr, onChange = { cessStr = it; autoSave.markDirty(buildFormData()) }, suffix = "%",
                    )
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.royalty_recovered_label),
                        value = recoveredStr, onChange = { recoveredStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }

                if (quantity > 0 && rate > 0) {
                    val out = RoyaltyCalculator.compute(quantity, rate, leadKm, leadRate, cess, recovered)
                    item {
                        ResultPrimaryCard(
                            titleMr = material.nameMr + (if (cityStr.isNotBlank()) " · $cityStr" else ""),
                            headlineLabelMr = stringResource(R.string.royalty_total_due),
                            headlineValue = formatINR(out.totalDue),
                            rows = buildList {
                                add(stringResource(R.string.royalty_qty_x_rate) to
                                    ("${quantityStr} ${material.unit.labelMr} × " + formatINR(out.rate)))
                                add(stringResource(R.string.royalty_royalty) to formatINR(out.royalty))
                                if (out.leadCharge > 0) add(
                                    (stringResource(R.string.royalty_lead_charge) + " (${leadStr} कि.मी.)") to
                                        formatINR(out.leadCharge))
                                if (out.cess > 0) add(stringResource(R.string.royalty_cess_amount) to formatINR(out.cess))
                                if (out.recovered > 0) {
                                    add(stringResource(R.string.royalty_recovered_label) to formatINR(out.recovered))
                                    add(stringResource(R.string.royalty_shortfall) to formatINR(out.shortfall))
                                }
                            },
                            footerNoteMr = stringResource(R.string.royalty_note),
                        )
                    }
                    item {
                        Text(RoyaltyCalculator.RULE,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 4.dp))
                    }
                    item {
                        val ctx = LocalContext.current
                        ExportExcelButton {
                            val rows = buildList {
                                add(listOf(XlsxExporter.header(ctx.getString(R.string.royalty_title))))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.royalty_material_label)), XlsxExporter.text(material.nameMr)))
                                if (cityStr.isNotBlank())
                                    add(listOf(XlsxExporter.text(ctx.getString(R.string.royalty_city_label)), XlsxExporter.text(cityStr)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.royalty_quantity_label, material.unit.labelMr)), XlsxExporter.number(out.quantity, 2)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.royalty_rate_label, material.unit.labelMr)), XlsxExporter.rupee(out.rate)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.royalty_royalty)), XlsxExporter.rupee(out.royalty)))
                                if (out.leadCharge > 0) {
                                    add(listOf(XlsxExporter.text(ctx.getString(R.string.royalty_lead_label)), XlsxExporter.number(out.leadKm, 2)))
                                    add(listOf(XlsxExporter.text(ctx.getString(R.string.royalty_lead_charge)), XlsxExporter.rupee(out.leadCharge)))
                                }
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.royalty_cess_amount)), XlsxExporter.rupee(out.cess)))
                                add(listOf(XlsxExporter.label(ctx.getString(R.string.royalty_total_due)), XlsxExporter.rupee(out.totalDue)))
                                if (out.recovered > 0) {
                                    add(listOf(XlsxExporter.text(ctx.getString(R.string.royalty_recovered_label)), XlsxExporter.rupee(out.recovered)))
                                    add(listOf(XlsxExporter.label(ctx.getString(R.string.royalty_shortfall)), XlsxExporter.rupee(out.shortfall)))
                                }
                                add(emptyList())
                                add(listOf(XlsxExporter.text(RoyaltyCalculator.RULE)))
                            }
                            XlsxExporter.writeAndShare(ctx, "Royalty", "Royalty", rows)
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
                                        formType = "RoyaltyCalculator",
                                        title = "स्वामित्वधन गणक",
                                        data = buildFormData(),
                                        createdAt = System.currentTimeMillis(),
                                        updatedAt = System.currentTimeMillis(),
                                    ),
                                    fieldLabels = listOf(
                                                        "material" to "सामग्री",
                                                        "city" to "city",
                                                        "quantity" to "परिमाण",
                                                        "rate" to "दर",
                                                        "lead" to "lead",
                                                        "leadRate" to "leadRate",
                                                        "cess" to "cess",
                                                        "recovered" to "recovered",
                                    ),
                                )
                            },
                            isSaving = autoSaveState.status == FormSyncStatus.SAVING,
                        )
                    }
                } else {
                    item {
                        Text(stringResource(R.string.royalty_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 16.dp))
                    }
                }
            }
        }

    }
}
