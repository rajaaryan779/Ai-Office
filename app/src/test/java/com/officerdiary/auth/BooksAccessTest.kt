package com.officerdiary.auth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BooksAccessTest {

    @Test fun verifiedUserWithClaimIsAllowed() {
        assertTrue(BooksAccess.isAllowed(true, emailVerified = true))
    }

    @Test fun unverifiedUserIsLockedEvenWithClaim() {
        assertFalse(BooksAccess.isAllowed(true, emailVerified = false))
    }

    @Test fun noClaimIsLocked() {
        assertFalse(BooksAccess.isAllowed(null, emailVerified = true))
    }

    @Test fun onlyBooleanTrueCounts() {
        assertFalse(BooksAccess.isAllowed(false, emailVerified = true))
        assertFalse(BooksAccess.isAllowed("true", emailVerified = true))
        assertFalse(BooksAccess.isAllowed(1, emailVerified = true))
    }
}
