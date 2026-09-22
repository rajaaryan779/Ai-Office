package com.officerdiary.ui.tools

import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.officerdiary.tools.GpfAdvanceType
import com.officerdiary.tools.GpfCalculator
import com.officerdiary.tools.GpfDocumentRequirements
import com.officerdiary.tools.GpfProposalTemplate
import com.officerdiary.tools.GpfRulesDb
import com.officerdiary.tools.PayFixation
import com.officerdiary.ui.FormSaveExportButtons
import com.officerdiary.ui.FormSyncErrorBanner
import com.officerdiary.ui.FormSyncStatusIndicator
import com.officerdiary.util.FormExporter
import com.officerdiary.util.XlsxExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GpfCalculatorScreen(navController: NavController, formId: String? = null) {
    val context = LocalContext.current
    var nameStr by rememberSaveable { mutableStateOf("") }
    var gpfNoStr by rememberSaveable { mutableStateOf("") }
    var yearStr by rememberSaveable { mutableStateOf("") }
    var openingStr by rememberSaveable { mutableStateOf("") }
    var monthlyStr by rememberSaveable { mutableStateOf("") }
    var rateStr by rememberSaveable { mutableStateOf(GpfCalculator.DEFAULT_RATE.toString()) }
    var refundStr by rememberSaveable { mutableStateOf("") }
    var nonRefundStr by rememberSaveable { mutableStateOf("") }
    var refundDateMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var nonRefundDateMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var showRefundPicker by rememberSaveable { mutableStateOf(false) }
    var showNonRefundPicker by rememberSaveable { mutableStateOf(false) }
    var arrearsStr by rememberSaveable { mutableStateOf("") }
    var arrearsDateMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var showArrearsPicker by rememberSaveable { mutableStateOf(false) }
    // Refundable-advance installment recovery: when it started, and current installment of total.
    var refundMonthlyStr by rememberSaveable { mutableStateOf("") }
    var refundInstStartMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var showRefundInstPicker by rememberSaveable { mutableStateOf(false) }
    var refundTotalInstStr by rememberSaveable { mutableStateOf("") }
    var refundCurrentInstStr by rememberSaveable { mutableStateOf("") }

    // GPF Rules & Advances section state
    var showGpfRules by rememberSaveable { mutableStateOf(false) }
    var selectedAdvanceType by remember { mutableStateOf<GpfAdvanceType>(GpfAdvanceType.HOME) }
    var advanceAmountStr by rememberSaveable { mutableStateOf("") }
    var advancePurposeMr by rememberSaveable { mutableStateOf("") }

    // Firebase Auto-Save for GPF Calculator + Advances
    val (autoSaveState, autoSave) = useFormAutoSave(
        initialFormId = formId,
        formType = "GpfCalculator",
        onSave = { data, existingId ->
            try {
                FormRepository.saveForm(
                    formType = "GpfCalculator",
                    title = "GPF — ${nameStr.ifBlank { "Draft" }} — ${yearStr.ifBlank { "FY" }}",
                    data = data,
                    existingId = existingId,
                )
            } catch (e: Exception) {
                FormSaveResult.Failure(e.message ?: "Unknown error")
            }
        }
    )

    fun buildFormData() = mapOf(
        // GPF Calculation fields
        "name" to nameStr,
        "gpfNo" to gpfNoStr,
        "year" to yearStr,
        "opening" to openingStr,
        "monthly" to monthlyStr,
        "rate" to rateStr,
        "refundable" to refundStr,
        "nonRefundable" to nonRefundStr,
        "refundDate" to (refundDateMillis?.toString() ?: ""),
        "nonRefundDate" to (nonRefundDateMillis?.toString() ?: ""),
        "arrears" to arrearsStr,
        "arrearsDate" to (arrearsDateMillis?.toString() ?: ""),
        "refundMonthly" to refundMonthlyStr,
        "refundInstStart" to (refundInstStartMillis?.toString() ?: ""),
        "refundCurrentInst" to refundCurrentInstStr,
        "refundTotalInst" to refundTotalInstStr,
        // GPF Advance fields
        "advanceType" to selectedAdvanceType.name,
        "advanceAmount" to advanceAmountStr,
        "advancePurpose" to advancePurposeMr,
    )

    // Restore a saved form when opened from "सेव केलेली नोंद".
    useFormRestore(formId) { d ->
        nameStr = d.str("name"); gpfNoStr = d.str("gpfNo"); yearStr = d.str("year")
        openingStr = d.str("opening"); monthlyStr = d.str("monthly")
        rateStr = d.str("rate", rateStr)
        refundStr = d.str("refundable"); nonRefundStr = d.str("nonRefundable")
        refundDateMillis = d.millis("refundDate")
        nonRefundDateMillis = d.millis("nonRefundDate")
        arrearsStr = d.str("arrears"); arrearsDateMillis = d.millis("arrearsDate")
        refundMonthlyStr = d.str("refundMonthly")
        refundInstStartMillis = d.millis("refundInstStart")
        refundCurrentInstStr = d.str("refundCurrentInst")
        refundTotalInstStr = d.str("refundTotalInst")
        runCatching { GpfAdvanceType.valueOf(d.str("advanceType", selectedAdvanceType.name)) }
            .getOrNull()?.let { selectedAdvanceType = it }
        advanceAmountStr = d.str("advanceAmount")
        advancePurposeMr = d.str("advancePurpose")
    }

    val opening by remember(openingStr) { derivedStateOf { openingStr.toLongOrNull() ?: 0L } }
    val monthly by remember(monthlyStr) { derivedStateOf { monthlyStr.toLongOrNull() ?: 0L } }
    val rate by remember(rateStr) { derivedStateOf { rateStr.toDoubleOrNull() ?: GpfCalculator.DEFAULT_RATE } }
    val refundable by remember(refundStr) { derivedStateOf { refundStr.toLongOrNull() ?: 0L } }
    val nonRefundable by remember(nonRefundStr) { derivedStateOf { nonRefundStr.toLongOrNull() ?: 0L } }
    val arrears by remember(arrearsStr) { derivedStateOf { arrearsStr.toLongOrNull() ?: 0L } }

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
                            Icon(Icons.Filled.Savings, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.gpf_title),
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
                        label = stringResource(R.string.gpf_name_label),
                        value = nameStr, onChange = { newVal ->
                            nameStr = newVal
                            autoSave.markDirty(buildFormData())
                        },
                    )
                }
                item {
                    ToolTextField(
                        label = stringResource(R.string.gpf_number_label),
                        value = gpfNoStr, onChange = { newVal -> gpfNoStr = newVal; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    ToolTextField(
                        label = stringResource(R.string.gpf_year_label),
                        value = yearStr, onChange = { newVal -> yearStr = newVal; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.gpf_opening_label),
                        value = openingStr, onChange = { newVal -> openingStr = newVal; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.gpf_monthly_label),
                        value = monthlyStr, onChange = { newVal -> monthlyStr = newVal; autoSave.markDirty(buildFormData()) },
                    )
                }
                // Arrears of subscription (थकबाकी) + its deposit date — counts, with the monthly
                // subscription, toward the ₹5,00,000 annual ceiling.
                item {
                    ToolNumberField(
                        label = stringResource(R.string.gpf_arrears_label),
                        value = arrearsStr, onChange = { newVal -> arrearsStr = newVal; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    GpfDateField(
                        label = stringResource(R.string.gpf_arrears_date_label),
                        dateMillis = arrearsDateMillis,
                        onClick = { showArrearsPicker = true },
                        onClear = { arrearsDateMillis = null; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    ToolDecimalField(
                        label = stringResource(R.string.gpf_rate_label),
                        value = rateStr,
                        onChange = { rateStr = it; autoSave.markDirty(buildFormData()) },
                        suffix = "%",
                    )
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.gpf_refundable_label),
                        value = refundStr,
                        onChange = { refundStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }
                // Withdrawal-date fields are always visible so the user can see and set them
                // up-front (the interest lost is computed from the month once a date is picked).
                item {
                    GpfDateField(
                        label = stringResource(R.string.gpf_refund_date_label),
                        dateMillis = refundDateMillis,
                        onClick = { showRefundPicker = true },
                        onClear = { refundDateMillis = null; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.gpf_refund_monthly_label),
                        value = refundMonthlyStr,
                        onChange = { refundMonthlyStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }
                // परतावा installment recovery — start date + current/total installment number.
                item {
                    GpfDateField(
                        label = stringResource(R.string.gpf_refund_inst_start_label),
                        dateMillis = refundInstStartMillis,
                        onClick = { showRefundInstPicker = true },
                        onClear = { refundInstStartMillis = null; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f)) {
                            ToolNumberField(
                                label = stringResource(R.string.gpf_refund_current_inst_label),
                                value = refundCurrentInstStr, prefix = null,
                                onChange = { refundCurrentInstStr = it; autoSave.markDirty(buildFormData()) },
                            )
                        }
                        Box(Modifier.weight(1f)) {
                            ToolNumberField(
                                label = stringResource(R.string.gpf_refund_total_inst_label),
                                value = refundTotalInstStr, prefix = null,
                                onChange = { refundTotalInstStr = it; autoSave.markDirty(buildFormData()) },
                            )
                        }
                    }
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.gpf_nonrefundable_label),
                        value = nonRefundStr,
                        onChange = { nonRefundStr = it; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    GpfDateField(
                        label = stringResource(R.string.gpf_nonrefund_date_label),
                        dateMillis = nonRefundDateMillis,
                        onClick = { showNonRefundPicker = true },
                        onClear = { nonRefundDateMillis = null; autoSave.markDirty(buildFormData()) },
                    )
                }
                // ────────────── GPF Rules & Advances Section ──────────────
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showGpfRules = !showGpfRules },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "📋 GPF नियम व अग्रिम",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = if (showGpfRules) "▼" else "▶",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }

                if (showGpfRules) {
                    // Show all GPF Rules
                    items(GpfRulesDb.RULES_MARATHI) { rule ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    text = rule.ruleMr,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = rule.descriptionMr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    // GPF Advance Types & Required Documents
                    item {
                        Text(
                            text = "अग्रिमाचे प्रकार आणि आवश्यक कागदपत्रे",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }

                    items(GpfAdvanceType.entries) { advType ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            ),
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    text = advType.labelMr,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "कारण: ${advType.reasonMr}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Text(
                                    text = "कमाल रक्कम: ${advType.maxPercentOfBalance}% शिल्लक पर्यंत",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Text(
                                    text = "परिशोधन कालावधी: ${advType.repaymentYears} वर्ष",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Spacer(Modifier.height(6.dp))

                                // Show required documents
                                val docs = GpfDocumentRequirements.documentsFor(advType)
                                Text(
                                    text = "आवश्यक कागदपत्रे:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                docs.forEach { doc ->
                                    Text(
                                        text = "• ${doc.documentMr} - ${doc.descriptionMr}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(start = 8.dp, top = 2.dp),
                                    )
                                }
                            }
                        }
                    }

                    // ────────── GPF Advance Request Form (Automated वियाज Format) ──────────
                    item {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Text(
                                    text = "💼 अग्रिम अर्ज - स्वरूप (Advance Request — Automated Format)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "नीचे दिलेली माहिती भरा. हे फॉर्म अधिकृत अर्जासाठी स्वयंचलितपणे तयार होईल.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }

                    // Advance Type Selection (Dropdown Style)
                    item {
                        Text(
                            "अग्रिमाचा प्रकार (Advance Type): ${selectedAdvanceType.labelMr}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Column(
                                modifier = Modifier
                                .imePadding()
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                GpfAdvanceType.entries.forEach { advType ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedAdvanceType = advType
                                                autoSave.markDirty(buildFormData())
                                            },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (selectedAdvanceType == advType)
                                            MaterialTheme.colorScheme.primary else
                                            MaterialTheme.colorScheme.surface,
                                    ) {
                                        Text(
                                            text = advType.labelMr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selectedAdvanceType == advType)
                                                MaterialTheme.colorScheme.onPrimary else
                                                MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(12.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Advance Amount Input
                    item {
                        ToolNumberField(
                            label = "मागितलेली रक्कम (Requested Amount) ₹",
                            value = advanceAmountStr,
                            onChange = { newVal ->
                                advanceAmountStr = newVal
                                autoSave.markDirty(buildFormData())
                            },
                        )
                        Text(
                            text = "कमाल रक्कम: ${selectedAdvanceType.maxPercentOfBalance}% शिल्लक पर्यंत लागू",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    // Purpose/Reason
                    item {
                        ToolTextField(
                            label = "विस्तृत कारण (Detailed Purpose)",
                            value = advancePurposeMr,
                            onChange = { newVal ->
                                advancePurposeMr = newVal
                                autoSave.markDirty(buildFormData())
                            },
                        )
                    }

                    // Required Documents for Selected Advance Type
                    item {
                        val docs = GpfDocumentRequirements.documentsFor(selectedAdvanceType)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    text = "आवश्यक कागदपत्रे (Required Documents)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Spacer(Modifier.height(8.dp))
                                docs.forEach { doc ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "✓ ${doc.documentMr}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = if (doc.isOriginal) "मूळ" else "प्रत",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Export Advance Proposal to Excel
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
                                        formType = "GpfCalculator",
                                        title = "GPF अग्रिम — ${selectedAdvanceType.labelMr}",
                                        data = buildFormData(),
                                        createdAt = System.currentTimeMillis(),
                                        updatedAt = System.currentTimeMillis(),
                                    ),
                                    fieldLabels = listOf(
                                        "name" to "कर्मचारी नाव",
                                        "gpfNo" to "GPF खाता क्रमांक",
                                        "opening" to "सद्य शिल्लक",
                                        "monthly" to "मासिक वर्गणी",
                                        "advanceType" to "अग्रिम प्रकार",
                                        "advanceAmount" to "मागितलेली रक्कम",
                                        "advancePurpose" to "उद्देश्य",
                                    ),
                                )
                            },
                            isSaving = autoSaveState.status == FormSyncStatus.SAVING,
                        )
                    }
                }

                if (monthly > 0 && rate > 0) {
                    val out = GpfCalculator.compute(
                        opening, monthly, rate, refundable, nonRefundable,
                        refundableMonthIndex = refundDateMillis?.let { GpfCalculator.fyMonthIndex(it) },
                        nonRefundableMonthIndex = nonRefundDateMillis?.let { GpfCalculator.fyMonthIndex(it) },
                        arrears = arrears,
                        arrearsMonthIndex = arrearsDateMillis?.let { GpfCalculator.fyMonthIndex(it) },
                        refundMonthly = refundMonthlyStr.toLongOrNull() ?: 0L,
                    )
                    item {
                        ResultPrimaryCard(
                            titleMr = stringResource(R.string.gpf_summary_title),
                            headlineLabelMr = stringResource(R.string.gpf_closing_label),
                            headlineValue = formatINR(out.closingBalance),
                            rows = buildList {
                                add(stringResource(R.string.gpf_opening_label) to formatINR(out.openingBalance))
                                if (out.arrears > 0)
                                    add(stringResource(R.string.gpf_arrears_credited) to formatINR(out.arrears))
                                add(stringResource(R.string.gpf_total_contribution) to formatINR(out.totalContribution))
                                if (out.refundableWithdrawal > 0) {
                                    add(stringResource(R.string.gpf_refundable_label) to
                                        ("− " + formatINR(out.refundableWithdrawal) +
                                            (refundDateMillis?.let { "  (" + PayFixation.formatDateMr(it) + ")" } ?: "")))
                                    val instCur = refundCurrentInstStr.toIntOrNull() ?: 0
                                    val instTot = refundTotalInstStr.toIntOrNull() ?: 0
                                    if (instCur > 0 || instTot > 0)
                                        add(stringResource(R.string.gpf_refund_inst_label) to
                                            (if (instTot > 0) "$instCur / $instTot" else "$instCur"))
                                    refundInstStartMillis?.let {
                                        add(stringResource(R.string.gpf_refund_inst_from_label) to PayFixation.formatDateMr(it))
                                    }
                                }
                                if (out.nonRefundableWithdrawal > 0)
                                    add(stringResource(R.string.gpf_nonrefundable_label) to
                                        ("− " + formatINR(out.nonRefundableWithdrawal) +
                                            (nonRefundDateMillis?.let { "  (" + PayFixation.formatDateMr(it) + ")" } ?: "")))
                                if (out.totalRefund > 0)
                                    add(stringResource(R.string.gpf_col_refund) to formatINR(out.totalRefund))
                                add(stringResource(R.string.gpf_sum_closings) to formatINR(out.sumOfClosings))
                                add(stringResource(R.string.gpf_total_interest) to formatINR(out.totalInterest))
                                add(stringResource(R.string.gpf_rate_used) to "${out.ratePct} %")
                            },
                            footerNoteMr = stringResource(R.string.gpf_note),
                        )
                    }
                    // ₹5,00,000 annual ceiling — interest is allowed only up to this much subscription.
                    item {
                        SecondaryInfoCard(
                            titleMr = stringResource(R.string.gpf_cap_title),
                            rows = buildList {
                                add(stringResource(R.string.gpf_annual_subscription) to formatINR(out.monthlySubscriptionAnnual))
                                if (out.arrears > 0)
                                    add(stringResource(R.string.gpf_arrears_credited) to formatINR(out.arrears))
                                add(stringResource(R.string.gpf_total_annual_subscription) to formatINR(out.annualSubscription))
                                add(stringResource(R.string.gpf_interest_bearing) to formatINR(out.interestBearingSubscription))
                                if (out.capExcess > 0)
                                    add(stringResource(R.string.gpf_no_interest_amount) to formatINR(out.capExcess))
                                add(stringResource(R.string.gpf_cap_limit) to formatINR(GpfCalculator.ANNUAL_SUBSCRIPTION_CAP))
                            },
                        )
                    }
                    item {
                        val remaining = (GpfCalculator.ANNUAL_SUBSCRIPTION_CAP - out.annualSubscription).coerceAtLeast(0L)
                        Text(
                            text = if (out.capExceeded)
                                "⚠  " + stringResource(R.string.gpf_cap_over,
                                    out.capReachedMonthMr ?: "", formatINR(out.capExcess))
                            else stringResource(R.string.gpf_cap_ok, formatINR(remaining)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (out.capExceeded) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                    item {
                        Text(
                            text = stringResource(R.string.gpf_cap_rule_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                    item {
                        val ctx = LocalContext.current
                        ExportExcelButton {
                            val rows = buildList {
                                // ── AG (A&E) Maharashtra, Mumbai — GPF Account Statement ──
                                add(listOf(XlsxExporter.header(ctx.getString(R.string.gpf_ag_office))))
                                add(listOf(XlsxExporter.header(ctx.getString(R.string.gpf_ag_slip_title))))
                                add(listOf(
                                    XlsxExporter.text(ctx.getString(R.string.gpf_year_label)),
                                    XlsxExporter.text(yearStr.ifBlank { "—" }),
                                ))
                                add(emptyList())
                                add(listOf(
                                    XlsxExporter.text(ctx.getString(R.string.gpf_name_label)),
                                    XlsxExporter.text(nameStr.ifBlank { "—" }),
                                ))
                                add(listOf(
                                    XlsxExporter.text(ctx.getString(R.string.gpf_number_label)),
                                    XlsxExporter.text(gpfNoStr.ifBlank { "—" }),
                                ))
                                add(listOf(
                                    XlsxExporter.text(ctx.getString(R.string.gpf_rate_used)),
                                    XlsxExporter.number(out.ratePct, 2),
                                ))
                                add(listOf(
                                    XlsxExporter.label(ctx.getString(R.string.gpf_ag_opening)),
                                    XlsxExporter.rupee(out.openingBalance),
                                ))
                                add(emptyList())
                                // Month-wise: वर्गणी | परतावा | परतावा उचल | ना-परतावा उचल | प्रगतिशील शिल्लक
                                // (no interest column — interest is worked out once, below)
                                add(listOf(
                                    XlsxExporter.header(ctx.getString(R.string.export_col_month)),
                                    XlsxExporter.header(ctx.getString(R.string.gpf_ag_subscription)),
                                    XlsxExporter.header(ctx.getString(R.string.gpf_col_refund)),
                                    XlsxExporter.header(ctx.getString(R.string.gpf_col_refundable)),
                                    XlsxExporter.header(ctx.getString(R.string.gpf_col_nonrefundable)),
                                    XlsxExporter.header(ctx.getString(R.string.gpf_ag_progressive)),
                                ))
                                out.rows.forEach { r ->
                                    add(listOf(
                                        XlsxExporter.text(r.monthMr),
                                        XlsxExporter.rupee(r.contribution),
                                        if (r.refund > 0) XlsxExporter.rupee(r.refund) else XlsxExporter.text(""),
                                        if (r.refundable > 0) XlsxExporter.rupee(r.refundable) else XlsxExporter.text(""),
                                        if (r.nonRefundable > 0) XlsxExporter.rupee(r.nonRefundable) else XlsxExporter.text(""),
                                        XlsxExporter.rupee(r.closingBalance),
                                    ))
                                }
                                add(listOf(
                                    XlsxExporter.label(ctx.getString(R.string.gpf_total_contribution)),
                                    XlsxExporter.rupee(out.totalContribution),
                                    XlsxExporter.rupee(out.totalRefund),
                                    XlsxExporter.rupee(out.refundableWithdrawal),
                                    XlsxExporter.rupee(out.nonRefundableWithdrawal),
                                    XlsxExporter.rupee(out.sumOfClosings),
                                ))
                                // वार्षिक व्याज = अखेरच्या शिल्लकांची बेरीज × दर ÷ १२
                                add(listOf(
                                    XlsxExporter.label(ctx.getString(R.string.gpf_sum_closings)),
                                    XlsxExporter.rupee(out.sumOfClosings),
                                ))
                                add(listOf(
                                    XlsxExporter.label(ctx.getString(R.string.gpf_interest_formula)),
                                    XlsxExporter.rupee(out.totalInterest),
                                ))
                                add(emptyList())
                                // उचल (Withdrawals) with dates
                                if (out.refundableWithdrawal > 0 || out.nonRefundableWithdrawal > 0) {
                                    add(listOf(XlsxExporter.header(ctx.getString(R.string.gpf_ag_withdrawal_title))))
                                    if (out.refundableWithdrawal > 0) {
                                        add(listOf(
                                            XlsxExporter.text(ctx.getString(R.string.gpf_refundable_label)),
                                            XlsxExporter.rupee(out.refundableWithdrawal),
                                            XlsxExporter.text(refundDateMillis?.let { PayFixation.formatDateMr(it) } ?: "—"),
                                        ))
                                        val instCur = refundCurrentInstStr.toIntOrNull() ?: 0
                                        val instTot = refundTotalInstStr.toIntOrNull() ?: 0
                                        if (instCur > 0 || instTot > 0)
                                            add(listOf(
                                                XlsxExporter.text(ctx.getString(R.string.gpf_refund_inst_label)),
                                                XlsxExporter.text(if (instTot > 0) "$instCur / $instTot" else "$instCur"),
                                            ))
                                        refundInstStartMillis?.let {
                                            add(listOf(
                                                XlsxExporter.text(ctx.getString(R.string.gpf_refund_inst_from_label)),
                                                XlsxExporter.text(PayFixation.formatDateMr(it)),
                                            ))
                                        }
                                    }
                                    if (out.nonRefundableWithdrawal > 0) {
                                        add(listOf(
                                            XlsxExporter.text(ctx.getString(R.string.gpf_nonrefundable_label)),
                                            XlsxExporter.rupee(out.nonRefundableWithdrawal),
                                            XlsxExporter.text(nonRefundDateMillis?.let { PayFixation.formatDateMr(it) } ?: "—"),
                                        ))
                                    }
                                    add(emptyList())
                                }
                                // सारांश (Summary)
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_ag_opening)), XlsxExporter.rupee(out.openingBalance)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_total_contribution)), XlsxExporter.rupee(out.totalContribution)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_total_interest)), XlsxExporter.rupee(out.totalInterest)))
                                add(listOf(XlsxExporter.label(ctx.getString(R.string.gpf_ag_closing)), XlsxExporter.rupee(out.closingBalance)))
                                add(emptyList())
                                // ₹5,00,000 annual subscription interest-ceiling check.
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_annual_subscription)), XlsxExporter.rupee(out.monthlySubscriptionAnnual)))
                                if (out.arrears > 0)
                                    add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_arrears_credited)), XlsxExporter.rupee(out.arrears)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_total_annual_subscription)), XlsxExporter.rupee(out.annualSubscription)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_interest_bearing)), XlsxExporter.rupee(out.interestBearingSubscription)))
                                if (out.capExcess > 0)
                                    add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_no_interest_amount)), XlsxExporter.rupee(out.capExcess)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_cap_limit)), XlsxExporter.rupee(GpfCalculator.ANNUAL_SUBSCRIPTION_CAP)))
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_cap_rule_note))))
                                add(emptyList())
                                add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_ag_note))))
                            }
                            val fname = "GPF_Slip_" + gpfNoStr.ifBlank { "statement" }
                            XlsxExporter.writeAndShare(ctx, fname, "GPF Slip", rows)
                        }
                    }
                    item {
                        Text(stringResource(R.string.gpf_monthly_breakdown_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp))
                    }
                    items(out.rows) { row ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(row.monthMr, fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.titleMedium)
                                    Text(formatINR(row.closingBalance),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    text = stringResource(R.string.gpf_row_detail,
                                        formatINR(row.openingBalance),
                                        formatINR(row.contribution),
                                        formatINR(row.refund)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                )
                                if (row.refundable > 0 || row.nonRefundable > 0) {
                                    val refLabel = stringResource(R.string.gpf_col_refundable)
                                    val nonRefLabel = stringResource(R.string.gpf_col_nonrefundable)
                                    val parts = buildList {
                                        if (row.refundable > 0) add("$refLabel: − ${formatINR(row.refundable)}")
                                        if (row.nonRefundable > 0) add("$nonRefLabel: − ${formatINR(row.nonRefundable)}")
                                    }
                                    Text(
                                        text = parts.joinToString("    "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Text(stringResource(R.string.gpf_enter_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 16.dp))
                    }
                }
            }

            if (showRefundPicker) {
                val dpState = rememberDatePickerState(initialSelectedDateMillis = refundDateMillis)
                DatePickerDialog(
                    onDismissRequest = { showRefundPicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            refundDateMillis = dpState.selectedDateMillis
                            autoSave.markDirty(buildFormData())
                            showRefundPicker = false
                        }) { Text(stringResource(R.string.action_ok)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showRefundPicker = false }) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    },
                ) { DatePicker(state = dpState) }
            }

            if (showNonRefundPicker) {
                val dpState = rememberDatePickerState(initialSelectedDateMillis = nonRefundDateMillis)
                DatePickerDialog(
                    onDismissRequest = { showNonRefundPicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            nonRefundDateMillis = dpState.selectedDateMillis
                            autoSave.markDirty(buildFormData())
                            showNonRefundPicker = false
                        }) { Text(stringResource(R.string.action_ok)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showNonRefundPicker = false }) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    },
                ) { DatePicker(state = dpState) }
            }

            if (showArrearsPicker) {
                val dpState = rememberDatePickerState(initialSelectedDateMillis = arrearsDateMillis)
                DatePickerDialog(
                    onDismissRequest = { showArrearsPicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            arrearsDateMillis = dpState.selectedDateMillis
                            autoSave.markDirty(buildFormData())
                            showArrearsPicker = false
                        }) { Text(stringResource(R.string.action_ok)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showArrearsPicker = false }) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    },
                ) { DatePicker(state = dpState) }
            }

            if (showRefundInstPicker) {
                val dpState = rememberDatePickerState(initialSelectedDateMillis = refundInstStartMillis)
                DatePickerDialog(
                    onDismissRequest = { showRefundInstPicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            refundInstStartMillis = dpState.selectedDateMillis
                            autoSave.markDirty(buildFormData())
                            showRefundInstPicker = false
                        }) { Text(stringResource(R.string.action_ok)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showRefundInstPicker = false }) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    },
                ) { DatePicker(state = dpState) }
            }
        }

    }
}

/** Clickable, read-only date field for a GPF withdrawal date (परतावा / ना-परतावा). */
@Composable
private fun GpfDateField(label: String, dateMillis: Long?, onClick: () -> Unit, onClear: () -> Unit) {
    val shown = dateMillis?.let { PayFixation.formatDateMr(it) }
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 6.dp),
        )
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
}
