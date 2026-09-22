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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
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
import com.officerdiary.data.int
import com.officerdiary.data.millis
import com.officerdiary.data.str
import com.officerdiary.data.useFormAutoSave
import com.officerdiary.data.useFormRestore
import com.officerdiary.tools.DaCalculator
import com.officerdiary.tools.DaRate
import com.officerdiary.tools.LeaveEncashment
import com.officerdiary.tools.Mtr19Bill
import com.officerdiary.ui.FormSaveExportButtons
import com.officerdiary.ui.FormSyncErrorBanner
import com.officerdiary.ui.FormSyncStatusIndicator
import com.officerdiary.util.FormExporter
import com.officerdiary.util.XlsxExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaveEncashmentScreen(navController: NavController, formId: String? = null) {
    val context = LocalContext.current
    val (autoSaveState, autoSave) = useFormAutoSave(
        initialFormId = formId,
        formType = "LeaveEncashment",
        onSave = { data, existingId ->
            try {
                FormRepository.saveForm(
                    formType = "LeaveEncashment",
                    title = "Leave Encashment — ${data["name"] ?: "Entry"}",
                    data = data,
                    existingId = existingId,
                )
            } catch (e: Exception) {
                FormSaveResult.Failure(e.message ?: "Unknown error")
            }
        }
    )

    var nameStr by rememberSaveable { mutableStateOf("") }
    var basicStr by rememberSaveable { mutableStateOf("") }
    var elDaysStr by rememberSaveable { mutableStateOf("") }
    var daRate by remember { mutableStateOf(DaCalculator.RATES.last()) }
    // MTR-19 bill (देयक) identity fields.
    var officeStr by rememberSaveable { mutableStateOf("") }
    var designationStr by rememberSaveable { mutableStateOf("") }
    var headStr by rememberSaveable { mutableStateOf("") }
    var billNoStr by rememberSaveable { mutableStateOf("") }
    var billDateStr by rememberSaveable { mutableStateOf("") }
    var treasuryStr by rememberSaveable { mutableStateOf("") }
    var ddoStr by rememberSaveable { mutableStateOf("") }
    var retireDateStr by rememberSaveable { mutableStateOf("") }

    val basic by remember(basicStr) { derivedStateOf { basicStr.toLongOrNull() ?: 0L } }
    val elDays by remember(elDaysStr) { derivedStateOf { elDaysStr.toIntOrNull() ?: 0 } }

    fun buildFormData() = mapOf(
        "name" to nameStr,
        "basic" to basicStr,
        "daRate" to daRate.percent,
        "elDays" to elDaysStr,
        // MTR-19 bill details. billDate/treasury/ddo/retireDate were missing entirely,
        // so those four fields could never be saved.
        "office" to officeStr,
        "designation" to designationStr,
        "head" to headStr,
        "billNo" to billNoStr,
        "billDate" to billDateStr,
        "treasury" to treasuryStr,
        "ddo" to ddoStr,
        "retireDate" to retireDateStr,
    )

    // Restore a saved form when opened from "सेव केलेली नोंद".
    useFormRestore(formId) { d ->
        nameStr = d.str("name"); basicStr = d.str("basic"); elDaysStr = d.str("elDays")
        (d["daRate"] as? Number)?.toDouble()?.let { pct ->
            DaCalculator.RATES.firstOrNull { it.percent == pct }?.let { daRate = it }
        }
        officeStr = d.str("office"); designationStr = d.str("designation")
        headStr = d.str("head"); billNoStr = d.str("billNo")
        billDateStr = d.str("billDate"); treasuryStr = d.str("treasury")
        ddoStr = d.str("ddo"); retireDateStr = d.str("retireDate")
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
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.leave_title),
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
                    ToolTextField(
                        label = stringResource(R.string.leave_name_label),
                        value = nameStr, onChange = { nameStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.leave_basic_label),
                        value = basicStr, onChange = { basicStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    Text(stringResource(R.string.leave_da_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(DaCalculator.RATES) { rate: DaRate ->
                            FilterChip(
                                selected = daRate == rate,
                                onClick = { daRate = rate; autoSave.markDirty(buildFormData()) },
                                label = { Text("${rate.percent.toInt()}%") },
                            )
                        }
                    }
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.leave_eldays_label),
                        value = elDaysStr, prefix = null, onChange = { elDaysStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }
                // ── देयक तपशील (MTR-19) ──
                item {
                    Text(stringResource(R.string.leave_bill_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp))
                    Text(stringResource(R.string.leave_bill_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 2.dp))
                }
                item { ToolTextField(stringResource(R.string.leave_bill_office), officeStr) { officeStr = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.leave_bill_designation), designationStr) { designationStr = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.leave_bill_head), headStr) { headStr = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.leave_bill_no), billNoStr) { billNoStr = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.leave_bill_date), billDateStr) { billDateStr = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.leave_bill_treasury), treasuryStr) { treasuryStr = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.leave_bill_ddo), ddoStr) { ddoStr = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.leave_bill_retire_date), retireDateStr) { retireDateStr = it; autoSave.markDirty(buildFormData()) } }

                if (basic > 0 && elDays > 0) {
                    val out = LeaveEncashment.compute(basic, daRate.percent, elDays)
                    item {
                        ResultPrimaryCard(
                            titleMr = stringResource(R.string.leave_result_title),
                            headlineLabelMr = stringResource(R.string.leave_encashment_label),
                            headlineValue = formatINR(out.encashment),
                            rows = listOf(
                                stringResource(R.string.leave_basic_label) to formatINR(out.basic),
                                stringResource(R.string.da_rate_pct) to "${out.daPct.toInt()} %",
                                stringResource(R.string.leave_emolument_label) to formatINR(out.emolument),
                                stringResource(R.string.leave_perday_label) to formatINR(out.perDay),
                                stringResource(R.string.leave_days_allowed_label) to "${out.elDaysAllowed}",
                            ),
                            footerNoteMr = if (out.capped) stringResource(R.string.leave_capped_note) else null,
                        )
                    }
                    item {
                        Column {
                            Text(stringResource(R.string.tribal_rule_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 4.dp))
                            Text(LeaveEncashment.RULE,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                        }
                    }
                    item {
                        val ctx = LocalContext.current
                        ExportExcelButton {
                            val rows = buildList {
                                add(listOf(XlsxExporter.header(ctx.getString(R.string.leave_result_title))))
                                add(listOf(
                                    XlsxExporter.text(ctx.getString(R.string.leave_name_label)),
                                    XlsxExporter.text(nameStr.ifBlank { "—" }),
                                ))
                                add(emptyList())
                                add(listOf(
                                    XlsxExporter.label(ctx.getString(R.string.export_col_item)),
                                    XlsxExporter.label(ctx.getString(R.string.export_col_amount)),
                                ))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.leave_basic_label)), XlsxExporter.rupee(out.basic)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.da_rate_pct)), XlsxExporter.text("${out.daPct}%")))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.leave_emolument_label)), XlsxExporter.rupee(out.emolument)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.leave_perday_label)), XlsxExporter.rupee(out.perDay)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.leave_days_allowed_label)), XlsxExporter.number(out.elDaysAllowed.toDouble(), 0)))
                                add(listOf(XlsxExporter.label(ctx.getString(R.string.leave_encashment_label)), XlsxExporter.rupee(out.encashment)))
                                add(emptyList())
                                add(listOf(XlsxExporter.label(ctx.getString(R.string.tribal_rule_title))))
                                add(listOf(XlsxExporter.text(LeaveEncashment.RULE)))
                            }
                            val fname = "Leave_Encashment_" + nameStr.ifBlank { "statement" }
                            XlsxExporter.writeAndShare(ctx, fname, "Leave Encashment", rows)
                        }
                    }
                    // MTR-19 bill with live formulas.
                    item {
                        val ctx = LocalContext.current
                        Button(
                            onClick = {
                                val billRows = Mtr19Bill.build(
                                    Mtr19Bill.BillInfo(
                                        employeeName = nameStr.trim(),
                                        designation = designationStr.trim(),
                                        office = officeStr.trim(),
                                        headOfAccount = headStr.trim(),
                                        billNo = billNoStr.trim(),
                                        billDate = billDateStr.trim(),
                                        treasury = treasuryStr.trim(),
                                        ddoCode = ddoStr.trim(),
                                        retireDate = retireDateStr.trim(),
                                    ),
                                    out,
                                )
                                val fn = "MTR19_Leave_Encashment_" + nameStr.ifBlank { "bill" }
                                XlsxExporter.writeAndShare(ctx, fn, "MTR-19", billRows)
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.ReceiptLong, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.leave_bill_generate),
                                fontWeight = FontWeight.SemiBold)
                        }
                    }
                    item { Spacer(Modifier.padding(bottom = 8.dp)) }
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
                                        formType = "LeaveEncashment",
                                        title = "रजा रोखीकरण",
                                        data = buildFormData(),
                                        createdAt = System.currentTimeMillis(),
                                        updatedAt = System.currentTimeMillis(),
                                    ),
                                    fieldLabels = listOf(
                                                        "name" to "नाव",
                                                        "basic" to "मूळ वेतन",
                                                        "daRate" to "महागाई भत्ता दर",
                                                        "elDays" to "elDays",
                                                        "office" to "office",
                                                        "designation" to "designation",
                                                        "head" to "head",
                                                        "billNo" to "billNo",
                                                        "billDate" to "billDate",
                                                        "treasury" to "treasury",
                                    ),
                                )
                            },
                            isSaving = autoSaveState.status == FormSyncStatus.SAVING,
                        )
                    }
                } else {
                    item {
                        Text(stringResource(R.string.leave_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 16.dp))
                    }
                }
            }
        }

    }
}
