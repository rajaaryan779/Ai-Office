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
import androidx.compose.material.icons.filled.Savings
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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.tools.GpfCalculator
import com.officerdiary.util.XlsxExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GpfCalculatorScreen(navController: NavController) {
    var openingStr by remember { mutableStateOf("") }
    var monthlyStr by remember { mutableStateOf("") }
    var rateStr by remember { mutableStateOf(GpfCalculator.DEFAULT_RATE.toString()) }

    val opening by remember(openingStr) { derivedStateOf { openingStr.toLongOrNull() ?: 0L } }
    val monthly by remember(monthlyStr) { derivedStateOf { monthlyStr.toLongOrNull() ?: 0L } }
    val rate by remember(rateStr) { derivedStateOf { rateStr.toDoubleOrNull() ?: GpfCalculator.DEFAULT_RATE } }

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
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ToolNumberField(
                    label = stringResource(R.string.gpf_opening_label),
                    value = openingStr, onChange = { openingStr = it },
                )
            }
            item {
                ToolNumberField(
                    label = stringResource(R.string.gpf_monthly_label),
                    value = monthlyStr, onChange = { monthlyStr = it },
                )
            }
            item {
                ToolDecimalField(
                    label = stringResource(R.string.gpf_rate_label),
                    value = rateStr, onChange = { rateStr = it }, suffix = "%",
                )
            }
            if (monthly > 0 && rate > 0) {
                val out = GpfCalculator.compute(opening, monthly, rate)
                item {
                    ResultPrimaryCard(
                        titleMr = stringResource(R.string.gpf_summary_title),
                        headlineLabelMr = stringResource(R.string.gpf_closing_label),
                        headlineValue = formatINR(out.closingBalance),
                        rows = listOf(
                            stringResource(R.string.gpf_opening_label) to formatINR(out.openingBalance),
                            stringResource(R.string.gpf_total_contribution) to formatINR(out.totalContribution),
                            stringResource(R.string.gpf_total_interest) to formatINR(out.totalInterest),
                            stringResource(R.string.gpf_rate_used) to "${out.ratePct} %",
                        ),
                        footerNoteMr = stringResource(R.string.gpf_note),
                    )
                }
                item {
                    val ctx = LocalContext.current
                    ExportExcelButton {
                        val rows = buildList {
                            add(listOf(XlsxExporter.header(ctx.getString(R.string.gpf_title))))
                            add(listOf(
                                XlsxExporter.label(ctx.getString(R.string.export_col_item)),
                                XlsxExporter.label(ctx.getString(R.string.export_col_amount)),
                            ))
                            add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_opening_label)), XlsxExporter.rupee(out.openingBalance)))
                            add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_total_contribution)), XlsxExporter.rupee(out.totalContribution)))
                            add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_total_interest)), XlsxExporter.rupee(out.totalInterest)))
                            add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_closing_label)), XlsxExporter.rupee(out.closingBalance)))
                            add(listOf(XlsxExporter.text(ctx.getString(R.string.gpf_rate_used)), XlsxExporter.number(out.ratePct, 2)))
                            add(emptyList())
                            add(listOf(
                                XlsxExporter.header(ctx.getString(R.string.export_col_month)),
                                XlsxExporter.header(ctx.getString(R.string.export_col_opening)),
                                XlsxExporter.header(ctx.getString(R.string.export_col_contribution)),
                                XlsxExporter.header(ctx.getString(R.string.export_col_interest)),
                                XlsxExporter.header(ctx.getString(R.string.export_col_closing)),
                            ))
                            out.rows.forEach { r ->
                                add(listOf(
                                    XlsxExporter.text(r.monthMr),
                                    XlsxExporter.rupee(r.openingBalance),
                                    XlsxExporter.rupee(r.contribution),
                                    XlsxExporter.rupee(r.interestAccrued),
                                    XlsxExporter.rupee(r.closingBalance),
                                ))
                            }
                        }
                        XlsxExporter.writeAndShare(ctx, "GPF", "GPF", rows)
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
                                    formatINR(row.interestAccrued)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            )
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
    }
}
