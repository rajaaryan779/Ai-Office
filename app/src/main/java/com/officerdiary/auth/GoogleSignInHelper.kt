package com.officerdiary.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.officerdiary.R

/** Outcome of the Google account chooser, before Firebase is involved. */
sealed class GoogleTokenResult {
    data class Success(val idToken: String) : GoogleTokenResult()
    /** User dismissed the sheet — not an error, so the UI should stay quiet. */
    data object Cancelled : GoogleTokenResult()
    data class Failure(val messageMr: String) : GoogleTokenResult()
}

/**
 * Fetches a Google ID token using Credential Manager, the current replacement for the
 * deprecated GoogleSignInClient / startActivityForResult flow.
 *
 * The web client id comes from `google-services.json` via the Google Services plugin, so
 * it is never hardcoded here and stays correct if the Firebase project changes.
 */
object GoogleSignInHelper {

    suspend fun getIdToken(context: Context): GoogleTokenResult {
        return try {
            // filterByAuthorizedAccounts = false so a first-time user still sees the
            // chooser instead of an empty "no credentials" result.
            val option = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(context.getString(R.string.default_web_client_id))
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()

            val response = CredentialManager.create(context)
                .getCredential(context, request)

            val cred = response.credential
            if (cred is CustomCredential &&
                cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                GoogleTokenResult.Success(token)
            } else {
                GoogleTokenResult.Failure("Google खाते मिळाले नाही. कृपया पुन्हा प्रयत्न करा.")
            }
        } catch (e: GetCredentialCancellationException) {
            GoogleTokenResult.Cancelled
        } catch (e: NoCredentialException) {
            GoogleTokenResult.Failure(
                "या उपकरणावर कोणतेही Google खाते आढळले नाही. " +
                    "कृपया Settings मध्ये Google खाते जोडा."
            )
        } catch (e: GetCredentialException) {
            GoogleTokenResult.Failure("Google लॉगिन अयशस्वी: ${e.message ?: "अज्ञात त्रुटी"}")
        } catch (t: Throwable) {
            GoogleTokenResult.Failure("Google लॉगिन अयशस्वी: ${t.message ?: "अज्ञात त्रुटी"}")
        }
    }
}
