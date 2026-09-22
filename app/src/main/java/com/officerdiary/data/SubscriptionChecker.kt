package com.officerdiary.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.Date

/**
 * Small reusable helper for gating a premium feature behind an active subscription,
 * without pulling in the full BillingRepository (which owns the Google Play Billing
 * connection). Reads the same Firestore fields BillingRepository writes on purchase:
 * users/{uid}.subscription_active / subscription_expires_at.
 *
 * Free tools should NOT call this — only screens/features that are Pro/Premium-only.
 */
object SubscriptionChecker {

    /**
     * Returns true if the current user has an active, non-expired subscription.
     * Returns false for logged-out users, missing profile docs, or on any read error
     * (fail closed for gating purposes, but never crashes the caller).
     */
    suspend fun hasActiveSubscription(): Boolean {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return false

        return try {
            val document = FirebaseFirestore.getInstance()
                .collection("users").document(userId)
                .get()
                .await()

            if (!document.exists()) return false

            val isActive = document.getBoolean("subscription_active") ?: false
            val expiryDate = document.getTimestamp("subscription_expires_at")?.toDate()
            val isExpired = expiryDate?.before(Date()) ?: true

            isActive && !isExpired
        } catch (e: Exception) {
            false
        }
    }
}
