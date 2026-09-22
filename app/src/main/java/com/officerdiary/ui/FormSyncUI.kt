package com.officerdiary.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.officerdiary.data.FormAutoSaveState
import com.officerdiary.data.FormSyncStatus

/**
 * Auto-save status indicator — shows सुरक्षित / बदल झाले / त्रुटी / आत सेव होत आहे.
 *
 * Usage:
 * ```
 * FormSyncStatusIndicator(autoSaveState)
 * ```
 */
@Composable
fun FormSyncStatusIndicator(state: FormAutoSaveState) {
    Row(modifier = Modifier.padding(8.dp)) {
        when (state.status) {
            FormSyncStatus.IDLE -> {
                Icon(Icons.Filled.Check, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 4.dp))
                Text("सुरक्षित", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary)
            }

            FormSyncStatus.UNSAVED -> {
                Icon(Icons.Filled.CloudOff, contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(end = 4.dp))
                Text("बदल झाले", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error)
            }

            FormSyncStatus.SAVING -> {
                CircularProgressIndicator(modifier = Modifier.padding(end = 4.dp),
                    strokeWidth = 2.dp)
                Text("आत सेव होत आहे...", style = MaterialTheme.typography.labelSmall)
            }

            FormSyncStatus.SAVED -> {
                // Theme token, not a literal: a hardcoded dark green here was invisible
                // against the dark-mode surface on every screen using this indicator.
                Icon(Icons.Filled.Cloud, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 4.dp))
                Text("क्लाउडवर सेव झाले", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary)
            }

            FormSyncStatus.ERROR -> {
                Icon(Icons.Filled.CloudOff, contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(end = 4.dp))
                /*
                 * पूर्वी इथे Firebase चा कच्चा इंग्रजी संदेश जसाच्या तसा दिसत असे
                 * (उदा. "PERMISSION_DENIED: Missing or insufficient permissions") —
                 * संपूर्ण मराठी ॲपमध्ये, अशा वापरकर्त्यांसमोर ज्यांना त्याचा अर्थ
                 * लागत नाही. आता ओळखीच्या चुका मराठीत सांगितल्या जातात.
                 */
                Text(marathiSyncError(state.errorMessage),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/**
 * Save + Export button row.
 *
 * [onSave] must actually persist the form (call `autoSave.saveNow(...)`) and only then
 * navigate. Wiring it straight to `navController.navigate` loses the user's last edits:
 * navigating cancels the pending debounced auto-save before it fires.
 *
 * Usage:
 * ```
 * FormSaveExportButtons(
 *     onSave = {
 *         autoSave.saveNow(buildFormData()) { navController.navigate("savedforms") }
 *     },
 *     onExport = { FormExporter.exportAsExcel(...) }
 * )
 * ```
 */
@Composable
fun FormSaveExportButtons(
    onSave: () -> Unit,
    onExport: () -> Unit,
    isSaving: Boolean = false,
) {
    Row(modifier = Modifier.padding(14.dp)) {
        OutlinedButton(
            onClick = onExport,
            modifier = Modifier.weight(1f),
            enabled = !isSaving,
        ) {
            Icon(Icons.Filled.FileDownload, contentDescription = null,
                modifier = Modifier.padding(end = 6.dp))
            Text("एक्सपोर्ट")
        }

        Spacer(Modifier.width(8.dp))

        Button(
            onClick = onSave,
            modifier = Modifier.weight(1f),
            enabled = !isSaving,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
            Icon(Icons.Filled.Save, contentDescription = null,
                modifier = Modifier.padding(end = 6.dp),
                tint = MaterialTheme.colorScheme.onPrimary)
            Text("सेव करा", color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

/** सेव्ह अपयशाचा कच्चा संदेश वापरकर्त्याला समजेल अशा मराठीत बदलते. */
private fun marathiSyncError(raw: String?): String {
    val m = raw.orEmpty()
    return when {
        m.isBlank() -> "सेव करता आले नाही."
        m.contains("PERMISSION_DENIED", true) ||
            m.contains("insufficient permissions", true) ->
            "सेव करण्याची परवानगी नाही. कृपया पुन्हा लॉगिन करा."
        m.contains("UNAVAILABLE", true) || m.contains("network", true) ||
            m.contains("offline", true) || m.contains("host", true) ->
            "इंटरनेट नाही — बदल अद्याप सेव झालेले नाहीत."
        m.contains("NOT_FOUND", true) -> "नोंद सापडली नाही."
        m.contains("UNAUTHENTICATED", true) -> "कृपया प्रथम लॉगिन करा."
        m.contains("QUOTA", true) || m.contains("RESOURCE_EXHAUSTED", true) ->
            "सध्या सेवा व्यस्त आहे. थोड्या वेळाने प्रयत्न करा."
        else -> "सेव करता आले नाही. कृपया पुन्हा प्रयत्न करा."
    }
}

/**
 * सेव्ह अपयशाची कायम दिसणारी सूचना.
 *
 * FormSyncStatusIndicator प्रत्येक गणकात LazyColumn मधील *पहिली* नोंद आहे.
 * आपोआप सेव्ह ५ सेकंदांनी होते — तोवर वापरकर्ता खाली सरकलेला असतो आणि
 * LazyColumn ती नोंद मोडून टाकते. म्हणजे अपयशाची सूचना अक्षरशः अस्तित्वात
 * नसते आणि वापरकर्त्याला वाटते की त्याचे वेतन/निवृत्तिवेतनाचे आकडे सेव झाले.
 *
 * हे यादीच्या *बाहेर* ठेवायचे असून फक्त त्रुटीच्या वेळीच दिसते.
 */
@Composable
fun FormSyncErrorBanner(state: FormAutoSaveState) {
    if (state.status != FormSyncStatus.ERROR) return
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.CloudOff, contentDescription = null,
                modifier = Modifier.padding(end = 8.dp))
            Text(marathiSyncError(state.errorMessage),
                style = MaterialTheme.typography.labelMedium)
        }
    }
}
