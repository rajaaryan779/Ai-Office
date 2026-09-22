package com.officerdiary.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Auto-save state — tracks whether form needs saving, is saving, etc.
 */
enum class FormSyncStatus {
    IDLE,           // नोंद सुरक्षित आहे
    UNSAVED,        // बदल झालेले, सेव न केलेले
    SAVING,         // आत क्लाउडला भेजत आहे
    SAVED,          // आत क्लाउडवर सेव झाले
    ERROR,          // त्रुटी
}

data class FormAutoSaveState(
    val status: FormSyncStatus = FormSyncStatus.IDLE,
    val lastSavedFormId: String? = null,
    val errorMessage: String? = null,
)

/**
 * Handle returned by [useFormAutoSave].
 *
 * - [markDirty] records a change and (re)starts the 5-second debounce.
 * - [saveNow] persists immediately, bypassing the debounce. Use this for an explicit
 *   "Save" button: the debounce job is tied to the screen's composition scope, so
 *   navigating away cancels a pending auto-save and the user's latest edits would be
 *   lost if the button only navigated.
 */
data class FormAutoSaveHandle(
    val markDirty: (Map<String, Any?>) -> Unit,
    val saveNow: (Map<String, Any?>, onDone: (Boolean) -> Unit) -> Unit,
)

/**
 * Loads a saved form once and hands its data to [onLoaded] so a tool screen can restore
 * its inputs. Does nothing when [formId] is null (the normal "opened fresh" case).
 *
 * Pair this with `useFormAutoSave(initialFormId = formId)` so that editing a restored form
 * keeps updating the same document instead of creating a duplicate.
 *
 * ```
 * useFormRestore(formId) { data ->
 *     basicStr = data["basic"] as? String ?: ""
 * }
 * ```
 */
@Composable
fun useFormRestore(formId: String?, onLoaded: (Map<String, Any?>) -> Unit) {
    LaunchedEffect(formId) {
        if (formId.isNullOrBlank()) return@LaunchedEffect
        when (val result = FormRepository.loadForm(formId)) {
            is FormSaveResult.Success -> onLoaded(result.form.data)
            is FormSaveResult.Failure -> Unit // screen stays blank; nothing to restore
        }
    }
}

/** Reads a string field from restored form data, tolerating a missing or non-string value. */
fun Map<String, Any?>.str(key: String, fallback: String = ""): String =
    (this[key] as? String) ?: fallback

/** Reads a boolean field from restored form data. */
fun Map<String, Any?>.bool(key: String, fallback: Boolean = false): Boolean =
    (this[key] as? Boolean) ?: fallback

/** Reads an int field. Firestore returns whole numbers as Long, so accept both. */
fun Map<String, Any?>.int(key: String, fallback: Int = 0): Int = when (val v = this[key]) {
    is Int -> v
    is Long -> v.toInt()
    is Double -> v.toInt()
    is String -> v.toIntOrNull() ?: fallback
    else -> fallback
}

/** Reads a millis timestamp that was stored as a string (the convention in these forms). */
fun Map<String, Any?>.millis(key: String): Long? =
    (this[key] as? String)?.takeIf { it.isNotBlank() }?.toLongOrNull()
        ?: (this[key] as? Long)

/**
 * Auto-save hook — debounce form changes, sync to Firestore.
 *
 * [onSave] receives the form data and the id of the document this editing session already
 * created (null on the first save). Pass that id straight through to
 * `FormRepository.saveForm(existingId = ...)` so a session keeps updating one document
 * instead of creating a new one on every debounce tick.
 *
 * Usage:
 * ```
 * val (autoSaveState, autoSave) = useFormAutoSave(
 *     formType = "PayFixation",
 *     onSave = { data, existingId ->
 *         FormRepository.saveForm(..., data = data, existingId = existingId)
 *     }
 * )
 *
 * // In UI: record every input change so it lands in the next auto-save
 * TextField(value = value, onValueChange = { v ->
 *     value = v
 *     autoSave.markDirty(buildFormData())
 * })
 *
 * // Explicit Save button: flush immediately, then navigate in the callback
 * autoSave.saveNow(buildFormData()) { ok -> if (ok) navController.navigate("savedforms") }
 * ```
 */
