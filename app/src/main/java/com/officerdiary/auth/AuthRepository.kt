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

/** खाते हटवण्याचा निकाल — यशस्वी झाल्यास वापरकर्ता अस्तित्वात नसतो. */
sealed class DeleteAccountResult {
    data object Success : DeleteAccountResult()
    data class Failure(val messageMr: String) : DeleteAccountResult()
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

    /**
     * Signs in with a Google ID token obtained from Credential Manager.
     * The token is minted by Google Play services, so no password is involved.
     */
    suspend fun signInWithGoogle(idToken: String): AuthResult = try {
        val cred = com.google.firebase.auth.GoogleAuthProvider.getCredential(idToken, null)
        val u = auth.signInWithCredential(cred).await().user
        if (u != null) AuthResult.Success(u)
        else AuthResult.Failure("Google लॉगिन अयशस्वी झाले. कृपया पुन्हा प्रयत्न करा.")
    } catch (t: Throwable) {
        AuthResult.Failure(mapErrorToMarathi(t))
    }

    /**
     * Confirms a phone sign-in once the user types the SMS code.
     * [verificationId] comes from the OTP request started on the login screen.
     */
    suspend fun signInWithPhoneCode(verificationId: String, smsCode: String): AuthResult = try {
        val cred = com.google.firebase.auth.PhoneAuthProvider.getCredential(
            verificationId, smsCode.trim(),
        )
        val u = auth.signInWithCredential(cred).await().user
        if (u != null) AuthResult.Success(u)
        else AuthResult.Failure("OTP पडताळणी अयशस्वी झाली.")
    } catch (t: Throwable) {
        AuthResult.Failure(mapErrorToMarathi(t))
    }

    /** True when the signed-in user has no password — i.e. they used Google or Phone. */
    val isPasswordlessUser: Boolean
        get() = currentUser?.providerData?.none { it.providerId == "password" } ?: false

    fun signOut() { auth.signOut() }

    /**
     * खाते व सर्व संबंधित माहिती कायमची हटवते.
     *
     * Google Play च्या "account deletion" धोरणानुसार अ‍ॅपमध्येच खाते हटवण्याचा मार्ग
     * असणे बंधनकारक आहे. क्रम महत्त्वाचा आहे — आधी Firestore मधील माहिती, नंतर खाते;
     * कारण खाते हटवल्यावर `uid` गमावला जातो व त्यानंतर माहिती हटवता येत नाही.
     *
     * अलीकडेच लॉगिन केलेले नसल्यास Firebase `RECENT_LOGIN_REQUIRED` देते — अशा वेळी
     * वापरकर्त्याला पुन्हा लॉगिन करण्यास सांगितले जाते.
     */
    suspend fun deleteAccount(): DeleteAccountResult {
        val user = auth.currentUser
            ?: return DeleteAccountResult.Failure("लॉगिन केलेले नाही.")
        val uid = user.uid
        return try {
            // 1. जतन केलेली सर्व विवरणपत्रे (users/{uid}/forms/*)
            val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
            val forms = db.collection("users/$uid/forms").get().await()
            for (doc in forms.documents) {
                runCatching { doc.reference.delete().await() }
            }
            // 2. Firebase Storage मधील अपलोड केलेल्या संचिका.
            //    या न हटवल्यास खाते हटवूनही वापरकर्त्याची माहिती सर्व्हरवर राहते —
            //    हे Google च्या माहिती-हटवण्याच्या धोरणाचे उल्लंघन ठरते.
            runCatching {
                val storage = com.google.firebase.storage.FirebaseStorage.getInstance()
                val folder = storage.reference.child("users/$uid/forms")
                val listing = folder.listAll().await()
                for (item in listing.items) {
                    runCatching { item.delete().await() }
                }
            }

            // 3. या वापरकर्त्याने टाकलेल्या मदत विनंत्या
            runCatching {
                val reqs = db.collection("help_requests")
                    .whereEqualTo("requester_uid", uid).get().await()
                for (doc in reqs.documents) {
                    runCatching { doc.reference.delete().await() }
                }
            }

            // 4. वापरकर्त्याचे प्रोफाइल दस्तऐवज
            runCatching { db.collection("users").document(uid).delete().await() }
            // 5. Firebase Authentication खाते
            user.delete().await()
            DeleteAccountResult.Success
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (msg.contains("RECENT_LOGIN", ignoreCase = true) ||
                msg.contains("recent authentication", ignoreCase = true)
            ) {
                DeleteAccountResult.Failure(
                    "सुरक्षिततेसाठी पुन्हा लॉगिन करा आणि नंतर खाते हटवा."
                )
            } else {
                DeleteAccountResult.Failure("खाते हटवता आले नाही. कृपया पुन्हा प्रयत्न करा.")
            }
        }
    }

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
            // ── Phone / OTP ──
            msg.contains("INVALID_CODE", ignoreCase = true) ||
                msg.contains("invalid verification code", ignoreCase = true) ->
                "OTP चुकीचा आहे. कृपया पुन्हा तपासा."
            msg.contains("SESSION_EXPIRED", ignoreCase = true) ||
                msg.contains("code has expired", ignoreCase = true) ->
                "OTP ची मुदत संपली. नवीन OTP मागवा."
            msg.contains("INVALID_PHONE_NUMBER", ignoreCase = true) ||
                msg.contains("TOO_SHORT", ignoreCase = true) ->
                "मोबाइल क्रमांक चुकीचा आहे."
            msg.contains("QUOTA_EXCEEDED", ignoreCase = true) ||
                msg.contains("TOO_MANY_REQUESTS", ignoreCase = true) ->
                "बरेच प्रयत्न झाले. काही वेळाने पुन्हा प्रयत्न करा."
            // ── Google ──
            msg.contains("ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL", ignoreCase = true) ->
                "हा ईमेल दुसऱ्या पद्धतीने आधीच नोंदणीकृत आहे. त्याच पद्धतीने लॉगिन करा."
            else -> "त्रुटी: $msg"
        }
    }
}
