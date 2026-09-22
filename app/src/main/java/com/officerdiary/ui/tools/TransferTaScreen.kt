package com.officerdiary.ui.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RequestPage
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
import com.officerdiary.tools.Mtr18Bill
import com.officerdiary.tools.TransferTa
import com.officerdiary.tools.TransferTaInput
import com.officerdiary.tools.TransferType
import com.officerdiary.ui.FormSaveExportButtons
import com.officerdiary.ui.FormSyncErrorBanner
import com.officerdiary.ui.FormSyncStatusIndicator
import com.officerdiary.util.FormExporter
import com.officerdiary.util.XlsxExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferTaScreen(navController: NavController, formId: String? = null) {
    val context = LocalContext.current
    val (autoSaveState, autoSave) = useFormAutoSave(
        initialFormId = formId,
        formType = "TransferTa",
        onSave = { data, existingId ->
            try {
                FormRepository.saveForm(
                    formType = "TransferTa",
                    title = "Transfer TA — ${data["bName"] ?: "Entry"}",
                    data = data,
                    existingId = existingId,
                )
            } catch (e: Exception) {
                FormSaveResult.Failure(e.message ?: "Unknown error")
            }
        }
    )

    var type by remember { mutableStateOf(TransferType.IN_SERVICE) }
    var basicStr by rememberSaveable { mutableStateOf("") }
    var fullCtg by rememberSaveable { mutableStateOf(true) }
    var levelStr by rememberSaveable { mutableStateOf("") }
    var fareStr by rememberSaveable { mutableStateOf("") }
    var peStr by rememberSaveable { mutableStateOf("") }
    // MTR-18 bill (देयक) identity fields.
    var bName by rememberSaveable { mutableStateOf("") }
    var bDesignation by rememberSaveable { mutableStateOf("") }
    var bOffice by rememberSaveable { mutableStateOf("") }
    var bHq by rememberSaveable { mutableStateOf("") }
    var bFrom by rememberSaveable { mutableStateOf("") }
    var bTo by rememberSaveable { mutableStateOf("") }
    var bOrder by rememberSaveable { mutableStateOf("") }
    var bRelieved by rememberSaveable { mutableStateOf("") }
    var bJoined by rememberSaveable { mutableStateOf("") }
    var bFamily by rememberSaveable { mutableStateOf("") }
    var bHead by rememberSaveable { mutableStateOf("") }
    var bBillNo by rememberSaveable { mutableStateOf("") }
    var bBillDate by rememberSaveable { mutableStateOf("") }
    var bTreasury by rememberSaveable { mutableStateOf("") }
    var bDdo by rememberSaveable { mutableStateOf("") }
    var bAdvance by rememberSaveable { mutableStateOf("") }

    /*
     * मकोनि-१८ च्या मूळ मुद्रित प्रपत्रातील उर्वरित रकाने. कोषागार स्वतः भरत असलेले रकाने
     * (कोषागार देयक क्र., कोषागार प्रमाणक क्र./दि., Bar Code) येथे विचारलेले नाहीत — ते
     * देयकावर ठिपक्यांची ओळ म्हणून येतात, मूळ प्रपत्रात असतात तसेच.
     */
    var bTreasuryCode by rememberSaveable { mutableStateOf("") }
    var bDdoDesig by rememberSaveable { mutableStateOf("") }
    var bDdoTan by rememberSaveable { mutableStateOf("") }
    var bCtrlCode by rememberSaveable { mutableStateOf("") }
    var bCtrlDesig by rememberSaveable { mutableStateOf("") }
    var bBudgetNo by rememberSaveable { mutableStateOf("") }
    var bBudgetTill by rememberSaveable { mutableStateOf("") }
    var bMonth by rememberSaveable { mutableStateOf("") }
    var bDemandNo by rememberSaveable { mutableStateOf("") }
    var bMinorHead by rememberSaveable { mutableStateOf("") }
    var bSubHead by rememberSaveable { mutableStateOf("") }
    var bDetailHead by rememberSaveable { mutableStateOf("") }
    var bSchemeCode by rememberSaveable { mutableStateOf("") }
    var bRoad by rememberSaveable { mutableStateOf("") }
    var bDaOrd by rememberSaveable { mutableStateOf("") }
    var bDaHotel by rememberSaveable { mutableStateOf("") }
    var bDaDiff by rememberSaveable { mutableStateOf("") }
    var bFixedTa by rememberSaveable { mutableStateOf("") }
    var bConveyance by rememberSaveable { mutableStateOf("") }

    val basic by remember(basicStr) { derivedStateOf { basicStr.toLongOrNull() ?: 0L } }
    val fare by remember(fareStr) { derivedStateOf { fareStr.toLongOrNull() ?: 0L } }
    val pe by remember(peStr) { derivedStateOf { peStr.toLongOrNull() ?: 0L } }
    val level by remember(levelStr) { derivedStateOf { levelStr.toIntOrNull() ?: 0 } }

    fun buildFormData() = mapOf(
        "type" to type.name,
        "basic" to basicStr,
        "fullCtg" to fullCtg,
        "level" to levelStr,
        "fare" to fareStr,
        "pe" to peStr,
        // मकोनि-१८ bill fields. These were previously omitted entirely, so everything the
        // user typed into the bill section was silently dropped on save.
        "bName" to bName,
        "bDesignation" to bDesignation,
        "bOffice" to bOffice,
        "bHq" to bHq,
        "bFrom" to bFrom,
        "bTo" to bTo,
        "bOrder" to bOrder,
        "bRelieved" to bRelieved,
        "bJoined" to bJoined,
        "bFamily" to bFamily,
        "bHead" to bHead,
        "bBillNo" to bBillNo,
        "bBillDate" to bBillDate,
        "bTreasury" to bTreasury,
        "bDdo" to bDdo,
        "bAdvance" to bAdvance,
        "bTreasuryCode" to bTreasuryCode,
        "bDdoDesig" to bDdoDesig,
        "bDdoTan" to bDdoTan,
        "bCtrlCode" to bCtrlCode,
        "bCtrlDesig" to bCtrlDesig,
        "bBudgetNo" to bBudgetNo,
        "bBudgetTill" to bBudgetTill,
        "bMonth" to bMonth,
        "bDemandNo" to bDemandNo,
        "bMinorHead" to bMinorHead,
        "bSubHead" to bSubHead,
        "bDetailHead" to bDetailHead,
        "bSchemeCode" to bSchemeCode,
        "bRoad" to bRoad,
        "bDaOrd" to bDaOrd,
        "bDaHotel" to bDaHotel,
        "bDaDiff" to bDaDiff,
        "bFixedTa" to bFixedTa,
        "bConveyance" to bConveyance,
    )

    // Restore a saved form when opened from "सेव केलेली नोंद".
    useFormRestore(formId) { d ->
        runCatching { TransferType.valueOf(d.str("type", type.name)) }
            .getOrNull()?.let { type = it }
        basicStr = d.str("basic"); levelStr = d.str("level")
        fullCtg = d.bool("fullCtg", fullCtg)
        fareStr = d.str("fare"); peStr = d.str("pe")
        bName = d.str("bName"); bDesignation = d.str("bDesignation"); bOffice = d.str("bOffice")
        bHq = d.str("bHq"); bFrom = d.str("bFrom"); bTo = d.str("bTo")
        bOrder = d.str("bOrder"); bRelieved = d.str("bRelieved"); bJoined = d.str("bJoined")
        bFamily = d.str("bFamily"); bHead = d.str("bHead"); bBillNo = d.str("bBillNo")
        bBillDate = d.str("bBillDate"); bTreasury = d.str("bTreasury"); bDdo = d.str("bDdo")
        bAdvance = d.str("bAdvance"); bTreasuryCode = d.str("bTreasuryCode")
        bDdoDesig = d.str("bDdoDesig"); bDdoTan = d.str("bDdoTan")
        bCtrlCode = d.str("bCtrlCode"); bCtrlDesig = d.str("bCtrlDesig")
        bBudgetNo = d.str("bBudgetNo"); bBudgetTill = d.str("bBudgetTill")
        bMonth = d.str("bMonth"); bDemandNo = d.str("bDemandNo")
        bMinorHead = d.str("bMinorHead"); bSubHead = d.str("bSubHead")
        bDetailHead = d.str("bDetailHead"); bSchemeCode = d.str("bSchemeCode")
        bRoad = d.str("bRoad"); bDaOrd = d.str("bDaOrd"); bDaHotel = d.str("bDaHotel")
        bDaDiff = d.str("bDaDiff"); bFixedTa = d.str("bFixedTa")
        bConveyance = d.str("bConveyance")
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
                            Icon(Icons.Filled.RequestPage, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.transferta_title),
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
                    Text(stringResource(R.string.transferta_type_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(TransferType.entries.toList()) { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t; autoSave.markDirty(buildFormData()) },
                                label = { Text(t.labelMr) },
                            )
                        }
                    }
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.transferta_basic_label),
                        value = basicStr, onChange = { basicStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    Text(stringResource(R.string.transferta_ctg_basis_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = fullCtg,
                            onClick = { fullCtg = true; autoSave.markDirty(buildFormData()) },
                            label = { Text(stringResource(R.string.transferta_ctg_full)) },
                        )
                        FilterChip(
                            selected = !fullCtg,
                            onClick = { fullCtg = false; autoSave.markDirty(buildFormData()) },
                            label = { Text(stringResource(R.string.transferta_ctg_third)) },
                        )
                    }
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.transferta_level_label),
                        value = levelStr, prefix = null, onChange = { levelStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }
                if (level > 0) {
                    item {
                        Text(TransferTa.personalEffectsEntitlementMr(level),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 4.dp))
                    }
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.transferta_fare_label),
                        value = fareStr, onChange = { fareStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.transferta_pe_label),
                        value = peStr, onChange = { peStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }
                // ── देयक तपशील (MTR-18) ──
                item {
                    Text(stringResource(R.string.tta_bill_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp))
                    Text(stringResource(R.string.tta_bill_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 2.dp))
                }
                item { ToolTextField(stringResource(R.string.tta_bill_name), bName) { bName = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_bill_designation), bDesignation) { bDesignation = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_bill_office), bOffice) { bOffice = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_bill_hq), bHq) { bHq = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_bill_from), bFrom) { bFrom = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_bill_to), bTo) { bTo = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_bill_order), bOrder) { bOrder = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_bill_relieved), bRelieved) { bRelieved = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_bill_joined), bJoined) { bJoined = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_bill_family), bFamily) { bFamily = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_bill_no), bBillNo) { bBillNo = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_bill_date), bBillDate) { bBillDate = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_f_month), bMonth) { bMonth = it; autoSave.markDirty(buildFormData()) } }

                item { SectionLabel(stringResource(R.string.tta_sec_treasury)) }
                item { ToolTextField(stringResource(R.string.tta_f_treasury_code), bTreasuryCode) { bTreasuryCode = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_bill_treasury), bTreasury) { bTreasury = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_bill_ddo), bDdo) { bDdo = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_f_ddo_desig), bDdoDesig) { bDdoDesig = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_f_ddo_tan), bDdoTan) { bDdoTan = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_f_ctrl_code), bCtrlCode) { bCtrlCode = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_f_ctrl_desig), bCtrlDesig) { bCtrlDesig = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_f_budget_no), bBudgetNo) { bBudgetNo = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_f_budget_till), bBudgetTill) { bBudgetTill = it; autoSave.markDirty(buildFormData()) } }

                item { SectionLabel(stringResource(R.string.tta_sec_heads)) }
                item { ToolTextField(stringResource(R.string.tta_f_demand_no), bDemandNo) { bDemandNo = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_f_major_head), bHead) { bHead = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_f_minor_head), bMinorHead) { bMinorHead = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_f_sub_head), bSubHead) { bSubHead = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_f_detail_head), bDetailHead) { bDetailHead = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField(stringResource(R.string.tta_f_scheme_code), bSchemeCode) { bSchemeCode = it; autoSave.markDirty(buildFormData()) } }

                item { SectionLabel(stringResource(R.string.tta_sec_claim)) }
                item { ToolNumberField(stringResource(R.string.tta_f_road), bRoad) { bRoad = it; autoSave.markDirty(buildFormData()) } }
                item { ToolNumberField(stringResource(R.string.tta_f_da_ord), bDaOrd) { bDaOrd = it; autoSave.markDirty(buildFormData()) } }
                item { ToolNumberField(stringResource(R.string.tta_f_da_hotel), bDaHotel) { bDaHotel = it; autoSave.markDirty(buildFormData()) } }
                item { ToolNumberField(stringResource(R.string.tta_f_da_diff), bDaDiff) { bDaDiff = it; autoSave.markDirty(buildFormData()) } }

                item { SectionLabel(stringResource(R.string.tta_sec_deduct)) }
                item { ToolNumberField(stringResource(R.string.tta_bill_advance), bAdvance) { bAdvance = it; autoSave.markDirty(buildFormData()) } }
                item { ToolNumberField(stringResource(R.string.tta_f_fixed_ta), bFixedTa) { bFixedTa = it; autoSave.markDirty(buildFormData()) } }
                item { ToolNumberField(stringResource(R.string.tta_f_conveyance), bConveyance) { bConveyance = it; autoSave.markDirty(buildFormData()) } }

                if (basic > 0) {
                    val out = TransferTa.compute(TransferTaInput(type, basic, fullCtg, fare, pe))
                    item {
                        ResultPrimaryCard(
                            titleMr = type.labelMr,
                            headlineLabelMr = stringResource(R.string.transferta_total),
                            headlineValue = formatINR(out.total),
                            rows = listOf(
                                stringResource(R.string.transferta_ctg) to formatINR(out.ctg),
                                stringResource(R.string.transferta_ctg_basis_short) to out.ctgBasisMr,
                                stringResource(R.string.transferta_fare_label) to formatINR(out.fareSelfFamily),
                                stringResource(R.string.transferta_pe_label) to formatINR(out.personalEffectsCost),
                            ),
                            footerNoteMr = stringResource(R.string.transferta_note),
                        )
                    }
                    item {
                        Text(TransferTa.RULE,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 4.dp))
                    }
                    item {
                        val ctx = LocalContext.current
                        ExportExcelButton {
                            val rows = buildList {
                                add(listOf(XlsxExporter.header(ctx.getString(R.string.transferta_title))))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.transferta_type_label)), XlsxExporter.text(type.labelMr)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.transferta_basic_label)), XlsxExporter.rupee(basic)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.transferta_ctg)), XlsxExporter.rupee(out.ctg)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.transferta_fare_label)), XlsxExporter.rupee(out.fareSelfFamily)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.transferta_pe_label)), XlsxExporter.rupee(out.personalEffectsCost)))
                                add(listOf(XlsxExporter.label(ctx.getString(R.string.transferta_total)), XlsxExporter.rupee(out.total)))
                                add(emptyList())
                                add(listOf(XlsxExporter.text(TransferTa.RULE)))
                            }
                            XlsxExporter.writeAndShare(ctx, "Transfer_TA", "Transfer TA", rows)
                        }
                    }
                    // MTR-18 TA bill with live formulas.
                    item {
                        val ctx = LocalContext.current
                        Button(
                            onClick = {
                                val billRows = Mtr18Bill.build(
                                    Mtr18Bill.BillInfo(
                                        employeeName = bName.trim(),
                                        designation = bDesignation.trim(),
                                        office = bOffice.trim(),
                                        payLevel = if (levelStr.isBlank()) formatINR(basic)
                                            else "स्तर $levelStr · " + formatINR(basic),
                                        headquarters = bHq.trim(),
                                        fromStation = bFrom.trim(),
                                        toStation = bTo.trim(),
                                        orderNoDate = bOrder.trim(),
                                        relievedDate = bRelieved.trim(),
                                        joinedDate = bJoined.trim(),
                                        familyMembers = bFamily.trim(),

                                        officeBillNo = bBillNo.trim(),
                                        billDate = bBillDate.trim(),
                                        billMonth = bMonth.trim(),

                                        treasuryCode = bTreasuryCode.trim(),
                                        treasuryName = bTreasury.trim(),
                                        ddoCode = bDdo.trim(),
                                        ddoDesignation = bDdoDesig.trim(),
                                        ddoTan = bDdoTan.trim(),
                                        controllingOfficerCode = bCtrlCode.trim(),
                                        controllingOfficerDesignation = bCtrlDesig.trim(),
                                        budgetAuthorityNo = bBudgetNo.trim(),
                                        budgetAuthorityValidTill = bBudgetTill.trim(),

                                        demandNoCode = bDemandNo.trim(),
                                        majorHeadDesc = bHead.trim(),
                                        minorHeadDesc = bMinorHead.trim(),
                                        subHeadDesc = bSubHead.trim(),
                                        detailHeadDesc = bDetailHead.trim(),
                                        schemeCode = bSchemeCode.trim(),

                                        roadMileage = bRoad.toLongOrNull() ?: 0L,
                                        daOrdinary = bDaOrd.toLongOrNull() ?: 0L,
                                        daHotel = bDaHotel.toLongOrNull() ?: 0L,
                                        daSpecialDiff = bDaDiff.toLongOrNull() ?: 0L,

                                        advanceDrawn = bAdvance.toLongOrNull() ?: 0L,
                                        fixedTa = bFixedTa.toLongOrNull() ?: 0L,
                                        conveyanceAllowance = bConveyance.toLongOrNull() ?: 0L,

                                        // आदाता बँक तपशील, संदेशवाहक व ठिकाण ॲपमध्ये विचारले जात
                                        // नाहीत; देयकावर ते ठिपक्यांची ओळ म्हणून येतात व कार्यालयात
                                        // हाताने भरले जातात.
                                    ),
                                    out, type.labelMr,
                                )
                                val fn = "MTR18_Transfer_TA_" + bName.ifBlank { "bill" }
                                XlsxExporter.writeAndShare(ctx, fn, "MTR-18", billRows)
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.ReceiptLong, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.tta_bill_generate),
                                fontWeight = FontWeight.SemiBold)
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
                                        formType = "TransferTa",
                                        title = "बदली प्रवास भत्ता",
                                        data = buildFormData(),
                                        createdAt = System.currentTimeMillis(),
                                        updatedAt = System.currentTimeMillis(),
                                    ),
                                    fieldLabels = listOf(
                                                        "type" to "type",
                                                        "basic" to "मूळ वेतन",
                                                        "fullCtg" to "fullCtg",
                                                        "level" to "वेतनस्तर",
                                                        "fare" to "fare",
                                                        "pe" to "pe",
                                                        "bName" to "bName",
                                                        "bDesignation" to "bDesignation",
                                                        "bOffice" to "bOffice",
                                                        "bHq" to "bHq",
                                    ),
                                )
                            },
                            isSaving = autoSaveState.status == FormSyncStatus.SAVING,
                        )
                    }
                } else {
                    item {
                        Text(stringResource(R.string.transferta_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 16.dp))
                    }
                }
            }
        }

    }
}

/** मकोनि-१८ देयकाच्या रकान्यांचे गट वेगळे दाखवण्यासाठी. */
@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
    )
}
