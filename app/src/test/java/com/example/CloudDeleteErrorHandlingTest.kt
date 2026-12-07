package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class CloudDeleteErrorHandlingTest {

    @Test
    fun resolveCandidateUserDocIds_prioritizesExactCloudDocIdAndRejectsSlashes() {
        val userWithCloudDocId = UserAccount(
            id = "local_123",
            usernameOrPhone = "+94 77 123 4567",
            cloudDocId = "auto_firestore_doc_999"
        )

        val candidates = CloudAuthManager.resolveCandidateUserDocIds(userWithCloudDocId)
        assertEquals("auto_firestore_doc_999", candidates.first())
        assertTrue(candidates.contains("0771234567"))
        assertEquals("users/auto_firestore_doc_999", CloudAuthManager.resolvePrimaryDeleteDocumentPath(userWithCloudDocId))
    }

    @Test
    fun resolveCandidateUserDocIds_rejectsInvalidSingleSegmentIds() {
        assertFalse(CloudAuthManager.isValidSingleSegmentDocId(""))
        assertFalse(CloudAuthManager.isValidSingleSegmentDocId("   "))
        assertFalse(CloudAuthManager.isValidSingleSegmentDocId("."))
        assertFalse(CloudAuthManager.isValidSingleSegmentDocId(".."))
        assertFalse(CloudAuthManager.isValidSingleSegmentDocId("users/0771234567"))

        val malformedUser = UserAccount(
            id = "valid_fallback_id",
            usernameOrPhone = "bad/path/phone",
            cloudDocId = "users/nested"
        )
        val candidates = CloudAuthManager.resolveCandidateUserDocIds(malformedUser)
        assertEquals(listOf("valid_fallback_id"), candidates)
        assertEquals("users/valid_fallback_id", CloudAuthManager.resolvePrimaryDeleteDocumentPath(malformedUser))
    }

    @Test
    fun resolveCandidateUserDocIds_normalizesPhoneVariantsCleanly() {
        val phoneUser = UserAccount(
            id = "1700001111",
            usernameOrPhone = "+94 71-987 6543"
        )

        val candidates = CloudAuthManager.resolveCandidateUserDocIds(phoneUser)
        assertEquals("0719876543", candidates.first())
        assertEquals("users/0719876543", CloudAuthManager.resolvePrimaryDeleteDocumentPath(phoneUser))
    }

    @Test
    fun isPermissionDeniedError_detectsDirectWrappedAndMessageErrorsOnly() {
        val wrapperException = CloudAuthManager.CloudDeleteFailureException(
            documentPath = "users/0771234567",
            isPermissionDenied = true,
            message = "PERMISSION_DENIED: users/0771234567"
        )
        val wrappedWrapper = RuntimeException("Delete aborted", wrapperException)
        val insufficientPermissionsError = RuntimeException(
            "Missing or insufficient permissions.",
            IllegalStateException("Firestore rule rejected delete")
        )
        val messageOnlyDenied = IllegalStateException("PERMISSION_DENIED from server")

        assertTrue(CloudAuthManager.isPermissionDeniedError(wrapperException))
        assertTrue(CloudAuthManager.isPermissionDeniedError(wrappedWrapper))
        assertTrue(CloudAuthManager.isPermissionDeniedError(insufficientPermissionsError))
        assertTrue(CloudAuthManager.isPermissionDeniedError(messageOnlyDenied))

        val networkError = IOException("Connection reset by peer")
        val nonDeniedCloudFailure = CloudAuthManager.CloudDeleteFailureException(
            documentPath = "users/0771234567",
            isPermissionDenied = false,
            message = "Verification timed out"
        )
        val wrappedNetworkError = RuntimeException("Sync failed", networkError)

        assertFalse(CloudAuthManager.isPermissionDeniedError(null))
        assertFalse(CloudAuthManager.isPermissionDeniedError(networkError))
        assertFalse(CloudAuthManager.isPermissionDeniedError(wrappedNetworkError))
        assertFalse(CloudAuthManager.isPermissionDeniedError(nonDeniedCloudFailure))
    }

    @Test
    fun matchesDeletedUserRecord_matchesExactRecordsWithoutFalsePositivesOnBlanks() {
        val target = UserAccount(
            id = "u_100",
            usernameOrPhone = "0771234567",
            cloudDocId = "doc_100"
        )
        val sameCloudDoc = UserAccount(
            id = "other",
            usernameOrPhone = "0779999999",
            cloudDocId = "doc_100"
        )
        val differentCloudDocSamePhone = UserAccount(
            id = "u_200",
            usernameOrPhone = "0771234567",
            cloudDocId = "doc_200"
        )
        val sameNormalizedPhoneWithoutCloudId = UserAccount(
            id = "u_local",
            usernameOrPhone = "+94 77 123 4567",
            cloudDocId = ""
        )

        assertTrue(CloudAuthManager.matchesDeletedUserRecord(sameCloudDoc, target))
        assertFalse(CloudAuthManager.matchesDeletedUserRecord(differentCloudDocSamePhone, target))
        assertTrue(CloudAuthManager.matchesDeletedUserRecord(sameNormalizedPhoneWithoutCloudId, target))

        val blankA = UserAccount(id = "", usernameOrPhone = "", cloudDocId = "")
        val blankB = UserAccount(id = "", usernameOrPhone = "", cloudDocId = "")
        assertFalse(CloudAuthManager.matchesDeletedUserRecord(blankA, blankB))
    }
}
