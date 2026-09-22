package com.officerdiary.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.officerdiary.tools.PayArrears
import com.officerdiary.tools.PayFixation
import java.text.NumberFormat
import java.util.Locale

private val IN_FMT = NumberFormat.getNumberInstance(Locale("en", "IN"))
fun formatINR(amount: Long): String = "₹" + IN_FMT.format(amount)
// .toLong() कापत होते (1234.99 -> 1234); आता योग्य पूर्णांकन.
fun formatINR(amount: Double): String = "₹" + IN_FMT.format(kotlin.math.round(amount).toLong())

@Composable
fun ToolNumberField(
    label: String,
    value: String,
    prefix: String? = "₹",
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter { ch -> ch.isDigit() }) },
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        prefix = prefix?.let { { Text(it) } },
    )
}

@Composable
fun ToolTextField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun ToolDecimalField(label: String, value: String, onChange: (String) -> Unit, suffix: String? = null) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            onChange(raw.filter { it.isDigit() || it == '.' }.let {
                val firstDot = it.indexOf('.')
                if (firstDot < 0) it else it.take(firstDot + 1) + it.drop(firstDot + 1).filter { c -> c != '.' }
            })
        },
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        suffix = suffix?.let { { Text(it) } },
    )
}

@Composable
fun ResultPrimaryCard(
    titleMr: String,
    headlineLabelMr: String,
    headlineValue: String,
    rows: List<Pair<String, String>>,
    footerNoteMr: String? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = titleMr,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = headlineLabelMr,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
            )
            Text(
                text = headlineValue,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
            )
            if (rows.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(10.dp)) {
                        rows.forEach { (label, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                // weight(1f) lets a long Marathi label wrap instead of
                                // pushing the ₹ value off-screen.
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
            footerNoteMr?.let {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "ℹ  $it",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                )
            }
        }
    }
}

/** @param label optional button text; defaults to the shared "Excel मध्ये उतरवा" string. */
@Composable
fun ExportExcelButton(label: String? = null, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary,
        ),
    ) {
        Icon(Icons.Filled.FileDownload, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(
            text = label
                ?: androidx.compose.ui.res.stringResource(com.officerdiary.R.string.action_export_excel),
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** DD.MM.YYYY (day-month-year) without the "दि." prefix — for compact date spans. */
fun diffDmy(ms: Long?): String = ms?.let { PayFixation.formatDateMr(it).removePrefix("दि. ") } ?: ""

/**
 * One month of a देय/प्राप्त difference statement — the actual date span in DD.MM.YYYY and the
 * full breakdown: देय (basic/DA/HRA/total), प्राप्त (basic/DA/HRA/total), फरक (basic/DA/HRA/total)
 * and the 10% NPS deduction. Shared across the fixation / CAS tools.
 */
@Composable
fun DiffMonthDetailCard(r: PayArrears.DiffRow, showNps: Boolean = true) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                "${diffDmy(r.startMillis)} ते ${diffDmy(r.endMillis)}  (${r.days} दिवस)",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            DiffDetailLine("देय", r.dueBasic, r.dueDa, r.dueHra, r.dueTotal)
            DiffDetailLine("प्राप्त", r.drawnBasic, r.drawnDa, r.drawnHra, r.drawnTotal)
            DiffDetailLine("फरक", r.diffBasic, r.diffDa, r.diffHra, r.diffTotal)
            if (showNps && r.nps > 0) {
                Text(
                    "वजा NPS (10%): − " + formatINR(r.nps),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun DiffDetailLine(label: String, basic: Long, da: Long, hra: Long, total: Long) {
    Text(
        "$label — मूळ ${formatINR(basic)} · DA ${formatINR(da)} · HRA ${formatINR(hra)} · " +
            "एकूण ${formatINR(total)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
        modifier = Modifier.padding(top = 1.dp),
    )
}

@Composable
fun SecondaryInfoCard(titleMr: String, rows: List<Pair<String, String>>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(titleMr,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            rows.forEach { (label, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                        modifier = Modifier.weight(1f))
                    Text(value, style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
