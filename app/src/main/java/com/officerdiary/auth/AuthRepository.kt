package com.officerdiary.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

sealed class AuthResult {
    data class Success(val user: FirebaseUser) : AuthResult()
    data class Failure(val messageMr: String) : AuthResult()
}

object AuthRepository {

    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    val currentUser: FirebaseUser? get() = auth.currentUser

    fun userFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun signIn(email: String, password: String): AuthResult = try {
        val res = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val u = res.user
        if (u != null) AuthResult.Success(u)
        else AuthResult.Failure("लॉगिन अयशस्वी झाले. कृपया पुन्हा प्रयत्न करा.")
    } catch (t: Throwable) {
        AuthResult.Failure(mapErrorToMarathi(t))
    }

    suspend fun signUp(email: String, password: String, displayName: String): AuthResult = try {
        val res = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val u = res.user
        if (u != null) {
            if (displayName.isNotBlank()) {
                val req = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                    .setDisplayName(displayName.trim()).build()
                u.updateProfile(req).await()
            }
            AuthResult.Success(u)
        } else {
            AuthResult.Failure("नोंदणी अयशस्वी झाली. कृपया पुन्हा प्रयत्न करा.")
        }
    } catch (t: Throwable) {
        AuthResult.Failure(mapErrorToMarathi(t))
    }

    fun signOut() { auth.signOut() }

    /** Returns null on success, or a Marathi error message on failure. */
    suspend fun sendPasswordReset(email: String): String? = try {
        auth.sendPasswordResetEmail(email.trim()).await()
        null
    } catch (t: Throwable) {
        mapErrorToMarathi(t)
    }

    private fun mapErrorToMarathi(t: Throwable): String {
        val msg = t.message.orEmpty()
        return when {
            msg.contains("badly formatted", ignoreCase = true) ||
                msg.contains("INVALID_EMAIL", ignoreCase = true) ->
                "ईमेल पत्ता चुकीचा आहे."
            msg.contains("password is invalid", ignoreCase = true) ||
                msg.contains("INVALID_PASSWORD", ignoreCase = true) ||
                msg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ->
                "ईमेल किंवा पासवर्ड चुकीचा आहे."
            msg.contains("user record corresponding", ignoreCase = true) ||
                msg.contains("USER_NOT_FOUND", ignoreCase = true) ->
                "हा ईमेल अद्याप नोंदणीकृत नाही. कृपया प्रथम नोंदणी करा."
            msg.contains("email address is already in use", ignoreCase = true) ||
                msg.contains("EMAIL_EXISTS", ignoreCase = true) ->
                "हा ईमेल आधीच नोंदणीकृत आहे. कृपया लॉगिन करा."
            msg.contains("weak password", ignoreCase = true) ||
                msg.contains("WEAK_PASSWORD", ignoreCase = true) ->
                "पासवर्ड किमान ६ अक्षरांचा हवा."
            msg.contains("network", ignoreCase = true) ->
                "इंटरनेट कनेक्शन तपासा."
            msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ||
                msg.contains("ADMIN_ONLY_OPERATION", ignoreCase = true) ->
                "Firebase Console मध्ये Email/Password सक्षम करा.\n(Authentication → Sign-in method → Email/Password → Enable → Save)"
            else -> "त्रुटी: $msg"
        }
    }
}
