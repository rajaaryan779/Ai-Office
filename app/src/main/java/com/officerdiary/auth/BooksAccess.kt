package com.officerdiary.auth

import com.officerdiary.BuildConfig

/**
 * डिजिटल पुस्तके — प्रवेश नियंत्रण.
 *
 * पुस्तके फक्त एका खात्यासाठी उघडतात: local.properties मधील BOOKS_OWNER_EMAIL.
 * तो ईमेल repo मध्ये नसतो (repo सार्वजनिक आहे). तो रिकामा असल्यास पुस्तके सर्वांसाठी बंद.
 *
 * ईमेल पडताळलेला (verified) असणे आवश्यक — नाहीतर कोणीही तोच ईमेल टाकून
 * ईमेल/पासवर्डने खाते बनवून आत येऊ शकेल. Google ने लॉगिन केलेले Gmail खाते
 * आपोआप verified असते.
 *
 * मर्यादा: पुस्तके APK च्या assets मध्ये आहेत, त्यामुळे हे अ‍ॅपमधील कुलूप आहे.
 * APK उघडून (unzip) HTML फाइल्स वाचता येतात. पूर्ण संरक्षणासाठी पुस्तके
 * Firebase Storage मध्ये हलवून storage.rules ने बंद करावी लागतील.
 */
object BooksAccess {

    /** शुद्ध तर्क — Firebase शिवाय चाचणी करता येतो. */
    fun isAllowed(email: String?, emailVerified: Boolean, ownerEmail: String): Boolean {
        val owner = ownerEmail.trim().lowercase()
        if (owner.isEmpty()) return false
        if (!emailVerified) return false
        val e = email?.trim()?.lowercase().orEmpty()
        return e.isNotEmpty() && e == owner
    }

    fun ownerEmail(): String = deobf(BuildConfig.BOOKS_OWNER_EMAIL)

    fun canReadBooks(): Boolean {
        val u = AuthRepository.currentUser ?: return false
        return isAllowed(u.email, u.isEmailVerified, ownerEmail())
    }

    internal fun deobf(hex: String): String {
        if (hex.isBlank()) return ""
        return try {
            val out = ByteArray(hex.length / 2)
            for (i in out.indices) {
                out[i] = ((hex.substring(i * 2, i * 2 + 2).toInt(16)) xor 0x5A).toByte()
            }
            String(out, Charsets.UTF_8)
        } catch (_: Throwable) { "" }
    }
}
