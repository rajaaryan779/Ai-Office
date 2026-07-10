package com.officerdiary.help

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

sealed class HelpResult<out T> {
    data class Success<T>(val value: T) : HelpResult<T>()
    data class Failure(val messageMr: String) : HelpResult<Nothing>()
}

object HelpRepository {

    private const val COLLECTION = "help_requests"

    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    private fun docToRequest(doc: com.google.firebase.firestore.DocumentSnapshot): HelpRequest {
        val statusStr = doc.getString("status") ?: HelpStatus.OPEN.name
        val contactStr = doc.getString("contact_method") ?: ContactMethod.WHATSAPP.name
        return HelpRequest(
            id = doc.id,
            requesterUid = doc.getString("requester_uid").orEmpty(),
            requesterName = doc.getString("requester_name").orEmpty(),
            requesterDeptId = doc.getString("requester_dept_id").orEmpty(),
            topic = doc.getString("topic").orEmpty(),
            description = doc.getString("description").orEmpty(),
            contactMethod = runCatching { ContactMethod.valueOf(contactStr) }
                .getOrDefault(ContactMethod.WHATSAPP),
            contactValue = doc.getString("contact_value").orEmpty(),
            createdAt = doc.getLong("created_at") ?: System.currentTimeMillis(),
            status = runCatching { HelpStatus.valueOf(statusStr) }
                .getOrDefault(HelpStatus.OPEN),
            helperUid = doc.getString("helper_uid").orEmpty(),
            helperName = doc.getString("helper_name").orEmpty(),
            helperResponse = doc.getString("helper_response").orEmpty(),
        )
    }

    fun openRequestsFlow(): Flow<List<HelpRequest>> = callbackFlow {
        // No orderBy — sort client-side to avoid needing a composite index.
        val reg = db.collection(COLLECTION)
            .whereEqualTo("status", HelpStatus.OPEN.name)
            .limit(200)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    android.util.Log.w("HelpRepo", "openRequestsFlow error: ${err.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val items = (snap?.documents?.map { docToRequest(it) } ?: emptyList())
                    .sortedByDescending { it.createdAt }
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    fun myRequestsFlow(): Flow<List<HelpRequest>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection(COLLECTION)
            .whereEqualTo("requester_uid", uid)
            .limit(200)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    android.util.Log.w("HelpRepo", "myRequestsFlow error: ${err.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val items = (snap?.documents?.map { docToRequest(it) } ?: emptyList())
                    .sortedByDescending { it.createdAt }
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    suspend fun postRequest(
        requesterName: String,
        requesterDeptId: String,
        topic: String,
        description: String,
        contactMethod: ContactMethod,
        contactValue: String,
    ): HelpResult<String> {
        val user = auth.currentUser
            ?: return HelpResult.Failure("कृपया प्रथम लॉगिन करा.")
        val data = hashMapOf(
            "requester_uid" to user.uid,
            "requester_name" to requesterName,
            "requester_dept_id" to requesterDeptId,
            "topic" to topic.trim(),
            "description" to description.trim(),
            "contact_method" to contactMethod.name,
            "contact_value" to contactValue.trim(),
            "created_at" to System.currentTimeMillis(),
            "status" to HelpStatus.OPEN.name,
        )
        return try {
            val ref = db.collection(COLLECTION).add(data).await()
            HelpResult.Success(ref.id)
        } catch (t: Throwable) {
            HelpResult.Failure(mapErr(t))
        }
    }

    suspend fun acceptRequest(
        requestId: String,
        helperName: String,
        response: String,
    ): HelpResult<Unit> {
        val user = auth.currentUser
            ?: return HelpResult.Failure("कृपया प्रथम लॉगिन करा.")
        return try {
            db.collection(COLLECTION).document(requestId).update(
                mapOf(
                    "helper_uid" to user.uid,
                    "helper_name" to helperName,
                    "helper_response" to response.trim(),
                    "status" to HelpStatus.IN_PROGRESS.name,
                )
            ).await()
            HelpResult.Success(Unit)
        } catch (t: Throwable) {
            HelpResult.Failure(mapErr(t))
        }
    }

    suspend fun markResolved(requestId: String): HelpResult<Unit> = try {
        db.collection(COLLECTION).document(requestId)
            .update("status", HelpStatus.RESOLVED.name).await()
        HelpResult.Success(Unit)
    } catch (t: Throwable) {
        HelpResult.Failure(mapErr(t))
    }

    suspend fun deleteRequest(requestId: String): HelpResult<Unit> = try {
        db.collection(COLLECTION).document(requestId).delete().await()
        HelpResult.Success(Unit)
    } catch (t: Throwable) {
        HelpResult.Failure(mapErr(t))
    }

    private fun mapErr(t: Throwable): String {
        val msg = t.message.orEmpty()
        return when {
            msg.contains("PERMISSION_DENIED", true) ||
                msg.contains("Missing or insufficient permissions", true) ->
                "Firestore नियम परवानगी देत नाहीत. कृपया Firebase Console मध्ये Firestore Database सक्षम करा (Build → Firestore Database → Create database)."
            msg.contains("UNAVAILABLE", true) || msg.contains("network", true) ->
                "इंटरनेट कनेक्शन तपासा."
            msg.contains("NOT_FOUND", true) || msg.contains("Could not reach Cloud Firestore", true) ->
                "Firestore Database उपलब्ध नाही. Firebase Console मध्ये Build → Firestore Database → Create database वर जा."
            else -> "त्रुटी: ${msg.take(160)}"
        }
    }
}