@Composable
fun useFormAutoSave(
    formType: String,
    initialFormId: String? = null,
    onSave: suspend (data: Map<String, Any?>, existingId: String?) -> FormSaveResult,
): Pair<FormAutoSaveState, FormAutoSaveHandle> {
    val scope = rememberCoroutineScope()
    var autoSaveState by remember { mutableStateOf(FormAutoSaveState(lastSavedFormId = initialFormId)) }
    var pendingData by remember { mutableStateOf<Map<String, Any?>?>(null) }
    var debounceJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    /*
     * dirtyTick — प्रत्येक बदलाला वाढणारा आकडा.
     *
     * पूर्वी खालचा LaunchedEffect फक्त pendingData वर अवलंबून होता. buildFormData()
     * प्रत्येक वेळी नवा Map देतो, पण Compose त्याची तुलना equals() ने करते. वापरकर्त्याने
     * "५" टाइप करून लगेच पुसले, तर Map पूर्वीसारखाच होतो — त्यामुळे effect पुन्हा चालत
     * नसे, आणि markDirty ने रद्द केलेला debounceJob कधीच सुरू होत नसे. परिणामी उरलेल्या
     * संपूर्ण सत्रात आपोआप सेव्ह होणे बंद पडत असे आणि स्थिती "बदल झाले" वरच अडकत असे.
     * आता प्रत्येक बदलाला हा आकडा वाढतो, त्यामुळे effect नक्की पुन्हा चालतो.
     */
    var dirtyTick by remember { mutableStateOf(0) }

    val markDirty = { data: Map<String, Any?> ->
        pendingData = data
        autoSaveState = autoSaveState.copy(status = FormSyncStatus.UNSAVED)
        debounceJob?.cancel()
        dirtyTick++
        Unit
    }

    /**
     * Runs the save and folds the result into [autoSaveState]. Shared by the debounced
     * path and the immediate [saveNow] path so both report status identically.
     */
    suspend fun persist(data: Map<String, Any?>): Boolean {
        autoSaveState = autoSaveState.copy(status = FormSyncStatus.SAVING)
        // Reuse this session's document id so repeated saves update one row.
        return when (val result = onSave(data, autoSaveState.lastSavedFormId)) {
            is FormSaveResult.Success -> {
                autoSaveState = autoSaveState.copy(
                    status = FormSyncStatus.SAVED,
                    lastSavedFormId = result.form.id,
                    errorMessage = null,
                )
                pendingData = null
                true
            }
            is FormSaveResult.Failure -> {
                autoSaveState = autoSaveState.copy(
                    status = FormSyncStatus.ERROR,
                    errorMessage = result.error,
                )
                false
            }
        }
    }

    /*
     * स्पष्ट "सेव करा" — लगेच लिहिते.
     *
     * इथली जुनी टीप "composition scope वापरलेला नाही" असे सांगत होती, पण कोड नेमके
     * तेच करत होता. onDone मध्ये वापरकर्ता दुसऱ्या पडद्यावर गेल्यास composition
     * संपते आणि लेखन अर्धवट रद्द होऊ शकत होते. म्हणून आता खरोखरच स्वतंत्र
     * (application-scoped) coroutine वापरला आहे; onDone मात्र मुख्य धाग्यावर.
     */
    val saveNow = { data: Map<String, Any?>, onDone: (Boolean) -> Unit ->
        debounceJob?.cancel()
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob()).launch {
            val ok = persist(data)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { onDone(ok) }
        }
        Unit
    }

    LaunchedEffect(dirtyTick) {
        if (pendingData == null) return@LaunchedEffect
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(5000)  // 5 seconds of inactivity → auto-save
            val data = pendingData ?: return@launch
            if (persist(data)) {
                delay(2000)  // Show "Saved" for 2 seconds
                autoSaveState = autoSaveState.copy(status = FormSyncStatus.IDLE)
            }
        }
    }

    return Pair(autoSaveState, FormAutoSaveHandle(markDirty = markDirty, saveNow = saveNow))
}
