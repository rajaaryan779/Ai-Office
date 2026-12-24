package com.officerdiary.auth

import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.tasks.await

/**
 * डिजिटल पुस्तके — प्रवेश नियंत्रण.
 *
 * पुस्तके APK मध्ये नाहीत; ती Firebase Storage मध्ये books/ खाली आहेत आणि
 * storage.rules ती फक्त `books == true` हा custom claim असलेल्या, ईमेल
 * पडताळलेल्या खात्यालाच देतात. claim फक्त scripts/books_lock.py (Admin SDK)
 * देऊ शकते — अ‍ॅप किंवा वापरकर्ता तो स्वतः लावू शकत नाही.
 *
 * इथला तपास फक्त योग्य संदेश दाखवण्यासाठी आहे; खरे कुलूप सर्व्हरवर आहे.
 */
object BooksAccess {

    const val CLAIM = "books"

    /** शुद्ध तर्क — Firebase शिवाय चाचणी करता येतो. */
    fun isAllowed(claimValue: Any?, emailVerified: Boolean): Boolean =
        emailVerified && claimValue == true

    /**
     * ताजा ID token मागवतो (claim नुकताच दिला/काढला असेल तर तो लगेच दिसावा).
     * नेटवर्क नसल्यास जतन केलेला token वापरतो.
     */
    suspend fun check(user: FirebaseUser): Boolean {
        val claims = try {
            user.getIdToken(true).await().claims
        } catch (_: Throwable) {
            try { user.getIdToken(false).await().claims } catch (_: Throwable) { emptyMap() }
        }
        return isAllowed(claims[CLAIM], user.isEmailVerified)
    }
}
