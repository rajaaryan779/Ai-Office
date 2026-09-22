package com.officerdiary.auth

import android.app.Activity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.tasks.await

/** What the OTP request produced. */
sealed class PhoneAuthEvent {
    /** SMS sent — hold [verificationId] and ask the user for the code. */
    data class CodeSent(val verificationId: String) : PhoneAuthEvent()
    /** Play services read the SMS itself; sign in with this credential directly. */
    data class AutoVerified(val credential: PhoneAuthCredential) : PhoneAuthEvent()
    data class Failure(val messageMr: String) : PhoneAuthEvent()
}

/**
 * Sends an OTP for phone sign-in.
 *
 * Firebase requires an [Activity] here (it may show a reCAPTCHA / Play Integrity check),
 * so this cannot be driven from an application context.
 */
object PhoneAuthHelper {

    /** Timeout for auto-retrieval of the SMS code, in seconds. */
    private const val TIMEOUT_SECONDS = 60L

    /**
     * @param phoneE164 number in E.164 form, e.g. "+919876543210".
     * @param onEvent called on the main thread with the outcome.
     */
    fun requestOtp(
        activity: Activity,
        phoneE164: String,
        onEvent: (PhoneAuthEvent) -> Unit,
    ) {
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                onEvent(PhoneAuthEvent.AutoVerified(credential))
            }

            override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                val msg = e.message.orEmpty()
                onEvent(
                    PhoneAuthEvent.Failure(
                        when {
                            msg.contains("INVALID_PHONE_NUMBER", true) ||
                                msg.contains("TOO_SHORT", true) ->
                                "मोबाइल क्रमांक चुकीचा आहे."
                            msg.contains("QUOTA_EXCEEDED", true) ||
                                msg.contains("TOO_MANY_REQUESTS", true) ->
                                "बरेच प्रयत्न झाले. काही वेळाने पुन्हा प्रयत्न करा."
                            msg.contains("BILLING_NOT_ENABLED", true) ->
                                "Phone लॉगिनसाठी Firebase प्रकल्पात बिलिंग सक्षम करावे लागते."
                            // App-verification failed: Play Integrity is not configured, so
                            // Firebase fell back to a browser reCAPTCHA that the device's
                            // browser could not complete.
                            msg.contains("APP_NOT_VERIFIED", true) ||
                                msg.contains("missing initial state", true) ||
                                msg.contains("sessionStorage", true) ||
                                msg.contains("reCAPTCHA", true) ||
                                msg.contains("Integrity", true) ->
                                "या उपकरणावर Phone पडताळणी पूर्ण होऊ शकली नाही. " +
                                    "कृपया Google किंवा ईमेल-पासवर्डने लॉगिन करा."
                            msg.contains("network", true) ->
                                "इंटरनेट कनेक्शन तपासा."
                            else -> "OTP पाठवता आला नाही: $msg"
                        }
                    )
                )
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken,
            ) {
                onEvent(PhoneAuthEvent.CodeSent(verificationId))
            }
        }

        val options = PhoneAuthOptions.newBuilder(FirebaseAuth.getInstance())
            .setPhoneNumber(phoneE164)
            .setTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .build()

        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    /** Signs in with a credential handed over by [PhoneAuthEvent.AutoVerified]. */
    suspend fun signInWithAutoVerified(credential: PhoneAuthCredential): AuthResult = try {
        val u = FirebaseAuth.getInstance().signInWithCredential(credential).await().user
        if (u != null) AuthResult.Success(u)
        else AuthResult.Failure("लॉगिन अयशस्वी झाले.")
    } catch (t: Throwable) {
        AuthResult.Failure("त्रुटी: ${t.message}")
    }
}
