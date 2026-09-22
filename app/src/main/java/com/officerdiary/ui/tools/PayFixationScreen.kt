package com.officerdiary.ui.tools

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVerticalCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.data.FormRepository
import com.officerdiary.data.FormSaveResult
import com.officerdiary.data.FormSyncStatus
import com.officerdiary.data.MarathiNames
import com.officerdiary.data.PayReckonerRepository
import com.officerdiary.data.ReckonerDepartment
import com.officerdiary.data.SavedForm
import com.officerdiary.data.bool
import com.officerdiary.data.int
import com.officerdiary.data.millis
import com.officerdiary.data.str
import com.officerdiary.data.useFormAutoSave
import com.officerdiary.data.useFormRestore
import com.officerdiary.tools.DaCalculator
import com.officerdiary.tools.DaRate
import com.officerdiary.tools.DiffStatementSheet
import com.officerdiary.tools.ExRank
import com.officerdiary.tools.FixationPrefill
import com.officerdiary.tools.FixationReckoner
import com.officerdiary.tools.FixationScenario
import com.officerdiary.tools.PayArrears
import com.officerdiary.tools.PayCommission
import com.officerdiary.tools.PayFixation
import com.officerdiary.tools.PayFixationInput
import com.officerdiary.tools.PayFixationOutput
import com.officerdiary.tools.PayMatrix
import com.officerdiary.tools.PostType
import com.officerdiary.tools.PromotionOption
import com.officerdiary.ui.FormSaveExportButtons
import com.officerdiary.ui.FormSyncErrorBanner
import com.officerdiary.ui.FormSyncStatusIndicator
import com.officerdiary.util.FormExporter
import com.officerdiary.util.XlsxExporter
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayFixationScreen(navController: NavController, formId: String? = null) {
    val context = LocalContext.current
    // Optional hand-off from the "प्रशासकीय विभाग निहाय वेतन निश्चिती" reckoner — pre-fills the
    // selected post's 7th-CPC level, entry pay and post label so any fixation type can be run.
    val prefill = remember { FixationPrefill.consume() }
    // Top-level choice: 5th / 6th / 7th pay commission fixation.
    var cpc by remember { mutableStateOf(PayCommission.SEVENTH) }
    var scenario by remember { mutableStateOf(FixationScenario.PROMOTION) }
    var fromCpc by remember { mutableStateOf(PayCommission.SIXTH) }
    // ही दोन्ही वापरकर्त्याने टंकलेली रकमेची खाने आहेत; फिरवल्यावर ती पुसली जात
    // होती, तर शेजारची खाने टिकत होती. म्हणून rememberSaveable.
    var basicPayStr by rememberSaveable {
        mutableStateOf(prefill?.let { PayMatrix.startingPay(it.level7th).toString() } ?: "")
    }
    var gradePayStr by rememberSaveable {
        mutableStateOf(prefill?.gradePay6th?.takeIf { it > 0 }?.toString() ?: "")
    }
    var newGradePayStr by rememberSaveable { mutableStateOf("") }
    var incrementAmtStr by rememberSaveable { mutableStateOf("") }
    var newScaleMinStr by rememberSaveable { mutableStateOf("") }
    var newScaleIncrStr by rememberSaveable { mutableStateOf("") }
    var currentLevel by remember { mutableStateOf(prefill?.level7th ?: 13) }
    var nextLevel by remember {
        mutableStateOf(prefill?.level7th?.let { (it + 1).coerceAtMost(PayMatrix.MAX_LEVEL) } ?: 14)
    }
    var promotionOption by remember { mutableStateOf(PromotionOption.ON_PROMOTION) }
    var postType by remember { mutableStateOf(PostType.REGULAR) }
    var benefitTier by rememberSaveable { mutableStateOf(1) }
    // आश्वासित प्रगती — prior कालबद्ध/ASP benefits and functional promotions already availed.
    var priorBenefits by rememberSaveable { mutableStateOf(0) }
    var priorPromotions by rememberSaveable { mutableStateOf(0) }
    // Ex-serviceman re-employment (माजी सैनिक पुनर्नियुक्ती) inputs.
    var exRank by remember { mutableStateOf(ExRank.PBOR) }
    var pensionStr by rememberSaveable { mutableStateOf("") }
    // Department-wise एकाकी post selection (key = "विभाग::पद").
    var isolatedPostKey by remember { mutableStateOf(PayFixation.EKAKI_POSTS.first().key) }
    var effectiveDateMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    // Difference-statement (arrears) inputs — DA auto-set to the current rate; HRA editable.
    var diffDaRate by remember { mutableStateOf(DaCalculator.RATES.last()) }
    var diffHraPctStr by rememberSaveable { mutableStateOf("") }
    // Difference period is picked as a From → To date range (replaces the raw "months" count).
    // From defaults to the fixation-basis date; To defaults to today. Both are overridable.
    var diffFromMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var diffToMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var showFromPicker by rememberSaveable { mutableStateOf(false) }
    var showToPicker by rememberSaveable { mutableStateOf(false) }
    // Department → post — reckoner-style searchable pickers (same as प्रशासकीय विभाग निहाय).
    // Picking a post pre-fills its 7th-CPC level, entry basic pay and 6th-CPC grade pay, so any
    // fixation type can then be run for that post.
    // pay_reckoner.json ~278 KB आहे व त्यातून ६,००० हून अधिक नोंदी तयार होतात.
    // हे composition मध्ये करणे म्हणजे मुख्य थ्रेड अडवणे — म्हणून IO थ्रेडवर.
    var rkDepartments by remember {
        mutableStateOf<List<com.officerdiary.data.ReckonerDepartment>>(emptyList())
    }
    LaunchedEffect(Unit) {
        // asset खराब/अपूर्ण असल्यास JSONException composition मध्ये सुटतो व पडदा कोसळतो.
        rkDepartments = withContext(Dispatchers.IO) {
            runCatching { PayReckonerRepository.load(context) }.getOrDefault(emptyList())
        }
    }
    var rkDept by remember { mutableStateOf<ReckonerDepartment?>(null) }
    var showDeptPicker by rememberSaveable { mutableStateOf(false) }
    var showPostPicker by rememberSaveable { mutableStateOf(false) }
    var deptLabel by remember { mutableStateOf(prefill?.deptMr ?: "") }
    var postLabel by remember { mutableStateOf(prefill?.postMr ?: "") }

    fun buildFormData() = mapOf(
        "cpc" to cpc.name,
        "scenario" to scenario.name,
        "fromCpc" to fromCpc.name,
        "basicPay" to basicPayStr,
        "gradePay" to gradePayStr,
        "newGradePay" to newGradePayStr,
        "incrementAmount" to incrementAmtStr,
        "newScaleMin" to newScaleMinStr,
        "newScaleIncrement" to newScaleIncrStr,
        "currentLevel" to currentLevel,
        "nextLevel" to nextLevel,
        "promotionOption" to promotionOption.name,
        "postType" to postType.name,
        "benefitTier" to benefitTier,
        "priorBenefits" to priorBenefits,
        "priorPromotions" to priorPromotions,
        "exRank" to exRank.name,
        "pension" to pensionStr,
        "isolatedPostKey" to isolatedPostKey,
        "effectiveDate" to (effectiveDateMillis?.toString() ?: ""),
        "diffDaRate" to diffDaRate.effectiveLabelMr,
        "diffHraPct" to diffHraPctStr,
        "diffFromDate" to (diffFromMillis?.toString() ?: ""),
        "diffToDate" to (diffToMillis?.toString() ?: ""),
        "deptLabel" to deptLabel,
        "postLabel" to postLabel,
    )

    // Restore a saved form when opened from "सेव केलेली नोंद".
    useFormRestore(formId) { d ->
        runCatching { PayCommission.valueOf(d.str("cpc", cpc.name)) }.getOrNull()?.let { cpc = it }
        runCatching { FixationScenario.valueOf(d.str("scenario", scenario.name)) }
            .getOrNull()?.let { scenario = it }
        runCatching { PayCommission.valueOf(d.str("fromCpc", fromCpc.name)) }
            .getOrNull()?.let { fromCpc = it }
        runCatching { PromotionOption.valueOf(d.str("promotionOption", promotionOption.name)) }
            .getOrNull()?.let { promotionOption = it }
        runCatching { PostType.valueOf(d.str("postType", postType.name)) }
            .getOrNull()?.let { postType = it }
        runCatching { ExRank.valueOf(d.str("exRank", exRank.name)) }
            .getOrNull()?.let { exRank = it }
        basicPayStr = d.str("basicPay"); gradePayStr = d.str("gradePay")
        newGradePayStr = d.str("newGradePay"); incrementAmtStr = d.str("incrementAmount")
        newScaleMinStr = d.str("newScaleMin"); newScaleIncrStr = d.str("newScaleIncrement")
        currentLevel = d.int("currentLevel", currentLevel)
        nextLevel = d.int("nextLevel", nextLevel)
        benefitTier = d.int("benefitTier", benefitTier)
        priorBenefits = d.int("priorBenefits", priorBenefits)
        priorPromotions = d.int("priorPromotions", priorPromotions)
        pensionStr = d.str("pension")
        isolatedPostKey = d.str("isolatedPostKey", isolatedPostKey)
        effectiveDateMillis = d.millis("effectiveDate")
        DaCalculator.RATES.firstOrNull { it.effectiveLabelMr == d.str("diffDaRate") }
            ?.let { diffDaRate = it }
        diffHraPctStr = d.str("diffHraPct")
        // की जुळत नव्हत्या — जतन "diffFromDate"/"diffToDate" मध्ये होते पण वाचन
        // "diffFrom"/"diffTo" मधून होत होते, त्यामुळे थकबाकीच्या दोन्ही तारखा
        // प्रत्येक वेळी रिकाम्या येत होत्या.
        diffFromMillis = d.millis("diffFromDate"); diffToMillis = d.millis("diffToDate")
        deptLabel = d.str("deptLabel"); postLabel = d.str("postLabel")
    }

    val (autoSaveState, autoSave) = useFormAutoSave(
        initialFormId = formId,
        formType = "PayFixation",
        onSave = { data, existingId ->
            try {
                FormRepository.saveForm(
                    formType = "PayFixation",
                    title = "Pay Fixation — ${deptLabel.ifBlank { "Draft" }} → ${postLabel.ifBlank { "Draft" }}",
                    data = data,
                    existingId = existingId,
                )
            } catch (e: Exception) {
                FormSaveResult.Failure(e.message ?: "Unknown error")
            }
        }
    )

    val output: PayFixationOutput? by remember {
        derivedStateOf {
            val basic = basicPayStr.toIntOrNull() ?: 0
            val grade = gradePayStr.toIntOrNull() ?: 0
            // For TRANSITION the "from" commission depends on the target:
            //   target 5th → 4→5,  target 6th → 5→6,  target 7th → user-chosen.
            val fc = when (cpc) {
                PayCommission.FIFTH -> PayCommission.FOURTH
                PayCommission.SIXTH -> PayCommission.FIFTH
                else -> fromCpc
            }
            val inp = PayFixationInput(
                scenario = scenario, fromCpc = fc, basicPay = basic, gradePay = grade,
                currentLevel = currentLevel, nextLevel = nextLevel, promotionOption = promotionOption,
                targetCpc = cpc,
                newGradePay = newGradePayStr.toIntOrNull() ?: 0,
                incrementAmount = incrementAmtStr.toIntOrNull() ?: 0,
                newScaleMin = newScaleMinStr.toIntOrNull() ?: 0,
                newScaleIncrement = newScaleIncrStr.toIntOrNull() ?: 0,
                postType = postType,
                benefitTier = benefitTier,
                priorBenefits = priorBenefits,
                priorPromotions = priorPromotions,
                exRank = exRank,
                pensionAmount = pensionStr.toIntOrNull() ?: 0,
                isolatedPostKey = isolatedPostKey,
                effectiveDateMillis = effectiveDateMillis,
            )
            // INITIAL_DR and ex-serviceman (PBOR min-of-scale) do not need a basic pay entered.
            if (scenario == FixationScenario.INITIAL_DR ||
                scenario == FixationScenario.EX_SERVICEMAN) PayFixation.calculate(inp)
            else if (basic <= 0) null
            else PayFixation.calculate(inp)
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
                            Icon(Icons.Filled.SwapVerticalCircle, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.payfix_title),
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
                    SectionLabel(stringResource(R.string.payfix_cpc_choice_label))
                    CpcChoiceChips(cpc) { newCpc ->
                        cpc = newCpc
                        if (scenario !in scenariosFor(newCpc)) scenario = FixationScenario.ANNUAL_INCREMENT
                        autoSave.markDirty(buildFormData())
                    }
                }
                // निवडलेल्या वेतन आयोगाचे निश्चिती नियम (पूर्वी प्रशा.विभाग मध्ये होते).
                FixationReckoner.rulesFor(cpc)?.let { rule ->
                    item { CpcRuleCard(rule) }
                }
                item {
                    SectionLabel(stringResource(R.string.payfix_scenario_label))
                    ScenarioChips(scenariosFor(cpc), scenario) { newScenario ->
                        scenario = newScenario
                        autoSave.markDirty(buildFormData())
                    }
                }
                item {
                    SectionLabel(stringResource(R.string.payfix_date_label))
                    DateField(
                        dateMillis = effectiveDateMillis,
                        onClick = { showDatePicker = true },
                        onClear = {
                            effectiveDateMillis = null
                            autoSave.markDirty(buildFormData())
                        },
                    )
                }
                item {
                    SectionLabel(stringResource(R.string.payfix_dept_label))
                    PickerField(
                        text = rkDept?.let { MarathiNames.dept(it.name) } ?: deptLabel.ifBlank { null },
                        hint = stringResource(R.string.reckoner_dept_hint),
                        onClick = { showDeptPicker = true },
                    )
                }
                item {
                    SectionLabel(stringResource(R.string.payfix_post_label))
                    PickerField(
                        text = postLabel.ifBlank { null },
                        hint = if (rkDept == null) stringResource(R.string.reckoner_pick_dept_first)
                               else stringResource(R.string.reckoner_post_hint),
                        onClick = { if (rkDept != null) showPostPicker = true },
                    )
                }

                when (cpc) {
                    // ════ 7th CPC — pay-matrix calculator ════
                    PayCommission.SEVENTH -> {
                        if (scenario == FixationScenario.TRANSITION) {
                            item {
                                SectionLabel(stringResource(R.string.payfix_from_cpc_label))
                                CpcChips(fromCpc) { fromCpc = it; autoSave.markDirty(buildFormData()) }
                            }
                        }
                        when (scenario) {
                            FixationScenario.INITIAL_DR -> item {
                                SectionLabel(stringResource(R.string.payfix_level_label))
                                LevelPicker(currentLevel) { currentLevel = it; autoSave.markDirty(buildFormData()) }
                            }
                            FixationScenario.PROMOTION, FixationScenario.MACP -> {
                                item {
                                    SectionLabel(stringResource(R.string.payfix_current_level_label))
                                    LevelPicker(currentLevel) {
                                        currentLevel = it
                                        if (nextLevel <= it) nextLevel = (it + 1).coerceAtMost(PayMatrix.MAX_LEVEL)
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                                item {
                                    SectionLabel(stringResource(R.string.payfix_next_level_label))
                                    LevelPicker(nextLevel) {
                                        nextLevel = it
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                                item {
                                    NumberField(stringResource(R.string.payfix_current_basic_label), basicPayStr) {
                                        basicPayStr = it.filter { ch -> ch.isDigit() }
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                                if (scenario == FixationScenario.PROMOTION) {
                                    item {
                                        SectionLabel(stringResource(R.string.payfix_promo_option_label))
                                        PromotionOptionChips(promotionOption) {
                                            promotionOption = it
                                            autoSave.markDirty(buildFormData())
                                        }
                                    }
                                }
                            }
                            FixationScenario.ASHWASIT_PRAGATI -> {
                                item {
                                    SectionLabel(stringResource(R.string.payfix_posttype_label))
                                    PostTypeChips(postType) {
                                        postType = it
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                                if (postType == PostType.EKAKI) {
                                    item {
                                        SectionLabel(stringResource(R.string.payfix_ekaki_post_label))
                                        EkakiPostPicker(isolatedPostKey) { isolatedPostKey = it; autoSave.markDirty(buildFormData()) }
                                    }
                                }
                                item {
                                    SectionLabel(stringResource(R.string.payfix_asp_prior_benefit_label))
                                    PriorBenefitChips(priorBenefits) { priorBenefits = it; autoSave.markDirty(buildFormData()) }
                                }
                                item {
                                    SectionLabel(stringResource(R.string.payfix_asp_prior_promo_label))
                                    PriorPromotionChips(priorPromotions) { priorPromotions = it; autoSave.markDirty(buildFormData()) }
                                }
                                item {
                                    SectionLabel(stringResource(R.string.payfix_current_level_label))
                                    LevelPicker(currentLevel) {
                                        currentLevel = it
                                        if (nextLevel <= it) nextLevel = (it + 1).coerceAtMost(PayMatrix.MAX_LEVEL)
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                                item {
                                    NumberField(stringResource(R.string.payfix_current_basic_label), basicPayStr) {
                                        basicPayStr = it.filter { ch -> ch.isDigit() }
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                                if (postType == PostType.REGULAR) {
                                    item {
                                        SectionLabel(stringResource(R.string.payfix_promo_option_label))
                                        PromotionOptionChips(promotionOption) {
                                            promotionOption = it
                                            autoSave.markDirty(buildFormData())
                                        }
                                    }
                                }
                            }
                            FixationScenario.KALBADH -> {
                                item {
                                    SectionLabel(stringResource(R.string.payfix_kalbadh_tier_label))
                                    KalbadhTierChips(benefitTier) { benefitTier = it }
                                }
                                item {
                                    SectionLabel(stringResource(R.string.payfix_current_level_label))
                                    LevelPicker(currentLevel) {
                                        currentLevel = it
                                        if (nextLevel <= it) nextLevel = (it + 1).coerceAtMost(PayMatrix.MAX_LEVEL)
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                                item {
                                    SectionLabel(stringResource(R.string.payfix_next_level_label))
                                    LevelPicker(nextLevel) {
                                        nextLevel = it
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                                item {
                                    NumberField(stringResource(R.string.payfix_current_basic_label), basicPayStr) {
                                        basicPayStr = it.filter { ch -> ch.isDigit() }
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                                item {
                                    SectionLabel(stringResource(R.string.payfix_promo_option_label))
                                    PromotionOptionChips(promotionOption) { promotionOption = it; autoSave.markDirty(buildFormData()) }
                                }
                            }
                            FixationScenario.EX_SERVICEMAN -> {
                                item {
                                    SectionLabel(stringResource(R.string.payfix_exserv_rank_label))
                                    ExRankChips(exRank) { exRank = it }
                                }
                                item {
                                    SectionLabel(stringResource(R.string.payfix_exserv_post_label))
                                    ReemployPostChips { post ->
                                        currentLevel = post.level
                                        postLabel = post.labelMr
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                                item {
                                    SectionLabel(stringResource(R.string.payfix_exserv_level_label))
                                    LevelPicker(currentLevel) { currentLevel = it; autoSave.markDirty(buildFormData()) }
                                }
                                item {
                                    NumberField(stringResource(R.string.payfix_exserv_lastpay_label), basicPayStr) {
                                        basicPayStr = it.filter { ch -> ch.isDigit() }
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                                item {
                                    NumberField(stringResource(R.string.payfix_exserv_pension_label), pensionStr) {
                                        pensionStr = it.filter { ch -> ch.isDigit() }
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                            }
                            FixationScenario.REVERSION -> {
                                item {
                                    SectionLabel(stringResource(R.string.payfix_current_level_label))
                                    LevelPicker(currentLevel) {
                                        currentLevel = it
                                        autoSave.markDirty(buildFormData())
                                        if (nextLevel >= it) nextLevel = (it - 1).coerceAtLeast(PayMatrix.MIN_LEVEL)
                                    }
                                }
                                item {
                                    SectionLabel(stringResource(R.string.payfix_lower_level_label))
                                    LevelPicker(nextLevel) {
                                    nextLevel = it
                                    autoSave.markDirty(buildFormData())
                                }
                                }
                                item {
                                    NumberField(stringResource(R.string.payfix_current_basic_label), basicPayStr) {
                                        basicPayStr = it.filter { ch -> ch.isDigit() }
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                            }
                            FixationScenario.ANNUAL_INCREMENT -> item {
                                NumberField(stringResource(R.string.payfix_current_basic_label), basicPayStr) {
                                    basicPayStr = it.filter { ch -> ch.isDigit() }
                                    autoSave.markDirty(buildFormData())
                                }
                            }
                            FixationScenario.TRANSITION -> {
                                item {
                                    NumberField(stringResource(R.string.payfix_old_basic_label), basicPayStr) {
                                        basicPayStr = it.filter { ch -> ch.isDigit() }
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                                if (fromCpc == PayCommission.FIFTH) item {
                                    NumberField(stringResource(R.string.payfix_grade_pay_label), gradePayStr) {
                                        gradePayStr = it.filter { ch -> ch.isDigit() }
                                        autoSave.markDirty(buildFormData())
                                    }
                                }
                                if (fromCpc == PayCommission.SIXTH) item {
                                    SectionLabel(stringResource(R.string.payfix_target_level_label))
                                    LevelPicker(currentLevel) { currentLevel = it; autoSave.markDirty(buildFormData()) }
                                }
                            }
                        }
                    }

                    // ════ 6th CPC — Pay Band + Grade Pay ════
                    PayCommission.SIXTH -> {
                        item {
                            NumberField(
                                if (scenario == FixationScenario.TRANSITION)
                                    stringResource(R.string.payfix_old_basic_label)
                                else stringResource(R.string.payfix_band_pay_label),
                                basicPayStr,
                            ) { basicPayStr = it.filter { ch -> ch.isDigit() } }
                        }
                        item {
                            NumberField(stringResource(R.string.payfix_grade_pay_label), gradePayStr) {
                                gradePayStr = it.filter { ch -> ch.isDigit() }
                                autoSave.markDirty(buildFormData())
                            }
                        }
                        if (scenario == FixationScenario.PROMOTION || scenario == FixationScenario.MACP ||
                            scenario == FixationScenario.KALBADH || scenario == FixationScenario.ASHWASIT_PRAGATI) item {
                            NumberField(stringResource(R.string.payfix_new_grade_pay_label), newGradePayStr) {
                                newGradePayStr = it.filter { ch -> ch.isDigit() }
                                autoSave.markDirty(buildFormData())
                            }
                        }
                        if (scenario == FixationScenario.REVERSION) item {
                            NumberField(stringResource(R.string.payfix_lower_grade_pay_label), newGradePayStr) {
                                newGradePayStr = it.filter { ch -> ch.isDigit() }
                                autoSave.markDirty(buildFormData())
                            }
                        }
                        // 1-July increment option for promotion / आश्वासित प्रगती / कालबद्ध.
                        if (scenario == FixationScenario.PROMOTION || scenario == FixationScenario.KALBADH ||
                            scenario == FixationScenario.ASHWASIT_PRAGATI) {
                            item {
                                SectionLabel(stringResource(R.string.payfix_promo_option_label))
                                PromotionOptionChips(promotionOption) { promotionOption = it; autoSave.markDirty(buildFormData()) }
                            }
                        }
                    }

                    // ════ 5th CPC — scale-based ════
                    else -> {
                        item {
                            NumberField(
                                if (scenario == FixationScenario.TRANSITION)
                                    stringResource(R.string.payfix_old_basic_label)
                                else stringResource(R.string.payfix_current_basic_label),
                                basicPayStr,
                            ) { basicPayStr = it.filter { ch -> ch.isDigit() } }
                        }
                        if (scenario == FixationScenario.ANNUAL_INCREMENT ||
                            scenario == FixationScenario.PROMOTION ||
                            scenario == FixationScenario.KALBADH ||
                            scenario == FixationScenario.MACP) item {
                            NumberField(stringResource(R.string.payfix_increment_amt_label), incrementAmtStr) {
                                incrementAmtStr = it.filter { ch -> ch.isDigit() }
                                autoSave.markDirty(buildFormData())
                            }
                        }
                        if (scenario == FixationScenario.PROMOTION || scenario == FixationScenario.MACP ||
                            scenario == FixationScenario.KALBADH) {
                            item {
                                NumberField(stringResource(R.string.payfix_new_scale_min_label), newScaleMinStr) {
                                    newScaleMinStr = it.filter { ch -> ch.isDigit() }
                                    autoSave.markDirty(buildFormData())
                                }
                            }
                            item {
                                NumberField(stringResource(R.string.payfix_new_scale_incr_label), newScaleIncrStr) {
                                    newScaleIncrStr = it.filter { ch -> ch.isDigit() }
                                    autoSave.markDirty(buildFormData())
                                }
                            }
                        }
                    }
                }

                output?.let { out ->
                    item { Spacer(Modifier.height(4.dp)) }
                    if (deptLabel.isNotBlank() || postLabel.isNotBlank()) {
                        item {
                            SecondaryInfoCard(
                                titleMr = stringResource(R.string.payfix_dept_post_title),
                                rows = buildList {
                                    if (deptLabel.isNotBlank()) add(stringResource(R.string.payfix_dept_label) to deptLabel)
                                    if (postLabel.isNotBlank()) add(stringResource(R.string.payfix_post_label) to postLabel)
                                },
                            )
                        }
                    }
                    item { ResultCard(out) }
                    item {
                        val ctx = LocalContext.current
                        ExportExcelButton {
                            val rows = buildList {
                                add(listOf(XlsxExporter.header(out.titleMr)))
                                if (deptLabel.isNotBlank()) {
                                    add(listOf(
                                        XlsxExporter.text(ctx.getString(R.string.payfix_dept_label)),
                                        XlsxExporter.text(deptLabel),
                                    ))
                                }
                                if (postLabel.isNotBlank()) {
                                    add(listOf(
                                        XlsxExporter.text(ctx.getString(R.string.payfix_post_label)),
                                        XlsxExporter.text(postLabel),
                                    ))
                                }
                                add(listOf(
                                    XlsxExporter.label(ctx.getString(R.string.export_col_item)),
                                    XlsxExporter.label(ctx.getString(R.string.export_col_amount)),
                                ))
                                out.effectiveDateMr?.let {
                                    add(listOf(
                                        XlsxExporter.text(ctx.getString(R.string.payfix_date_label)),
                                        XlsxExporter.text(it),
                                    ))
                                }
                                out.nextIncrementDateMr?.let {
                                    add(listOf(
                                        XlsxExporter.text(ctx.getString(R.string.payfix_next_incr_date)),
                                        XlsxExporter.text(it),
                                    ))
                                }
                                out.steps.forEach { (label, value) ->
                                    val digits = value.filter { it.isDigit() }
                                    val cell = if (digits.isNotEmpty() && value.startsWith("₹"))
                                        XlsxExporter.rupee(digits.toLong()) else XlsxExporter.text(value)
                                    add(listOf(XlsxExporter.text(label), cell))
                                }
                                add(listOf(XlsxExporter.label(out.resultLabelMr), XlsxExporter.rupee(out.newBasicPay.toLong())))
                                out.ruleMr?.let {
                                    add(emptyList())
                                    add(listOf(XlsxExporter.label("नियम / Rule")))
                                    add(listOf(XlsxExporter.text(it)))
                                }
                            }
                            XlsxExporter.writeAndShare(ctx, "PayFixation", "Pay Fixation", rows)
                        }
                    }

                    // ── Due-vs-drawn difference (arrears) statement: Basic/DA/HRA/Total + NPS ──
                    val oldBasicForDiff = when (cpc) {
                        PayCommission.SIXTH -> (basicPayStr.toIntOrNull() ?: 0) + (gradePayStr.toIntOrNull() ?: 0)
                        else -> basicPayStr.toIntOrNull() ?: 0
                    }
                    val newBasicForDiff = out.newBasicPay
                    val diffEligible = scenario == FixationScenario.PROMOTION ||
                        scenario == FixationScenario.KALBADH ||
                        scenario == FixationScenario.ASHWASIT_PRAGATI ||
                        scenario == FixationScenario.ANNUAL_INCREMENT
                    if (diffEligible && oldBasicForDiff > 0 && newBasicForDiff > oldBasicForDiff) {
                        item {
                            SectionLabel(stringResource(R.string.payfix_diff_title))
                            Text(
                                text = stringResource(R.string.payfix_diff_da_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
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
                            NumberField(stringResource(R.string.payfix_diff_hra_label), diffHraPctStr) {
                                diffHraPctStr = it.filter { ch -> ch.isDigit() }
                                autoSave.markDirty(buildFormData())
                            }
                        }
                        val diffHraPct = diffHraPctStr.toDoubleOrNull() ?: 0.0
                        // The difference statement ALWAYS starts on the actual promotion / आश्वासित
                        // प्रगती date the employee entered — arrears run from that day. (Editable below.)
                        val effectiveFrom = diffFromMillis ?: effectiveDateMillis
                        val effectiveTo = diffToMillis ?: System.currentTimeMillis()
                        item {
                            SectionLabel(stringResource(R.string.payfix_diff_from_label))
                            DateField(
                                dateMillis = effectiveFrom,
                                onClick = { showFromPicker = true },
                                onClear = { diffFromMillis = null; autoSave.markDirty(buildFormData()) },
                            )
                        }
                        item {
                            SectionLabel(stringResource(R.string.payfix_diff_to_label))
                            DateField(
                                dateMillis = effectiveTo,
                                onClick = { showToPicker = true },
                                onClear = { diffToMillis = null; autoSave.markDirty(buildFormData()) },
                            )
                        }
                        // Paid by the day: the first and last months earn only the days that fall
                        // inside the period, instead of every month being charged in full.
                        val inRange = effectiveFrom != null && effectiveTo >= effectiveFrom
                        if (inRange && effectiveFrom != null) {
                            // DCPS/NPS applies only from 01.11.2005, so 4th- and 5th-CPC arrears
                            // carry no contribution deduction.
                            val npsApplies = cpc != PayCommission.FOURTH && cpc != PayCommission.FIFTH
                            // Arrears START on the actual promotion / आश्वासित प्रगती date. Under
                            // विकल्प 2 the rate changes mid-way: from that date the employee is in the
                            // higher level WITHOUT the increment (interim), then on the regular
                            // increment date (1 Jul / 1 Jan) pay is re-fixed to the final basic.
                            val interim = out.interimBasicPay
                            val benefitDate = effectiveDateMillis
                            val stage2From = if (interim != null && benefitDate != null) {
                                PayFixation.regularIncrementDateMillis(
                                    benefitDate, PayFixation.incrementMonthsFor(cpc),
                                )
                            } else null
                            // Last day the interim (no-increment) pay applies — the day before the
                            // re-fixation date. For a Jan–Jun promotion this is 30 June.
                            val interimEnd = stage2From?.let { s ->
                                java.util.Calendar.getInstance().apply {
                                    timeInMillis = s
                                    add(java.util.Calendar.DAY_OF_MONTH, -1)
                                }.timeInMillis
                            }
                            val stmt = PayArrears.statementForRange(
                                oldBasicForDiff.toLong(),
                                (interim ?: newBasicForDiff).toLong(),
                                diffDaRate.percent, diffHraPct, effectiveFrom, effectiveTo,
                                npsApplicable = npsApplies,
                                stage2FromMillis = stage2From,
                                stage2NewBasic = newBasicForDiff.toLong(),
                            )
                            val diffMonths = stmt.months
                            item {
                                Text(
                                    text = stringResource(
                                        R.string.payfix_diff_range_note,
                                        PayFixation.formatDateMr(effectiveFrom),
                                        PayFixation.formatDateMr(effectiveTo),
                                        "$diffMonths",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            }
                            // विकल्प 2: the due pay runs in two stages from the promotion date — the
                            // higher level without the increment up to the day before re-fixation,
                            // then the re-fixed pay from the regular increment date.
                            if (interim != null && stage2From != null && interimEnd != null) {
                                item {
                                    // 7th CPC has S-levels; 6th CPC does not (pay band + grade pay).
                                    val higherPostMr = if (cpc == PayCommission.SEVENTH) "S-$nextLevel"
                                        else stringResource(R.string.payfix_diff_interim_higher_post)
                                    SecondaryInfoCard(
                                        titleMr = stringResource(R.string.payfix_diff_interim_title),
                                        rows = listOf(
                                            stringResource(
                                                R.string.payfix_diff_interim_stage1,
                                                PayFixation.formatDateMr(effectiveFrom),
                                                PayFixation.formatDateMr(interimEnd),
                                                higherPostMr,
                                            ) to formatINR(interim.toLong()),
                                            stringResource(
                                                R.string.payfix_diff_interim_stage2,
                                                PayFixation.formatDateMr(stage2From),
                                            ) to formatINR(newBasicForDiff.toLong()),
                                        ),
                                    )
                                }
                            }
                            item {
                                SecondaryInfoCard(
                                    titleMr = stringResource(R.string.payfix_diff_summary_title),
                                    rows = buildList {
                                        add(stringResource(R.string.payfix_diff_col_diff_basic) to formatINR(stmt.totalDiffBasic))
                                        add(stringResource(R.string.payfix_diff_col_diff_da) to formatINR(stmt.totalDiffDa))
                                        add(stringResource(R.string.payfix_diff_col_diff_hra) to formatINR(stmt.totalDiffHra))
                                        add(stringResource(R.string.payfix_diff_months_count) to "$diffMonths")
                                        add(stringResource(R.string.payfix_diff_days_count) to "${stmt.totalDays}")
                                        add(stringResource(R.string.payfix_diff_total) to formatINR(stmt.totalDiffTotal))
                                        // No NPS line at all for 4th/5th CPC — a "− ₹0" row would
                                        // only invite the question of why it is there.
                                        if (npsApplies) {
                                            add(stringResource(R.string.payfix_diff_nps_total) to ("− " + formatINR(stmt.totalNps)))
                                            // Show BOTH nets so a single statement serves an NPS/DCPS
                                            // employee (10% deducted) and an old-pension employee
                                            // (nothing deducted) — the clerk reads off the right line.
                                            add(stringResource(R.string.payfix_diff_net_with_nps) to formatINR(stmt.netPayable))
                                            add(stringResource(R.string.payfix_diff_net_without_nps) to formatINR(stmt.totalDiffTotal))
                                        } else {
                                            // 4th/5th CPC — no NPS ever, so a single plain net.
                                            add(stringResource(R.string.payfix_diff_net_plain) to formatINR(stmt.netPayable))
                                        }
                                    },
                                )
                            }
                            if (!npsApplies) {
                                item {
                                    Text(
                                        text = stringResource(R.string.payfix_diff_no_nps_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            item {
                                Text(
                                    text = stringResource(R.string.payfix_diff_statement_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                )
                            }
                            // Each month: actual DD.MM.YYYY span + देय / प्राप्त / फरक (basic·DA·HRA·total) + NPS.
                            items(stmt.rows) { r -> DiffMonthDetailCard(r, npsApplies) }
                            item {
                                val ctx = LocalContext.current
                                ExportExcelButton("Difference Statement in Excel") {
                                    val rows = buildList {
                                        add(listOf(XlsxExporter.header(ctx.getString(R.string.payfix_diff_title))))
                                        add(listOf(
                                            XlsxExporter.text(ctx.getString(R.string.da_rate_pct)),
                                            XlsxExporter.text("${diffDaRate.percent}%"),
                                        ))
                                        add(listOf(
                                            XlsxExporter.text(ctx.getString(R.string.payfix_diff_hra_label)),
                                            XlsxExporter.text("${diffHraPct.toInt()}%"),
                                        ))
                                        // The exact period the sheet covers, and the days actually
                                        // paid for — part-months are pro-rated, never rounded up.
                                        add(listOf(
                                            XlsxExporter.text(ctx.getString(R.string.payfix_diff_from_label)),
                                            XlsxExporter.text(PayFixation.formatDateMr(effectiveFrom)),
                                            XlsxExporter.text(ctx.getString(R.string.payfix_diff_to_label)),
                                            XlsxExporter.text(PayFixation.formatDateMr(effectiveTo)),
                                        ))
                                        add(listOf(
                                            XlsxExporter.text(ctx.getString(R.string.payfix_diff_days_count)),
                                            XlsxExporter.text("${stmt.totalDays}"),
                                            XlsxExporter.text(ctx.getString(R.string.payfix_diff_months_count)),
                                            XlsxExporter.text("${stmt.months}"),
                                        ))
                                        // Two-stage due basic under विकल्प 2 — higher level without the
                                        // increment up to 30 June, then re-fixed pay from 1 July.
                                        if (interim != null && stage2From != null && interimEnd != null) {
                                            add(listOf(XlsxExporter.label(ctx.getString(R.string.payfix_diff_interim_title))))
                                            add(listOf(
                                                XlsxExporter.text(ctx.getString(
                                                    R.string.payfix_diff_interim_stage1,
                                                    PayFixation.formatDateMr(effectiveFrom),
                                                    PayFixation.formatDateMr(interimEnd),
                                                    if (cpc == PayCommission.SEVENTH) "S-$nextLevel"
                                                    else ctx.getString(R.string.payfix_diff_interim_higher_post),
                                                )),
                                                XlsxExporter.rupee(interim.toLong()),
                                            ))
                                            add(listOf(
                                                XlsxExporter.text(ctx.getString(
                                                    R.string.payfix_diff_interim_stage2,
                                                    PayFixation.formatDateMr(stage2From),
                                                )),
                                                XlsxExporter.rupee(newBasicForDiff.toLong()),
                                            ))
                                        }
                                        add(emptyList())
                                        // सर्व साधनांसाठी एकच अधिकृत रचना — पहा DiffStatementSheet.
                                        // NPS लागू नसल्यास त्या स्तंभात ० येते व निव्वळ फरक =
                                        // फरक एकूण राहतो, त्यामुळे रचना दोन्ही प्रकरणांत एकच राहते.
                                        addAll(DiffStatementSheet.build(
                                            stmt,
                                            periodLabel = ctx.getString(R.string.tribal_diff_col_period),
                                            periodOf = { PayFixation.formatDateMr(it.startMillis ?: 0L) },
                                        ))
                                    }
                                    XlsxExporter.writeAndShare(ctx, "PayFixation_Difference", "Difference", rows)
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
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
                                        formType = "PayFixation",
                                        title = "Pay Fixation — ${deptLabel.ifBlank { "Draft" }} → ${postLabel.ifBlank { "Draft" }}",
                                        data = buildFormData(),
                                        createdAt = System.currentTimeMillis(),
                                        updatedAt = System.currentTimeMillis(),
                                    ),
                                    fieldLabels = listOf(
                                        "cpc" to "वेतन आयोग",
                                        "scenario" to "परिस्थिती",
                                        "basicPay" to "आधार वेतन",
                                        "gradePay" to "ग्रेड वेतन",
                                        "currentLevel" to "वर्तमान स्तर",
                                        "nextLevel" to "पुढील स्तर",
                                        "deptLabel" to "विभाग",
                                        "postLabel" to "पद",
                                    ),
                                )
                            },
                            isSaving = autoSaveState.status == FormSyncStatus.SAVING,
                        )
                    }
                } ?: run {
                    item {
                        Text(
                            text = stringResource(R.string.payfix_enter_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 16.dp),
                        )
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
                ) {
                    DatePicker(state = dpState)
                }
            }

            if (showFromPicker) {
                val dpState = rememberDatePickerState(initialSelectedDateMillis = diffFromMillis ?: effectiveDateMillis)
                DatePickerDialog(
                    onDismissRequest = { showFromPicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            diffFromMillis = dpState.selectedDateMillis
                            autoSave.markDirty(buildFormData())
                            showFromPicker = false
                        }) { Text(stringResource(R.string.action_ok)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showFromPicker = false }) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    },
                ) {
                    DatePicker(state = dpState)
                }
            }

            if (showToPicker) {
                val dpState = rememberDatePickerState(initialSelectedDateMillis = diffToMillis ?: System.currentTimeMillis())
                DatePickerDialog(
                    onDismissRequest = { showToPicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            diffToMillis = dpState.selectedDateMillis
                            autoSave.markDirty(buildFormData())
                            showToPicker = false
                        }) { Text(stringResource(R.string.action_ok)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showToPicker = false }) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    },
                ) {
                    DatePicker(state = dpState)
                }
            }

            if (showDeptPicker) {
                SearchPickerDialog(
                    titleMr = stringResource(R.string.payfix_dept_label),
                    labels = rkDepartments.map { "${MarathiNames.dept(it.name)}  •  ${it.name}" },
                    onPicked = { idx ->
                        rkDept = rkDepartments[idx]
                        deptLabel = MarathiNames.dept(rkDepartments[idx].name)
                        postLabel = ""
                        autoSave.markDirty(buildFormData())
                        showDeptPicker = false
                    },
                    onDismiss = { showDeptPicker = false },
                )
            }
            if (showPostPicker) {
                val posts = rkDept?.posts ?: emptyList()
                SearchPickerDialog(
                    titleMr = stringResource(R.string.payfix_post_label),
                    labels = posts.map {
                        val mr = MarathiNames.post(it.designation)
                        val name = if (mr != it.designation) "$mr — ${it.designation}" else it.designation
                        "$name   ·   S-${it.level7th}  ·  GP ${it.gradePay6th}"
                    },
                    onPicked = { idx ->
                        val p = posts[idx]
                        // Record the post label AND pre-fill the fixation inputs for it.
                        postLabel = MarathiNames.post(p.designation)
                        currentLevel = p.level7th
                        nextLevel = (p.level7th + 1).coerceAtMost(PayMatrix.MAX_LEVEL)
                        basicPayStr = PayMatrix.startingPay(p.level7th).toString()
                        gradePayStr = p.gradePay6th.toString()
                        autoSave.markDirty(buildFormData())
                        showPostPicker = false
                    },
                    onDismiss = { showPostPicker = false },
                )
            }
        }

    }
}

@Composable
private fun PickerField(text: String?, hint: String, onClick: () -> Unit) {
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
            Text(
                text = text ?: hint,
                style = MaterialTheme.typography.bodyLarge,
                color = if (text != null) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Filled.Search, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SearchPickerDialog(
    titleMr: String,
    labels: List<String>,
    onPicked: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(query, labels) {
        if (query.isBlank()) labels.indices.toList()
        else {
            val q = query.trim().lowercase()
            labels.indices.filter { labels[it].lowercase().contains(q) }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleMr, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.reckoner_search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    itemsIndexed(filtered) { _, origIdx ->
                        Text(
                            text = labels[origIdx],
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPicked(origIdx) }
                                .padding(vertical = 11.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

/** Clickable, read-only date field the employee taps to pick the event date. */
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

// Maharashtra STATE fixation scenarios only — MACP is a Central-Government scheme and is NOT
// applicable to State employees (Maharashtra uses the आश्वासित प्रगती योजना instead), so it is
// not offered here. Order follows how a fixation officer actually works: नवीन नियुक्ती →
// पदोन्नती → आश्वासित प्रगती → कालबद्ध → पदावनती → वार्षिक वेतनवाढ → आयोग संक्रमण.
private fun scenariosFor(cpc: PayCommission): List<FixationScenario> = when (cpc) {
    // 4th CPC: no "transition into" (3rd→4th fitment tables not available)
    PayCommission.FOURTH -> listOf(
        FixationScenario.INITIAL_DR,
        FixationScenario.PROMOTION,
        FixationScenario.KALBADH,
        FixationScenario.REVERSION,
        FixationScenario.ANNUAL_INCREMENT,
    )
    // Three-tier आश्वासित प्रगती योजना is a 7th-CPC construct (GR 02.03.2019),
    // so it is offered only for the 6th/7th CPC.
    PayCommission.SEVENTH -> listOf(
        FixationScenario.INITIAL_DR,
        FixationScenario.PROMOTION,
        FixationScenario.ASHWASIT_PRAGATI,
        FixationScenario.KALBADH,
        FixationScenario.EX_SERVICEMAN,
        FixationScenario.REVERSION,
        FixationScenario.ANNUAL_INCREMENT,
        FixationScenario.TRANSITION,
    )
    // 6th CPC offers the same option-bearing scenarios (promotion / ASP / कालबद्ध) with
    // the 1-July increment option.
    PayCommission.SIXTH -> listOf(
        FixationScenario.INITIAL_DR,
        FixationScenario.PROMOTION,
        FixationScenario.ASHWASIT_PRAGATI,
        FixationScenario.KALBADH,
        FixationScenario.REVERSION,
        FixationScenario.ANNUAL_INCREMENT,
        FixationScenario.TRANSITION,
    )
    else -> listOf(   // 5th CPC
        FixationScenario.INITIAL_DR,
        FixationScenario.PROMOTION,
        FixationScenario.KALBADH,
        FixationScenario.REVERSION,
        FixationScenario.ANNUAL_INCREMENT,
        FixationScenario.TRANSITION,
    )
}

/**
 * निवडलेल्या वेतन आयोगाचे निश्चिती नियम — प्रत्येक आयोगाचे नियम त्याच आयोगासोबत दिसतात.
 * (हा मजकूर पूर्वी प्रशा.विभाग साधनात स्वतंत्र यादी म्हणून होता.)
 */
@Composable
private fun CpcRuleCard(rule: FixationReckoner.CpcRule) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(rule.cpcMr,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(rule.effectiveMr,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f))
            rule.points.forEach { point ->
                Row(Modifier.padding(top = 6.dp)) {
                    Text("•  ", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(point, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.92f))
                }
            }
        }
    }
}

@Composable
private fun CpcChoiceChips(selected: PayCommission, onSelected: (PayCommission) -> Unit) {
    val options = listOf(
        PayCommission.FOURTH, PayCommission.FIFTH, PayCommission.SIXTH, PayCommission.SEVENTH,
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options) { c ->
            FilterChip(
                selected = selected == c,
                onClick = { onSelected(c) },
                label = {
                    Text(
                        text = when (c) {
                            PayCommission.FOURTH -> "४ था वेतन आयोग"
                            PayCommission.FIFTH -> "५ वा वेतन आयोग"
                            PayCommission.SIXTH -> "६ वा वेतन आयोग"
                            else -> "७ वा वेतन आयोग"
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun ScenarioChips(
    options: List<FixationScenario>,
    selected: FixationScenario,
    onSelected: (FixationScenario) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options) { sc ->
            FilterChip(
                selected = selected == sc,
                onClick = { onSelected(sc) },
                label = { Text(sc.labelMr) },
            )
        }
    }
}

@Composable
private fun PostTypeChips(selected: PostType, onSelected: (PostType) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(PostType.entries.toList()) { pt ->
            FilterChip(
                selected = selected == pt,
                onClick = { onSelected(pt) },
                label = { Text(pt.labelMr) },
            )
        }
    }
}

@Composable
private fun ExRankChips(selected: ExRank, onSelected: (ExRank) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ExRank.entries.toList()) { rank ->
            FilterChip(
                selected = selected == rank,
                onClick = { onSelected(rank) },
                label = { Text(rank.labelMr) },
            )
        }
    }
}

/** Suggested civil re-employment post → 7th-CPC level (editable via the level picker below). */
private data class ReemployPost(val labelMr: String, val level: Int)

private val REEMPLOY_POSTS = listOf(
    ReemployPost("लिपिक-टंकलेखक", 6),
    ReemployPost("शिपाई / चौकीदार", 1),
    ReemployPost("पोलीस शिपाई", 7),
    ReemployPost("वाहनचालक", 6),
    ReemployPost("कोतवाल / रोजंदार", 1),
)

@Composable
private fun ReemployPostChips(onPicked: (ReemployPost) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(REEMPLOY_POSTS) { post ->
            FilterChip(
                selected = false,
                onClick = { onPicked(post) },
                label = { Text("${post.labelMr}  (S-${post.level})") },
            )
        }
    }
}

/** Department-wise एकाकी post picker — vertical list grouped by विभाग. */
@Composable
private fun EkakiPostPicker(selectedKey: String, onSelected: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PayFixation.EKAKI_POSTS.forEach { post ->
            val isSel = selectedKey == post.key
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelected(post.key) }
                    .border(
                        1.dp,
                        if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(8.dp),
                    ),
                color = if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                        else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(8.dp),
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        text = post.postMr,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = post.deptMr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                    )
                }
            }
        }
    }
}

@Composable
private fun KalbadhTierChips(selected: Int, onSelected: (Int) -> Unit) {
    val tiers = listOf(1 to "१ ला लाभ (१२ वर्षे)", 2 to "२ रा लाभ (२४ वर्षे)")
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(tiers) { (tier, label) ->
            FilterChip(
                selected = selected == tier,
                onClick = { onSelected(tier) },
                label = { Text(label) },
            )
        }
    }
}

/** Prior कालबद्ध पदोन्नती (12/24-yr) or earlier ASP financial upgradations already availed. */
@Composable
private fun PriorBenefitChips(selected: Int, onSelected: (Int) -> Unit) {
    val opts = listOf(
        0 to "नाही",
        1 to "१ (१२ वर्षे)",
        2 to "२ (१२ + २४ वर्षे)",
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(opts) { (n, label) ->
            FilterChip(
                selected = selected == n,
                onClick = { onSelected(n) },
                label = { Text(label) },
            )
        }
    }
}

/** Functional promotions already received — each counts against the 3-benefit ASP cap. */
@Composable
private fun PriorPromotionChips(selected: Int, onSelected: (Int) -> Unit) {
    val opts = listOf(0 to "नाही", 1 to "१ पदोन्नती", 2 to "२ पदोन्नती", 3 to "३ पदोन्नती")
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(opts) { (n, label) ->
            FilterChip(
                selected = selected == n,
                onClick = { onSelected(n) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun PromotionOptionChips(selected: PromotionOption, onSelected: (PromotionOption) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(PromotionOption.entries.toList()) { opt ->
            FilterChip(
                selected = selected == opt,
                onClick = { onSelected(opt) },
                label = { Text(opt.labelMr) },
            )
        }
    }
}

@Composable
private fun CpcChips(selected: PayCommission, onSelected: (PayCommission) -> Unit) {
    // Only actual, notified Maharashtra transitions — no speculative 8th CPC (Central/future).
    val options = listOf(
        PayCommission.FOURTH, PayCommission.FIFTH, PayCommission.SIXTH,
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options) { cpc ->
            FilterChip(
                selected = selected == cpc,
                onClick = { onSelected(cpc) },
                label = {
                    Text(
                        text = when (cpc) {
                            PayCommission.FOURTH -> "४ → ५"
                            PayCommission.FIFTH -> "५ → ६"
                            PayCommission.SIXTH -> "६ → ७"
                            else -> cpc.labelMr
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun LevelPicker(selected: Int, onSelected: (Int) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
    ) {
        items(PayMatrix.allLevels()) { lvl ->
            val isSel = selected == lvl
            Surface(
                modifier = Modifier
                    .size(width = 64.dp, height = 40.dp)
                    .clickable { onSelected(lvl) },
                shape = RoundedCornerShape(8.dp),
                color = if (isSel) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface,
                tonalElevation = if (isSel) 4.dp else 1.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "S-$lvl",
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
private fun NumberField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        prefix = { Text("₹") },
    )
}

@Composable
private fun ResultCard(out: PayFixationOutput) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = out.titleMr,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = out.resultLabelMr,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
            )
            Text(
                text = formatRupee(out.newBasicPay),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
            )
            // Only the NEXT INCREMENT date — the entered date is already shown in its own
            // field above, but this one is computed and depends on which fixation option the
            // employee chose (1 January vs 1 July), so it has to be visible to be checked.
            out.nextIncrementDateMr?.let { d ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.payfix_next_incr_date) + ":  " + d,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (out.steps.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(10.dp)) {
                        out.steps.forEach { (label, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                                    modifier = Modifier.weight(1f))
                                Text(value, style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            out.warningMr?.let {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "ℹ  $it",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                )
            }
            out.ruleMr?.let {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "📘  $it",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}

private val inrFormat = NumberFormat.getNumberInstance(Locale("en", "IN"))
private fun formatRupee(amount: Int): String =
    "₹" + inrFormat.format(amount.toLong())
