package com.officerdiary.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SwapVerticalCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.tools.FixationScenario
import com.officerdiary.tools.PayCommission
import com.officerdiary.tools.PayFixation
import com.officerdiary.tools.PayFixationInput
import com.officerdiary.tools.PayFixationOutput
import com.officerdiary.tools.PayMatrix
import com.officerdiary.tools.PromotionOption
import com.officerdiary.util.XlsxExporter
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayFixationScreen(navController: NavController) {
    // Top-level choice: 5th / 6th / 7th pay commission fixation.
    var cpc by remember { mutableStateOf(PayCommission.SEVENTH) }
    var scenario by remember { mutableStateOf(FixationScenario.PROMOTION) }
    var fromCpc by remember { mutableStateOf(PayCommission.SIXTH) }
    var basicPayStr by remember { mutableStateOf("") }
    var gradePayStr by remember { mutableStateOf("") }
    var newGradePayStr by remember { mutableStateOf("") }
    var incrementAmtStr by remember { mutableStateOf("") }
    var newScaleMinStr by remember { mutableStateOf("") }
    var newScaleIncrStr by remember { mutableStateOf("") }
    var currentLevel by remember { mutableStateOf(13) }
    var nextLevel by remember { mutableStateOf(14) }
    var promotionOption by remember { mutableStateOf(PromotionOption.ON_PROMOTION) }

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
            )
            if (scenario == FixationScenario.INITIAL_DR) PayFixation.calculate(inp)
            else if (basic <= 0) null
            else PayFixation.calculate(inp)
        }
    }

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
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                SectionLabel(stringResource(R.string.payfix_cpc_choice_label))
                CpcChoiceChips(cpc) { newCpc ->
                    cpc = newCpc
                    if (scenario !in scenariosFor(newCpc)) scenario = FixationScenario.ANNUAL_INCREMENT
                }
            }
            item {
                SectionLabel(stringResource(R.string.payfix_scenario_label))
                ScenarioChips(scenariosFor(cpc), scenario) { scenario = it }
            }

            when (cpc) {
                // ════ 7th CPC — pay-matrix calculator ════
                PayCommission.SEVENTH -> {
                    if (scenario == FixationScenario.TRANSITION) {
                        item {
                            SectionLabel(stringResource(R.string.payfix_from_cpc_label))
                            CpcChips(fromCpc) { fromCpc = it }
                        }
                    }
                    when (scenario) {
                        FixationScenario.INITIAL_DR -> item {
                            SectionLabel(stringResource(R.string.payfix_level_label))
                            LevelPicker(currentLevel) { currentLevel = it }
                        }
                        FixationScenario.PROMOTION, FixationScenario.MACP -> {
                            item {
                                SectionLabel(stringResource(R.string.payfix_current_level_label))
                                LevelPicker(currentLevel) {
                                    currentLevel = it
                                    if (nextLevel <= it) nextLevel = (it + 1).coerceAtMost(PayMatrix.MAX_LEVEL)
                                }
                            }
                            item {
                                SectionLabel(stringResource(R.string.payfix_next_level_label))
                                LevelPicker(nextLevel) { nextLevel = it }
                            }
                            item {
                                NumberField(stringResource(R.string.payfix_current_basic_label), basicPayStr) {
                                    basicPayStr = it.filter { ch -> ch.isDigit() }
                                }
                            }
                            if (scenario == FixationScenario.PROMOTION) {
                                item {
                                    SectionLabel(stringResource(R.string.payfix_promo_option_label))
                                    PromotionOptionChips(promotionOption) { promotionOption = it }
                                }
                            }
                        }
                        FixationScenario.ANNUAL_INCREMENT -> item {
                            NumberField(stringResource(R.string.payfix_current_basic_label), basicPayStr) {
                                basicPayStr = it.filter { ch -> ch.isDigit() }
                            }
                        }
                        FixationScenario.TRANSITION -> {
                            item {
                                NumberField(stringResource(R.string.payfix_old_basic_label), basicPayStr) {
                                    basicPayStr = it.filter { ch -> ch.isDigit() }
                                }
                            }
                            if (fromCpc == PayCommission.FIFTH) item {
                                NumberField(stringResource(R.string.payfix_grade_pay_label), gradePayStr) {
                                    gradePayStr = it.filter { ch -> ch.isDigit() }
                                }
                            }
                            if (fromCpc == PayCommission.SIXTH) item {
                                SectionLabel(stringResource(R.string.payfix_target_level_label))
                                LevelPicker(currentLevel) { currentLevel = it }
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
                        }
                    }
                    if (scenario == FixationScenario.PROMOTION || scenario == FixationScenario.MACP) item {
                        NumberField(stringResource(R.string.payfix_new_grade_pay_label), newGradePayStr) {
                            newGradePayStr = it.filter { ch -> ch.isDigit() }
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
                        scenario == FixationScenario.MACP) item {
                        NumberField(stringResource(R.string.payfix_increment_amt_label), incrementAmtStr) {
                            incrementAmtStr = it.filter { ch -> ch.isDigit() }
                        }
                    }
                    if (scenario == FixationScenario.PROMOTION || scenario == FixationScenario.MACP) {
                        item {
                            NumberField(stringResource(R.string.payfix_new_scale_min_label), newScaleMinStr) {
                                newScaleMinStr = it.filter { ch -> ch.isDigit() }
                            }
                        }
                        item {
                            NumberField(stringResource(R.string.payfix_new_scale_incr_label), newScaleIncrStr) {
                                newScaleIncrStr = it.filter { ch -> ch.isDigit() }
                            }
                        }
                    }
                }
            }

            output?.let { out ->
                item { Spacer(Modifier.height(4.dp)) }
                item { ResultCard(out) }
                item {
                    val ctx = LocalContext.current
                    ExportExcelButton {
                        val rows = buildList {
                            add(listOf(XlsxExporter.header(out.titleMr)))
                            add(listOf(
                                XlsxExporter.label(ctx.getString(R.string.export_col_item)),
                                XlsxExporter.label(ctx.getString(R.string.export_col_amount)),
                            ))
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
                item { Spacer(Modifier.height(12.dp)) }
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
    }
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

private fun scenariosFor(cpc: PayCommission): List<FixationScenario> =
    if (cpc == PayCommission.FOURTH)
        // 4th CPC: no "transition into" (3rd→4th fitment tables not available)
        listOf(
            FixationScenario.ANNUAL_INCREMENT,
            FixationScenario.PROMOTION,
            FixationScenario.MACP,
            FixationScenario.INITIAL_DR,
        )
    else FixationScenario.entries.toList()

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
    val options = listOf(
        PayCommission.FOURTH, PayCommission.FIFTH,
        PayCommission.SIXTH, PayCommission.SEVENTH,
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
                            PayCommission.SEVENTH -> "७ → ८ (अंदाजे)"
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
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f))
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
