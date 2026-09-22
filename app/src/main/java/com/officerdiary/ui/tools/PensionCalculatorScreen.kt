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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Elderly
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Button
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
import com.officerdiary.tools.PayFixation
import com.officerdiary.tools.PayMatrix
import com.officerdiary.tools.PensionCalculator
import com.officerdiary.tools.PensionCaseFormat
import com.officerdiary.tools.PensionCaseInput
import com.officerdiary.tools.PensionRules
import com.officerdiary.tools.PensionScenario
import com.officerdiary.ui.FormSaveExportButtons
import com.officerdiary.ui.FormSyncErrorBanner
import com.officerdiary.ui.FormSyncStatusIndicator
import com.officerdiary.util.FormExporter
import com.officerdiary.util.HtmlPrinter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PensionCalculatorScreen(navController: NavController, formId: String? = null) {
    var scenario by remember { mutableStateOf(PensionScenario.SUPERANNUATION) }
    var basicStr by rememberSaveable { mutableStateOf("") }
    var daStr by rememberSaveable { mutableStateOf("") }
    var commPctStr by rememberSaveable { mutableStateOf("40") }
    var ageStr by rememberSaveable { mutableStateOf("59") }
    var yearsStr by rememberSaveable { mutableStateOf("") }
    var eventDateMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var notional by rememberSaveable { mutableStateOf(false) }
    // Pension-case format (blank / auto-fillable official forms) — optional header fields.
    val context = LocalContext.current
    var pcName by rememberSaveable { mutableStateOf("") }
    var pcInstitute by rememberSaveable { mutableStateOf("") }
    var pcDesignation by rememberSaveable { mutableStateOf("") }
    var pcFather by rememberSaveable { mutableStateOf("") }
    var pcDob by rememberSaveable { mutableStateOf("") }
    var pcDoa by rememberSaveable { mutableStateOf("") }
    var pcDor by rememberSaveable { mutableStateOf("") }
    var pcPlace by rememberSaveable { mutableStateOf("") }
    var pcPrevBasic by rememberSaveable { mutableStateOf("") }
    var pcChangeDate by rememberSaveable { mutableStateOf("") }
    var pcLevel by rememberSaveable { mutableStateOf(0) }
    var pcIncJan by rememberSaveable { mutableStateOf(false) }

    val (autoSaveState, autoSave) = useFormAutoSave(
        initialFormId = formId,
        formType = "PensionCalculator",
        onSave = { data, existingId ->
            try {
                FormRepository.saveForm(
                    formType = "PensionCalculator",
                    title = "Pension Calculator — ${scenario.labelMr}",
                    data = data,
                    existingId = existingId,
                )
            } catch (e: Exception) {
                FormSaveResult.Failure(e.message ?: "Unknown error")
            }
        }
    )

    fun buildFormData() = mapOf(
        "scenario" to scenario.name,
        "basic" to basicStr,
        "da" to daStr,
        "commPct" to commPctStr,
        "age" to ageStr,
        "years" to yearsStr,
        "eventDate" to (eventDateMillis?.toString() ?: ""),
        "notional" to notional,
        // Pension-case format header. Only pcName/pcDesignation used to be included, so
        // the rest of this section was silently dropped on save.
        "pcName" to pcName,
        "pcInstitute" to pcInstitute,
        "pcDesignation" to pcDesignation,
        "pcFather" to pcFather,
        "pcDob" to pcDob,
        "pcDoa" to pcDoa,
        "pcDor" to pcDor,
        "pcPlace" to pcPlace,
        "pcPrevBasic" to pcPrevBasic,
        "pcChangeDate" to pcChangeDate,
        "pcLevel" to pcLevel,
        "pcIncJan" to pcIncJan,
    )

    // Restore a saved form when opened from "सेव केलेली नोंद".
    useFormRestore(formId) { d ->
        runCatching { PensionScenario.valueOf(d.str("scenario", scenario.name)) }
            .getOrNull()?.let { scenario = it }
        basicStr = d.str("basic"); daStr = d.str("da")
        commPctStr = d.str("commPct", commPctStr); ageStr = d.str("age", ageStr)
        yearsStr = d.str("years")
        eventDateMillis = d.millis("eventDate")
        notional = d.bool("notional", notional)
        pcName = d.str("pcName"); pcInstitute = d.str("pcInstitute")
        pcDesignation = d.str("pcDesignation"); pcFather = d.str("pcFather")
        pcDob = d.str("pcDob"); pcDoa = d.str("pcDoa"); pcDor = d.str("pcDor")
        pcPlace = d.str("pcPlace"); pcPrevBasic = d.str("pcPrevBasic")
        pcChangeDate = d.str("pcChangeDate")
        pcLevel = d.int("pcLevel", pcLevel)
        pcIncJan = d.bool("pcIncJan", pcIncJan)
    }

    val basic by remember(basicStr) { derivedStateOf { basicStr.toLongOrNull() ?: 0L } }
    val daPct by remember(daStr) { derivedStateOf { daStr.toDoubleOrNull() ?: 0.0 } }
    val commPct by remember(commPctStr) { derivedStateOf { commPctStr.toDoubleOrNull() ?: 0.0 } }
    val age by remember(ageStr) { derivedStateOf { ageStr.toIntOrNull() ?: 59 } }
    val years by remember(yearsStr) { derivedStateOf { yearsStr.toIntOrNull() ?: 0 } }
    // Commutation & age matter only for the two "self" pensions, not resignation/death.
    val showCommutation = scenario == PensionScenario.SUPERANNUATION || scenario == PensionScenario.VOLUNTARY
    // Notional increment: retiring on 30 June / 31 December earns the increment that would
    // fall due the next day (1 July / 1 January), counted for pension (court-affirmed).
    val eligibleForNotional by remember(eventDateMillis) {
        derivedStateOf {
            val m = eventDateMillis ?: return@derivedStateOf false
            val c = java.util.Calendar.getInstance().apply { timeInMillis = m }
            val d = c.get(java.util.Calendar.DAY_OF_MONTH); val mo = c.get(java.util.Calendar.MONTH)
            (d == 30 && mo == java.util.Calendar.JUNE) || (d == 31 && mo == java.util.Calendar.DECEMBER)
        }
    }
    val effectiveBasic = if (notional && showCommutation && basic > 0)
        PayMatrix.nextIncrement(basic.toInt()).toLong() else basic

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
                            Icon(Icons.Filled.Elderly, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.pension_title),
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
                    Text(stringResource(R.string.pension_scenario_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(PensionScenario.entries.toList()) { sc ->
                            FilterChip(
                                selected = scenario == sc,
                                onClick = {
                                    scenario = sc
                                    autoSave.markDirty(buildFormData())
                                },
                                label = { Text(sc.labelMr) },
                            )
                        }
                    }
                }
                item {
                    Text(stringResource(pensionDateLabelRes(scenario)),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 6.dp))
                    PensionDateField(
                        dateMillis = eventDateMillis,
                        onClick = { showDatePicker = true },
                        onClear = { eventDateMillis = null; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    ToolNumberField(
                        label = stringResource(
                            if (scenario == PensionScenario.DEATH) R.string.pension_basic_label_death
                            else R.string.pension_basic_label
                        ),
                        value = basicStr, onChange = { newVal -> basicStr = newVal; autoSave.markDirty(buildFormData()) },
                    )
                }
                item {
                    ToolDecimalField(
                        label = stringResource(R.string.pension_da_label),
                        value = daStr, onChange = { newVal -> daStr = newVal; autoSave.markDirty(buildFormData()) }, suffix = "%",
                    )
                }
                if (showCommutation) {
                    item {
                        ToolNumberField(
                            label = stringResource(R.string.pension_years_label),
                            value = yearsStr, prefix = null, onChange = { newVal -> yearsStr = newVal; autoSave.markDirty(buildFormData()) },
                        )
                    }
                    item {
                        ToolDecimalField(
                            label = stringResource(R.string.pension_comm_pct_label),
                            value = commPctStr, onChange = { newVal -> commPctStr = newVal; autoSave.markDirty(buildFormData()) }, suffix = "%",
                        )
                    }
                    item {
                        ToolNumberField(
                            label = stringResource(R.string.pension_age_label),
                            value = ageStr, prefix = null, onChange = { newVal -> ageStr = newVal; autoSave.markDirty(buildFormData()) },
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = notional, onCheckedChange = { notional = it; autoSave.markDirty(buildFormData()) })
                            Text(stringResource(R.string.pension_notional_label),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f))
                        }
                        if (eligibleForNotional && !notional) {
                            Text(stringResource(R.string.pension_notional_eligible),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp))
                        }
                        Text(stringResource(R.string.pension_notional_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = 4.dp))
                    }
                }

                if (basic > 0 && daStr.isNotBlank()) {
                    val out = PensionCalculator.compute(effectiveBasic, daPct, if (showCommutation) commPct else 0.0, age)
                    val minYears = PensionRules.minQualifyingYears(scenario)
                    eventDateMillis?.let { m ->
                        item {
                            Text(stringResource(pensionDateLabelRes(scenario)) + ": " + PayFixation.formatDateMr(m),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 4.dp))
                        }
                    }
                    if (notional && showCommutation && effectiveBasic > basic) {
                        item {
                            Text(
                                text = stringResource(R.string.pension_notional_basic) + ": " +
                                    formatINR(effectiveBasic) + "  (+" + formatINR(effectiveBasic - basic) + ")",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                    when (scenario) {
                        PensionScenario.SUPERANNUATION, PensionScenario.VOLUNTARY -> {
                            if (minYears != null && years in 1 until minYears) {
                                item {
                                    Text(stringResource(R.string.pension_eligibility_warn, minYears, years),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(horizontal = 4.dp))
                                }
                            }
                            item {
                                ResultPrimaryCard(
                                    titleMr = stringResource(R.string.pension_service_title),
                                    headlineLabelMr = stringResource(R.string.pension_service_total_monthly),
                                    headlineValue = formatINR(out.servicePensionTotalMonthly),
                                    rows = listOf(
                                        stringResource(R.string.pension_basic_pension_50) to formatINR(out.servicePensionMonthly),
                                        stringResource(R.string.pension_da_on_pension, daPct.toString()) to formatINR(out.servicePensionDaMonthly),
                                    ),
                                    footerNoteMr = stringResource(R.string.pension_service_note),
                                )
                            }
                            if (commPct > 0) {
                                item {
                                    ResultPrimaryCard(
                                        titleMr = stringResource(R.string.pension_commutation_title),
                                        headlineLabelMr = stringResource(R.string.pension_lump_sum_label),
                                        headlineValue = formatINR(out.lumpSumCommutation),
                                        rows = listOf(
                                            stringResource(R.string.pension_comm_pct_used) to "${out.commutationPct} %",
                                            stringResource(R.string.pension_age_next_label) to "${out.ageNextBirthday}",
                                            stringResource(R.string.pension_factor_label) to
                                                String.format(Locale.ENGLISH, "%.2f", out.commutationFactor),
                                            stringResource(R.string.pension_commuted_per_month) to formatINR(out.commutedAmountMonthly),
                                            stringResource(R.string.pension_reduced_pension) to formatINR(out.reducedPensionMonthly),
                                            stringResource(R.string.pension_reduced_total) to formatINR(out.reducedPensionTotalMonthly),
                                        ),
                                        footerNoteMr = stringResource(R.string.pension_commutation_note),
                                    )
                                }
                            }
                        }
                        PensionScenario.DEATH -> {
                            item {
                                ResultPrimaryCard(
                                    titleMr = stringResource(R.string.pension_family_title),
                                    headlineLabelMr = stringResource(R.string.pension_family_enhanced_50),
                                    headlineValue = formatINR(out.familyPensionEnhancedTotalMonthly),
                                    rows = listOf(
                                        stringResource(R.string.pension_family_basic_30) to formatINR(out.familyPensionMonthly),
                                        stringResource(R.string.pension_da_on_pension, daPct.toString()) to formatINR(out.familyPensionDaMonthly),
                                        stringResource(R.string.pension_family_total) to formatINR(out.familyPensionTotalMonthly),
                                    ),
                                    footerNoteMr = stringResource(R.string.pension_family_enhanced_note),
                                )
                            }
                            item {
                                Text(stringResource(R.string.pension_death_gratuity_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                            }
                        }
                        PensionScenario.RESIGNATION -> {
                            item {
                                SecondaryInfoCard(
                                    titleMr = stringResource(R.string.pension_resignation_title),
                                    rows = listOf(
                                        stringResource(R.string.pension_resignation_pension) to stringResource(R.string.pension_resignation_none),
                                        stringResource(R.string.pension_resignation_gratuity) to stringResource(R.string.pension_resignation_none),
                                        stringResource(R.string.pension_resignation_gpf) to stringResource(R.string.pension_resignation_payable),
                                    ),
                                )
                            }
                        }
                    }
                    item {
                        Text(PensionRules.forScenario(scenario),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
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
                                        formType = "PensionCalculator",
                                        title = "निवृत्तिवेतन गणक",
                                        data = buildFormData(),
                                        createdAt = System.currentTimeMillis(),
                                        updatedAt = System.currentTimeMillis(),
                                    ),
                                    fieldLabels = listOf(
                                                        "scenario" to "प्रकार",
                                                        "basic" to "मूळ वेतन",
                                                        "da" to "महागाई भत्ता",
                                                        "commPct" to "commPct",
                                                        "age" to "age",
                                                        "years" to "वर्षे",
                                                        "eventDate" to "दिनांक",
                                                        "notional" to "notional",
                                                        "pcName" to "pcName",
                                                        "pcInstitute" to "pcInstitute",
                                    ),
                                )
                            },
                            isSaving = autoSaveState.status == FormSyncStatus.SAVING,
                        )
                    }
                } else {
                    item {
                        Text(stringResource(R.string.pension_enter_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 16.dp))
                    }
                }

                // विमाछत्र, कुटुंब निवृत्तिवेतन व वेतनवाढ ही संदर्भ फोल्डर आता स्वतंत्र साधने आहेत
                // (मुख्य पानावर) — पहा QuickShortcuts.

                // ── पेन्शन प्रकरण नमुना (Pension Case Format) ──
                item { Spacer(Modifier.height(10.dp)) }
                item {
                    Text("पेन्शन प्रकरण नमुना (Pension Case Format)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold)
                    Text("फक्त खालील माहिती (abstract) भरा — अर्हताकारी सेवा, वय, निवृत्तिवेतन, उपदान (DCRG), " +
                        "अंशराशीकरण व कुटुंब निवृत्तिवेतन UI आपोआप मोजून नमुन्यांत भरते. वरील मूळ वेतन, DA% व अंशराशीकरण% " +
                        "याच गणनेसाठी वापरले जातात. नमुन्यात मुखपृष्ठ, अग्रेषण पत्र (Form 7), Form 5/6/3, सेवाखंड विवरण, " +
                        "अंतिम वेतन प्रमाणपत्र व कागदपत्र यादी येते.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.padding(vertical = 4.dp))
                }
                item { ToolTextField("कर्मचाऱ्याचे नाव (Name)", pcName) { pcName = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField("वडील / पती यांचे नाव (Father/Husband)", pcFather) { pcFather = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField("संस्था / महाविद्यालय (Institute)", pcInstitute) { pcInstitute = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField("पदनाम (Designation)", pcDesignation) { pcDesignation = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField("जन्मदिनांक (DOB) उदा. 07.05.1966", pcDob) { pcDob = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField("नियुक्ती दिनांक (DOA)", pcDoa) { pcDoa = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField("सेवानिवृत्ती दिनांक (DOR)", pcDor) { pcDor = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField("ठिकाण (Place)", pcPlace) { pcPlace = it; autoSave.markDirty(buildFormData()) } }
                item {
                    Text("पे स्तर (Pay Level) — निवडल्यास मागील १० महिन्यांचे मूळ वेतन वेतनवाढीनुसार (पे मॅट्रिक्स) आपोआप मोजले जाते:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 4.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        item {
                            FilterChip(selected = pcLevel == 0, onClick = { pcLevel = 0; autoSave.markDirty(buildFormData()) },
                                label = { Text("स्तर नाही") })
                        }
                        items(PayMatrix.allLevels()) { lvl ->
                            FilterChip(selected = pcLevel == lvl, onClick = { pcLevel = lvl; autoSave.markDirty(buildFormData()) },
                                label = { Text("S-$lvl") })
                        }
                    }
                }
                if (pcLevel > 0) {
                    item {
                        Text("वेतनवाढ दिनांक:", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(selected = !pcIncJan, onClick = { pcIncJan = false; autoSave.markDirty(buildFormData()) },
                                    label = { Text("दि. १ जुलै") })
                            }
                            item {
                                FilterChip(selected = pcIncJan, onClick = { pcIncJan = true; autoSave.markDirty(buildFormData()) },
                                    label = { Text("दि. १ जानेवारी") })
                            }
                        }
                    }
                }
                item {
                    Text("किंवा स्तर न निवडता मागील १० महिन्यांत वेतनवाढ झाली असल्यास खालील दोन रकाने भरा:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 4.dp))
                }
                item { ToolNumberField("मागील मूळ वेतन (Previous basic)", pcPrevBasic) { pcPrevBasic = it; autoSave.markDirty(buildFormData()) } }
                item { ToolTextField("वेतनवाढ / बदल दिनांक (Change date)", pcChangeDate) { pcChangeDate = it; autoSave.markDirty(buildFormData()) } }
                item {
                    Button(
                        onClick = {
                            val html = PensionCaseFormat.buildHtml(
                                PensionCaseInput(
                                    name = pcName, institute = pcInstitute, designation = pcDesignation,
                                    fatherName = pcFather, dob = pcDob, doa = pcDoa, dor = pcDor,
                                    classOfPension = scenario.labelMr, place = pcPlace,
                                    lastBasic = basic,
                                    daPct = daPct,
                                    commPct = if (commPctStr.toDoubleOrNull() != null) commPct else 40.0,
                                    prevBasic = pcPrevBasic.toLongOrNull() ?: 0L,
                                    changeDate = pcChangeDate,
                                    payLevel = pcLevel,
                                    incrementMonth = if (pcIncJan) 0 else 6,
                                )
                            )
                            HtmlPrinter.print(context, "PensionCase", html)
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("नमुना तयार करा / PDF छापा", fontWeight = FontWeight.SemiBold)
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }

            if (showDatePicker) {
                val dpState = rememberDatePickerState(initialSelectedDateMillis = eventDateMillis)
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            eventDateMillis = dpState.selectedDateMillis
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
        }

    }
}

// PensionFolderCard हटवले — विमाछत्र / कुटुंब निवृत्तिवेतन / वेतनवाढ ही आता स्वतंत्र साधने आहेत.

private fun pensionDateLabelRes(scenario: PensionScenario): Int = when (scenario) {
    PensionScenario.SUPERANNUATION, PensionScenario.VOLUNTARY -> R.string.pension_retire_date
    PensionScenario.DEATH -> R.string.pension_expire_date
    PensionScenario.RESIGNATION -> R.string.pension_resign_date
}

@Composable
private fun PensionDateField(dateMillis: Long?, onClick: () -> Unit, onClear: () -> Unit) {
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
