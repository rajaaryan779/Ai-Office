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
import androidx.compose.material.icons.filled.Elderly
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.tools.PensionCalculator
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PensionCalculatorScreen(navController: NavController) {
    var basicStr by remember { mutableStateOf("") }
    var daStr by remember { mutableStateOf("") }
    var commPctStr by remember { mutableStateOf("40") }
    var ageStr by remember { mutableStateOf("59") }

    val basic by remember(basicStr) { derivedStateOf { basicStr.toLongOrNull() ?: 0L } }
    val daPct by remember(daStr) { derivedStateOf { daStr.toDoubleOrNull() ?: 0.0 } }
    val commPct by remember(commPctStr) { derivedStateOf { commPctStr.toDoubleOrNull() ?: 0.0 } }
    val age by remember(ageStr) { derivedStateOf { ageStr.toIntOrNull() ?: 59 } }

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
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ToolNumberField(
                    label = stringResource(R.string.pension_basic_label),
                    value = basicStr, onChange = { basicStr = it },
                )
            }
            item {
                ToolDecimalField(
                    label = stringResource(R.string.pension_da_label),
                    value = daStr, onChange = { daStr = it }, suffix = "%",
                )
            }
            item {
                ToolDecimalField(
                    label = stringResource(R.string.pension_comm_pct_label),
                    value = commPctStr, onChange = { commPctStr = it }, suffix = "%",
                )
            }
            item {
                ToolNumberField(
                    label = stringResource(R.string.pension_age_label),
                    value = ageStr, prefix = null, onChange = { ageStr = it },
                )
            }
            if (basic > 0 && daStr.isNotBlank()) {
                val out = PensionCalculator.compute(basic, daPct, commPct, age)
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
                item {
                    SecondaryInfoCard(
                        titleMr = stringResource(R.string.pension_family_title),
                        rows = listOf(
                            stringResource(R.string.pension_family_enhanced_50) to formatINR(out.familyPensionEnhancedTotalMonthly),
                            stringResource(R.string.pension_family_basic_30) to formatINR(out.familyPensionMonthly),
                            stringResource(R.string.pension_da_on_pension, daPct.toString()) to formatINR(out.familyPensionDaMonthly),
                            stringResource(R.string.pension_family_total) to formatINR(out.familyPensionTotalMonthly),
                        ),
                    )
                }
                item {
                    Text(stringResource(R.string.pension_family_enhanced_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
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
            } else {
                item {
                    Text(stringResource(R.string.pension_enter_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 16.dp))
                }
            }
        }
    }
}
