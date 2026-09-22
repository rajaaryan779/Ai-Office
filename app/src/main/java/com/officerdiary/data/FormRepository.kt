package com.officerdiary.data

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * सेव केलेली नोंद (saved form) — प्रत्येक टूलमधील सर्व इनपुट क्लाउडमध्ये.
 *
 * @param id unique ID (formType_timestamp)
 * @param formType tool name (e.g. "PayFixation", "PensionGenerator")
 * @param title user-visible name (e.g. "July 2026 Pay Fixation")
 * @param data the form's entire state as a map
 * @param createdAt when first saved
 * @param updatedAt last modified time
 */
data class SavedForm(
    val id: String = "",
    val formType: String = "",
    val title: String = "",
    val data: Map<String, Any?> = emptyMap(),
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

sealed class FormSaveResult {
    data class Success(val form: SavedForm) : FormSaveResult()
    data class Failure(val error: String) : FormSaveResult()
}

/**
 * Form persistence — auto-save to Firestore + manual export.
 *
 * Each user's forms live at `/users/{uid}/forms/{formId}`.
 * Auto-save debounces: 5 seconds of inactivity → save to cloud.
 */
object FormRepository {

    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    private fun getUserFormCollection(): String {
        val uid = auth.currentUser?.uid ?: return ""
        return "users/$uid/forms"
    }

    /**
     * सेव केलेली नोंद याद्या (read user's saved forms).
     */
    fun savedFormsFlow(formType: String? = null): Flow<List<SavedForm>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }

        val query = db.collection("users/$uid/forms")
            .limit(500)
            .let { q ->
                if (formType != null) q.whereEqualTo("formType", formType) else q
            }

        val listener = query.addSnapshotListener { snap, err ->
            if (err != null) {
                android.util.Log.w("FormRepo", "savedFormsFlow error: ${err.message}")
                trySend(emptyList())
                return@addSnapshotListener
            }
            val forms = snap?.documents?.mapNotNull { doc ->
                val data = doc.toObject(SavedForm::class.java)?.copy(id = doc.id)
                data
            }?.sortedByDescending { it.updatedAt } ?: emptyList()
            trySend(forms)
        }
        awaitClose { listener.remove() }
    }

    /**
     * एक नोंद लोड करा (load a single saved form).
     */
    suspend fun loadForm(formId: String): FormSaveResult = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
            ?: return@withContext FormSaveResult.Failure("लॉगिन करा.")
        return@withContext try {
            val doc = db.collection("users/$uid/forms").document(formId).get().await()
            if (doc.exists()) {
                val form = doc.toObject(SavedForm::class.java)?.copy(id = doc.id)
                    ?: return@withContext FormSaveResult.Failure("नोंद वाचता आली नाही.")
                FormSaveResult.Success(form)
            } else {
                FormSaveResult.Failure("नोंद सापडली नाही.")
            }
        } catch (t: Throwable) {
            FormSaveResult.Failure("त्रुटी: ${t.message}")
        }
    }

    /**
     * नोंद सेव करा (auto-save or manual save).
     *
     * @param formType tool name
     * @param title user-visible name (e.g., "Pay Fixation — July 2026")
     * @param data the entire form state
     * @param existingId if provided, update that form; else create new
     */
    suspend fun saveForm(
        formType: String,
        title: String,
        data: Map<String, Any?>,
        existingId: String? = null,
    ): FormSaveResult = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
            ?: return@withContext FormSaveResult.Failure("लॉगिन करा.")

        val now = System.currentTimeMillis()
        val formId = existingId ?: "${formType}_${now}"

        return@withContext try {
            val docRef = db.collection("users/$uid/forms").document(formId)

            // set() replaces the whole document, so an update has to carry the original
            // createdAt forward — otherwise every save reset it (previously to 0).
            val createdAt = if (existingId == null) {
                now
            } else {
                docRef.get().await().getLong("createdAt") ?: now
            }

            val form = SavedForm(
                id = formId,
                formType = formType,
                title = title,
                data = data,
                createdAt = createdAt,
                updatedAt = now,
            )

            docRef.set(form).await()
            FormSaveResult.Success(form)
        } catch (t: Throwable) {
            FormSaveResult.Failure("सेव करता आली नाही: ${t.message}")
        }
    }

    /**
     * नोंद हटवा (delete a saved form).
     */
    suspend fun deleteForm(formId: String): Boolean = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid ?: return@withContext false
        return@withContext try {
            db.collection("users/$uid/forms").document(formId).delete().await()
            true
        } catch (t: Throwable) {
            android.util.Log.w("FormRepo", "deleteForm error: ${t.message}")
            false
        }
    }

    /**
     * नोंद नाव बदला (rename a saved form).
     */
    suspend fun renameForm(formId: String, newTitle: String): Boolean =
        withContext(Dispatchers.IO) {
            val uid = auth.currentUser?.uid ?: return@withContext false
            return@withContext try {
                db.collection("users/$uid/forms").document(formId)
                    .update("title", newTitle, "updatedAt", System.currentTimeMillis())
                    .await()
                true
            } catch (t: Throwable) {
                false
            }
        }

    /**
     * Firestore सेव समर्थन करते का हे तपास (check auth status).
     */
    fun isSignedIn(): Boolean = auth.currentUser != null
}
