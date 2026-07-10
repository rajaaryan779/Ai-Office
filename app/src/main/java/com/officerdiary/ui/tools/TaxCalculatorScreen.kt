package com.officerdiary.ui.tools

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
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
import com.officerdiary.util.XlsxExporter
import com.officerdiary.tools.FinancialYear
import com.officerdiary.tools.Regime
import com.officerdiary.tools.TaxCalculator
import com.officerdiary.tools.TaxInput
import com.officerdiary.tools.TaxOutput
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaxCalculatorScreen(navController: NavController) {
    var fy by remember { mutableStateOf(FinancialYear.FY_2025_26) }
    var regime by remember { mutableStateOf(Regime.NEW) }
    var gross by remember { mutableStateOf("") }
    var s80c by remember { mutableStateOf("") }
    var s80d by remember { mutableStateOf("") }
    var hra by remember { mutableStateOf("") }
    var loan24b by remember { mutableStateOf("") }
    var other by remember { mutableStateOf("") }

    val output by remember {
        derivedStateOf {
            val g = gross.toDoubleOrNull() ?: 0.0
            if (g <= 0) null
            else TaxCalculator.calculate(
                TaxInput(
                    grossAnnual = g,
                    regime = regime,
                    fy = fy,
                    section80C = s80c.toDoubleOrNull() ?: 0.0,
                    section80D = s80d.toDoubleOrNull() ?: 0.0,
                    hraExemption = hra.toDoubleOrNull() ?: 0.0,
                    homeLoanInterest24b = loan24b.toDoubleOrNull() ?: 0.0,
                    otherDeductions = other.toDoubleOrNull() ?: 0.0,
                )
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Calculate, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.tax_title),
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
                Text(stringResource(R.string.tax_fy_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = fy == FinancialYear.FY_2024_25,
                        onClick = { fy = FinancialYear.FY_2024_25 },
                        label = { Text("२०२४-२५") })
                    FilterChip(selected = fy == FinancialYear.FY_2025_26,
                        onClick = { fy = FinancialYear.FY_2025_26 },
                        label = { Text("२०२५-२६") })
                }
            }
            item {
                Text(stringResource(R.string.tax_regime_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = regime == Regime.NEW,
                        onClick = { regime = Regime.NEW },
                        label = { Text(stringResource(R.string.tax_regime_new)) })
                    FilterChip(selected = regime == Regime.OLD,
                        onClick = { regime = Regime.OLD },
                        label = { Text(stringResource(R.string.tax_regime_old)) })
                }
            }
            item {
                NumberField(
                    label = stringResource(R.string.tax_gross_label),
                    value = gross,
                    onChange = { gross = it.filter { ch -> ch.isDigit() } },
                )
            }
            if (regime == Regime.OLD) {
                item {
                    Text(stringResource(R.string.tax_old_deductions_header),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp))
                }
                item {
                    NumberField(
                        label = stringResource(R.string.tax_80c),
                        value = s80c, onChange = { s80c = it.filter { ch -> ch.isDigit() } },
                    )
                }
                item {
                    NumberField(
                        label = stringResource(R.string.tax_80d),
                        value = s80d, onChange = { s80d = it.filter { ch -> ch.isDigit() } },
                    )
                }
                item {
                    NumberField(
                        label = stringResource(R.string.tax_hra),
                        value = hra, onChange = { hra = it.filter { ch -> ch.isDigit() } },
                    )
                }
                item {
                    NumberField(
                        label = stringResource(R.string.tax_loan24b),
                        value = loan24b, onChange = { loan24b = it.filter { ch -> ch.isDigit() } },
                    )
                }
                item {
                    NumberField(
                        label = stringResource(R.string.tax_other),
                        value = other, onChange = { other = it.filter { ch -> ch.isDigit() } },
                    )
                }
            }
            output?.let { out ->
                item { Spacer(Modifier.height(4.dp)) }
                item { ResultCard(out) }
                item { SlabBreakdown(out) }
                item {
                    val ctx = LocalContext.current
                    ExportExcelButton {
                        val items = listOf(
                            ctx.getString(R.string.tax_fy_label) to XlsxExporter.text(out.fyLabelMr),
                            ctx.getString(R.string.tax_regime_label) to XlsxExporter.text(out.regimeLabelMr),
                            ctx.getString(R.string.tax_total_deductions) to XlsxExporter.rupee(out.totalDeductions),
                            ctx.getString(R.string.tax_taxable_income) to XlsxExporter.rupee(out.taxableIncome),
                            ctx.getString(R.string.tax_base_tax) to XlsxExporter.rupee(out.baseTax),
                            ctx.getString(R.string.tax_rebate_87a) to XlsxExporter.rupee(out.rebate87A),
                            ctx.getString(R.string.tax_cess) to XlsxExporter.rupee(out.cess),
                            ctx.getString(R.string.tax_total_tax_label) to XlsxExporter.rupee(out.totalTax),
                            ctx.getString(R.string.tax_net_annual) to XlsxExporter.rupee(out.netAnnual),
                            ctx.getString(R.string.tax_net_monthly) to XlsxExporter.rupee(out.netMonthly),
                            ctx.getString(R.string.tax_effective_rate) to XlsxExporter.number(out.effectiveRatePct, 2),
                        )
                        val rows = XlsxExporter.kvSheet(
                            title = ctx.getString(R.string.tax_title),
                            itemHeader = ctx.getString(R.string.export_col_item),
                            valueHeader = ctx.getString(R.string.export_col_amount),
                            items = items,
                        )
                        XlsxExporter.writeAndShare(ctx, "IncomeTax", "Income Tax", rows)
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            } ?: run {
                item {
                    Text(
                        text = stringResource(R.string.tax_enter_income_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        prefix = { Text("₹") },
    )
}

@Composable
private fun ResultCard(out: TaxOutput) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "${out.regimeLabelMr} · ${out.fyLabelMr}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.tax_total_tax_label),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
            )
            Text(
                text = formatRupee(out.totalTax),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.tax_monthly_tds, formatRupee(out.monthlyTds)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
            )
            Spacer(Modifier.height(12.dp))
            DetailRow(stringResource(R.string.tax_total_deductions), formatRupee(out.totalDeductions))
            DetailRow(stringResource(R.string.tax_taxable_income), formatRupee(out.taxableIncome))
            DetailRow(stringResource(R.string.tax_base_tax), formatRupee(out.baseTax))
            if (out.rebate87A > 0) {
                DetailRow(stringResource(R.string.tax_rebate_87a), "− " + formatRupee(out.rebate87A))
            }
            DetailRow(stringResource(R.string.tax_cess), formatRupee(out.cess))
            Spacer(Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(10.dp)) {
                    DetailRow(stringResource(R.string.tax_net_annual), formatRupee(out.netAnnual), bold = true)
                    DetailRow(stringResource(R.string.tax_net_monthly), formatRupee(out.netMonthly), bold = true)
                    DetailRow(stringResource(R.string.tax_effective_rate),
                        String.format(Locale.ENGLISH, "%.2f", out.effectiveRatePct) + " %")
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f),
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal)
        Text(value, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun SlabBreakdown(out: TaxOutput) {
    if (out.slabs.isEmpty()) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(stringResource(R.string.tax_slab_breakdown_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            out.slabs.forEach { slab ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(slab.rangeLabel, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = formatRupee(slab.taxableInThisSlab) + "  @  " +
                                String.format(Locale.ENGLISH, "%.0f", slab.rate * 100) + " %",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        )
                    }
                    Text(
                        text = formatRupee(slab.tax),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

private val inrFormat = NumberFormat.getNumberInstance(Locale("en", "IN"))
private fun formatRupee(amount: Double): String =
    "₹" + inrFormat.format(amount.toLong())
