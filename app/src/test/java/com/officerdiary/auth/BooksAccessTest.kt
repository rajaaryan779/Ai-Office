package com.officerdiary.auth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BooksAccessTest {

    private val owner = "owner@example.com"

    @Test fun ownerWithVerifiedEmailIsAllowed() {
        assertTrue(BooksAccess.isAllowed("owner@example.com", true, owner))
    }

    @Test fun caseAndSpacesAreIgnored() {
        assertTrue(BooksAccess.isAllowed("  Owner@Example.COM ", true, " OWNER@example.com"))
    }

    @Test fun unverifiedOwnerEmailIsLocked() {
        assertFalse(BooksAccess.isAllowed("owner@example.com", false, owner))
    }

    @Test fun anyOtherEmailIsLocked() {
        assertFalse(BooksAccess.isAllowed("someone@example.com", true, owner))
        assertFalse(BooksAccess.isAllowed("owner@example.com.evil", true, owner))
    }

    @Test fun phoneOnlyUserIsLocked() {
        assertFalse(BooksAccess.isAllowed(null, false, owner))
        assertFalse(BooksAccess.isAllowed("", true, owner))
    }

    @Test fun missingOwnerConfigLocksEveryone() {
        assertFalse(BooksAccess.isAllowed("owner@example.com", true, ""))
        assertFalse(BooksAccess.isAllowed("", true, ""))
    }

    @Test fun deobfReversesGradleObfuscation() {
        // Same XOR 0x5A hex encoding as obf() in app/build.gradle.kts.
        val hex = owner.toByteArray().joinToString("") { "%02x".format((it.toInt() xor 0x5A) and 0xFF) }
        assertTrue(BooksAccess.deobf(hex) == owner)
        assertTrue(BooksAccess.deobf("") == "")
    }
}
