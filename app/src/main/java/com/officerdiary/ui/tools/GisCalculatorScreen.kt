package com.officerdiary.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.tools.GisCalculator
import com.officerdiary.tools.GisClass
import com.officerdiary.tools.GisClassPeriod
import com.officerdiary.util.XlsxExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GisCalculatorScreen(navController: NavController) {
    var yrIV by remember { mutableStateOf("") }
    var yrIII by remember { mutableStateOf("") }
    var yrII by remember { mutableStateOf("") }
    var yrI by remember { mutableStateOf("") }
    var rateStr by remember { mutableStateOf(GisCalculator.DEFAULT_RATE.toString()) }

    fun yrs(s: String) = s.toIntOrNull()?.coerceIn(0, 45) ?: 0
    val rate = rateStr.toDoubleOrNull() ?: GisCalculator.DEFAULT_RATE
    val periods = listOf(
        GisClassPeriod(GisClass.IV, yrs(yrIV)),
        GisClassPeriod(GisClass.III, yrs(yrIII)),
        GisClassPeriod(GisClass.II, yrs(yrII)),
        GisClassPeriod(GisClass.I, yrs(yrI)),
    )
    val totalYears = periods.sumOf { it.years }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.HealthAndSafety, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.gis_title),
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
                Text(
                    stringResource(R.string.gis_years_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
            }
            item { ToolNumberField(stringResource(R.string.gis_class4_years), yrIV, prefix = null) { yrIV = it } }
            item { ToolNumberField(stringResource(R.string.gis_class3_years), yrIII, prefix = null) { yrIII = it } }
            item { ToolNumberField(stringResource(R.string.gis_class2_years), yrII, prefix = null) { yrII = it } }
            item { ToolNumberField(stringResource(R.string.gis_class1_years), yrI, prefix = null) { yrI = it } }
            item { ToolDecimalField(stringResource(R.string.gis_rate_label), rateStr, { rateStr = it }, suffix = "%") }

            if (totalYears in 1..45 && rate > 0) {
                val out = GisCalculator.compute(periods, rate)
                item {
                    ResultPrimaryCard(
                        titleMr = stringResource(R.string.gis_summary_title),
                        headlineLabelMr = stringResource(R.string.gis_maturity_label),
                        headlineValue = formatINR(out.maturity),
                        rows = listOf(
                            stringResource(R.string.gis_total_years) to "${out.totalYears}",
                            stringResource(R.string.gis_total_savings) to formatINR(out.totalContributed),
                            stringResource(R.string.gis_total_interest) to formatINR(out.totalInterest),
                            stringResource(R.string.gis_cover_label) to formatINR(out.insuranceCover),
                            stringResource(R.string.gis_rate_used) to "${out.ratePct} %",
                        ),
                        footerNoteMr = stringResource(R.string.gis_note),
                    )
                }
                item {
                    val ctx = LocalContext.current
                    ExportExcelButton {
                        val rows = buildList {
                            add(listOf(XlsxExporter.header(ctx.getString(R.string.gis_title))))
                            add(listOf(
                                XlsxExporter.label(ctx.getString(R.string.export_col_item)),
                                XlsxExporter.label(ctx.getString(R.string.export_col_amount)),
                            ))
                            add(listOf(XlsxExporter.text(ctx.getString(R.string.gis_total_savings)), XlsxExporter.rupee(out.totalContributed)))
                            add(listOf(XlsxExporter.text(ctx.getString(R.string.gis_total_interest)), XlsxExporter.rupee(out.totalInterest)))
                            add(listOf(XlsxExporter.text(ctx.getString(R.string.gis_maturity_label)), XlsxExporter.rupee(out.maturity)))
                            add(listOf(XlsxExporter.text(ctx.getString(R.string.gis_cover_label)), XlsxExporter.rupee(out.insuranceCover)))
                            add(emptyList())
                            add(listOf(
                                XlsxExporter.header(ctx.getString(R.string.gis_phase_col_class)),
                                XlsxExporter.header(ctx.getString(R.string.gis_phase_col_years)),
                                XlsxExporter.header(ctx.getString(R.string.gis_phase_col_savings)),
                                XlsxExporter.header(ctx.getString(R.string.export_col_closing)),
                            ))
                            out.phases.forEach { p ->
                                add(listOf(
                                    XlsxExporter.text(p.clsLabelMr),
                                    XlsxExporter.text("${p.years}"),
                                    XlsxExporter.rupee(p.monthlySavings),
                                    XlsxExporter.rupee(p.balanceEnd),
                                ))
                            }
                        }
                        XlsxExporter.writeAndShare(ctx, "GIS", "GIS", rows)
                    }
                }
                item {
                    Text(stringResource(R.string.gis_phase_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp))
                }
                items(out.phases) { p ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(p.clsLabelMr, fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.titleMedium)
                                Text(formatINR(p.balanceEnd),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = stringResource(R.string.gis_phase_detail,
                                    p.years, formatINR(p.monthlySavings)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            )
                        }
                    }
                }
            } else {
                item {
                    Text(stringResource(R.string.gis_enter_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 16.dp))
                }
            }
        }
    }
}
