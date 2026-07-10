package com.officerdiary.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Percent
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.tools.DaCalculator
import com.officerdiary.tools.DaRate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaCalculatorScreen(navController: NavController) {
    var basicStr by remember { mutableStateOf("") }
    var selectedRate by remember { mutableStateOf(DaCalculator.RATES.last()) }
    var arrearsMonths by remember { mutableStateOf("6") }
    var oldRate by remember { mutableStateOf(DaCalculator.RATES[DaCalculator.RATES.size - 2]) }

    val basic by remember(basicStr) { derivedStateOf { basicStr.toLongOrNull() ?: 0L } }
    val months by remember(arrearsMonths) { derivedStateOf { arrearsMonths.toIntOrNull() ?: 0 } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Percent, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.da_title),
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
                    label = stringResource(R.string.da_basic_label),
                    value = basicStr,
                    onChange = { basicStr = it },
                )
            }
            item {
                Text(stringResource(R.string.da_rate_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.padding(top = 4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DaCalculator.RATES) { rate: DaRate ->
                        FilterChip(
                            selected = selectedRate == rate,
                            onClick = { selectedRate = rate },
                            label = { Text(rate.effectiveLabelMr) },
                        )
                    }
                }
            }
            if (basic > 0) {
                val out = DaCalculator.compute(basic, selectedRate.percent)
                item {
                    ResultPrimaryCard(
                        titleMr = "${selectedRate.effectiveLabelMr} पर्यंत",
                        headlineLabelMr = stringResource(R.string.da_monthly_label),
                        headlineValue = formatINR(out.monthlyDa),
                        rows = listOf(
                            stringResource(R.string.da_basic_label_short) to formatINR(out.basic),
                            stringResource(R.string.da_rate_pct) to "${out.ratePct} %",
                            stringResource(R.string.da_annual_label) to formatINR(out.annualDa),
                            stringResource(R.string.da_total_emolument) to formatINR(out.totalEmolument),
                        ),
                    )
                }
                item {
                    Text(stringResource(R.string.da_arrears_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp))
                }
                item {
                    Text(stringResource(R.string.da_old_rate_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(DaCalculator.RATES) { rate ->
                            FilterChip(
                                selected = oldRate == rate,
                                onClick = { oldRate = rate },
                                label = { Text("${rate.percent}%") },
                            )
                        }
                    }
                }
                item {
                    ToolNumberField(
                        label = stringResource(R.string.da_arrears_months),
                        value = arrearsMonths,
                        onChange = { arrearsMonths = it },
                    )
                }
                if (months > 0 && oldRate.percent < selectedRate.percent) {
                    val arr = DaCalculator.computeArrears(basic, oldRate.percent, selectedRate.percent, months)
                    item {
                        SecondaryInfoCard(
                            titleMr = stringResource(R.string.da_arrears_result_title),
                            rows = listOf(
                                stringResource(R.string.da_arrears_per_month) to formatINR(arr.arrearsPerMonth),
                                stringResource(R.string.da_arrears_months_count) to "${arr.months}",
                                stringResource(R.string.da_arrears_total) to formatINR(arr.totalArrears),
                            ),
                        )
                    }
                }
            } else {
                item {
                    Text(stringResource(R.string.da_enter_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 16.dp))
                }
            }
        }
    }
}
