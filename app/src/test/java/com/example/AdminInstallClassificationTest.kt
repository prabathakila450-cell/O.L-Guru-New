package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminInstallClassificationTest {

    @Test
    fun autoTrackedInstallRecord_isNeverClassifiedAsPendingApproval() {
        val installRecord = UserAccount(
            id = "install_dev123_1700000000",
            fullName = "📲 නව ඩවුන්ලෝඩ් කළ පරිශීලකයා",
            usernameOrPhone = "install_dev123_0000",
            isApproved = false,
            paymentStatus = "Installed / First Open",
            boundDeviceId = "dev123",
            school = "යෙදුම ඩවුන්ලෝඩ් කළ අය"
        )

        assertTrue(installRecord.isAutoTrackedInstallRecord())
        assertFalse(installRecord.isPendingApprovalRequest())
    }

    @Test
    fun installRecordIdentifiedOnlyByIdOrSchool_isStillIsolatedFromPending() {
        val idOnlyInstall = UserAccount(
            id = "install_abc_12345",
            fullName = "New User",
            usernameOrPhone = "install_abc_2345",
            isApproved = false,
            paymentStatus = "Pending Approval"
        )
        val schoolOnlyInstall = UserAccount(
            id = "999",
            fullName = "📲 නව ඩවුන්ලෝඩ් කළ පරිශීලකයා",
            usernameOrPhone = "tmp_user",
            isApproved = false,
            paymentStatus = "",
            school = "යෙදුම ඩවුන්ලෝඩ් කළ අය"
        )

        assertTrue(idOnlyInstall.isAutoTrackedInstallRecord())
        assertFalse(idOnlyInstall.isPendingApprovalRequest())
        assertTrue(schoolOnlyInstall.isAutoTrackedInstallRecord())
        assertFalse(schoolOnlyInstall.isPendingApprovalRequest())
    }

    @Test
    fun realSubmittedStudentRequest_isClassifiedAsPendingAndNotInstall() {
        val pendingStudent = UserAccount(
            id = "1700001111",
            fullName = "කසුන් පෙරේරා",
            usernameOrPhone = "0771234567",
            isApproved = false,
            paymentStatus = "Pending Approval (With Slip)",
            boundDeviceId = "dev456",
            school = "Royal College"
        )

        assertFalse(pendingStudent.isAutoTrackedInstallRecord())
        assertTrue(pendingStudent.isPendingApprovalRequest())
    }

    @Test
    fun deduplicateUsersAndFilterConvertedInstalls_dropsPlaceholderWhenSameDeviceRegisters() {
        val unconvertedInstall = UserAccount(
            id = "install_devA_100",
            fullName = "📲 නව ඩවුන්ලෝඩ් කළ පරිශීලකයා",
            usernameOrPhone = "install_devA_0100",
            isApproved = false,
            paymentStatus = "Installed / First Open",
            boundDeviceId = "devA",
            school = "යෙදුම ඩවුන්ලෝඩ් කළ අය"
        )
        val convertedDeviceInstall = UserAccount(
            id = "install_devB_200",
            fullName = "📲 නව ඩවුන්ලෝඩ් කළ පරිශීලකයා",
            usernameOrPhone = "install_devB_0200",
            isApproved = false,
            paymentStatus = "Installed / First Open",
            boundDeviceId = "devB",
            school = "යෙදුම ඩවුන්ලෝඩ් කළ අය"
        )
        val realPendingOnDevB = UserAccount(
            id = "300",
            fullName = "නිමේෂ් සිල්වා",
            usernameOrPhone = "0719876543",
            isApproved = false,
            paymentStatus = "Pending Approval (With Slip)",
            boundDeviceId = "devB",
            school = "Ananda College"
        )

        val cleaned = deduplicateUsersAndFilterConvertedInstalls(
            listOf(convertedDeviceInstall, unconvertedInstall, realPendingOnDevB)
        )

        assertEquals(2, cleaned.size)
        assertEquals(1, cleaned.count { it.isAutoTrackedInstallRecord() })
        assertEquals(1, cleaned.count { it.isPendingApprovalRequest() })
        assertTrue(cleaned.any { it.usernameOrPhone == "0719876543" })
        assertTrue(cleaned.any { it.boundDeviceId == "devA" && it.isAutoTrackedInstallRecord() })
        assertFalse(cleaned.any { it.id == "install_devB_200" })
    }
}
