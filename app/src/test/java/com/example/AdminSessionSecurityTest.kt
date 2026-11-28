package com.example

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AdminSessionSecurityTest {

  private class InMemorySharedPreferences(
    private val backing: MutableMap<String, Any?> = mutableMapOf()
  ) : SharedPreferences {
    override fun getAll(): MutableMap<String, *> = HashMap(backing)
    override fun getString(key: String?, defValue: String?): String? = (backing[key] as? String) ?: defValue
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
      (backing[key] as? Set<String>)?.toMutableSet() ?: defValues
    override fun getInt(key: String?, defValue: Int): Int = (backing[key] as? Int) ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = (backing[key] as? Long) ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = (backing[key] as? Float) ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = (backing[key] as? Boolean) ?: defValue
    override fun contains(key: String?): Boolean = backing.containsKey(key)
    override fun edit(): SharedPreferences.Editor = InMemoryEditor(backing)
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
  }

  private class InMemoryEditor(
    private val backing: MutableMap<String, Any?>
  ) : SharedPreferences.Editor {
    private val pending = mutableMapOf<String, Any?>()
    private val removals = mutableSetOf<String>()
    private var clearAll = false

    override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
    override fun putStringSet(key: String?, values: MutableSet<String>?) = apply {
      if (key != null) pending[key] = values?.toSet()
    }
    override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
    override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
    override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
    override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
    override fun remove(key: String?) = apply { if (key != null) removals.add(key) }
    override fun clear() = apply { clearAll = true }
    override fun commit(): Boolean { apply(); return true }
    override fun apply() {
      if (clearAll) backing.clear()
      removals.forEach { backing.remove(it) }
      pending.forEach { (k, v) -> if (v == null) backing.remove(k) else backing[k] = v }
    }
  }

  private lateinit var authBacking: MutableMap<String, Any?>
  private lateinit var trackingBacking: MutableMap<String, Any?>
  private lateinit var authPrefs: SharedPreferences
  private lateinit var trackingPrefs: SharedPreferences

  @Before
  fun setUp() {
    authBacking = mutableMapOf()
    trackingBacking = mutableMapOf()
    authPrefs = InMemorySharedPreferences(authBacking)
    trackingPrefs = InMemorySharedPreferences(trackingBacking)
    AppSecurityManager.resetFailedLogins("admin_tab_login")
    AppSecurityManager.resetFailedLogins("admin_bar_step2")
  }

  @Test
  fun adminVerification_blocksAllEmptyPartialAndIncorrectInputs() {
    // 1. All empty
    assertTrue(
      AdminSessionManager.verifyAdminLoginCredentials("", "", "", "") is AdminCredentialCheckResult.Rejected
    )

    // 2. Missing phone/email even if Step 2 is 100% valid
    assertTrue(
      AdminSessionManager.verifyAdminLoginCredentials("", "akilaprabhath", "200214203683", "A20020521PD") is AdminCredentialCheckResult.Rejected
    )

    // 3. Valid phone/email alone, empty Step 2
    assertTrue(
      AdminSessionManager.verifyAdminLoginCredentials("0772843861", "", "", "") is AdminCredentialCheckResult.Rejected
    )

    // 4. Valid phone + username + NIC, missing password
    assertTrue(
      AdminSessionManager.verifyAdminLoginCredentials("0772843861", "akilaprabhath", "200214203683", "") is AdminCredentialCheckResult.Rejected
    )

    // 5. Valid phone + username + password, wrong NIC
    val wrongNic = AdminSessionManager.verifyAdminLoginCredentials("0772843861", "akilaprabhath", "200214203684", "A20020521PD")
    assertTrue(wrongNic is AdminCredentialCheckResult.Rejected)
    assertTrue((wrongNic as AdminCredentialCheckResult.Rejected).countsAsFailedAttempt)

    // 6. Unauthorized phone even with valid Step 2
    val wrongPhone = AdminSessionManager.verifyAdminLoginCredentials("0779999999", "akilaprabhath", "200214203683", "A20020521PD")
    assertTrue(wrongPhone is AdminCredentialCheckResult.Rejected)
    assertTrue((wrongPhone as AdminCredentialCheckResult.Rejected).countsAsFailedAttempt)

    // 7. 100% valid all 4 fields succeeds
    val valid = AdminSessionManager.verifyAdminLoginCredentials("0772843861", "akilaprabhath", "200214203683", "A20020521PD")
    assertTrue(valid is AdminCredentialCheckResult.Verified)
    assertEquals("0772843861", (valid as AdminCredentialCheckResult.Verified).normalizedIdentifier)

    // 8. +94 phone and authorized email normalize cleanly
    val validEmail = AdminSessionManager.verifyAdminLoginCredentials("prabathakila450@gmail.com", "අකිල ප්‍රභාත්", "200214203683", "A20020521PD")
    assertTrue(validEmail is AdminCredentialCheckResult.Verified)
    assertEquals("prabathakila450@gmail.com", (validEmail as AdminCredentialCheckResult.Verified).normalizedIdentifier)

    // 9. Updated master password works when passed
    assertTrue(
      AdminSessionManager.verifyAdminLoginCredentials("0772843861", "akilaprabhath", "200214203683", "NewPass99", customMasterPassword = "NewPass99") is AdminCredentialCheckResult.Verified
    )
    assertTrue(
      AdminSessionManager.verifyAdminLoginCredentials("0772843861", "akilaprabhath", "200214203683", "A20020521PD", customMasterPassword = "NewPass99") is AdminCredentialCheckResult.Rejected
    )
  }

  @Test
  fun adminBarUnlock_neverAllowsBlankPhoneBypassAndRequiresAllFourFields() {
    // Previously phoneOrEmail.isNullOrBlank() bypassed phone validation — must now strictly fail!
    assertFalse(
      isValidAdminBarUnlockCredentials("", "I Love you", "200214203683", "Umma")
    )
    assertFalse(
      isValidAdminBarUnlockCredentials(null, "akilaprabhath", "200214203683", "A20020521PD")
    )
    assertTrue(
      AdminSessionManager.verifyAdminBarUnlockCredentials("", "I Love you", "200214203683", "Umma") is AdminCredentialCheckResult.Rejected
    )

    // Wrong password rejected
    assertTrue(
      AdminSessionManager.verifyAdminBarUnlockCredentials("0772843861", "I Love you", "200214203683", "wrong") is AdminCredentialCheckResult.Rejected
    )

    // All 4 fields valid passes for both Step 2 unlock aliases and full admin credentials
    val unlockPass1 = AdminSessionManager.verifyAdminBarUnlockCredentials("0772843861", "I Love you", "200214203683", "Umma")
    assertTrue(unlockPass1 is AdminCredentialCheckResult.Verified)

    val unlockPass2 = AdminSessionManager.verifyAdminBarUnlockCredentials("+94717136085", "akilaprabhath", "200214203683", "A20020521PD")
    assertTrue(unlockPass2 is AdminCredentialCheckResult.Verified)
    assertEquals("0717136085", (unlockPass2 as AdminCredentialCheckResult.Verified).normalizedIdentifier)
  }

  @Test
  fun persistentAdminSession_restoresAcrossRestartsRejectsTamperingAndClearsCleanlyOnLogout() {
    // Seed student study progress and device registration before admin logs in & out
    CompletionTrackingStore.recordTimedPaperAttempt(
      prefs = trackingPrefs,
      subject = "විද්‍යාව",
      year = "2024",
      modeMinutes = 60,
      score = 35,
      totalQuestions = 40,
      wrongCount = 5
    )
    authPrefs.edit().putString("device_registered_phone", "0771234567").commit()

    // Bare boolean without verified token/signature must NOT restore admin session
    authPrefs.edit().putBoolean("is_admin_session_active", true).commit()
    assertNull(AdminSessionManager.restoreVerifiedAdminSession(authPrefs))
    assertFalse(AdminSessionManager.hasValidPersistedSession(authPrefs))

    // Unauthorized identifier cannot save an admin session
    assertNull(AdminSessionManager.saveVerifiedAdminSession(authPrefs, "0771234567"))

    // Save verified session after 100% verification
    val saved = AdminSessionManager.saveVerifiedAdminSession(authPrefs, "0772843861", verifiedAtMs = 1_700_000_000_000L)
    assertNotNull(saved)
    assertEquals("0772843861", saved!!.identifier)

    // Simulate app restart/reload by opening fresh SharedPreferences wrapper over same backing store
    val restartedPrefs = InMemorySharedPreferences(authBacking)
    val restored = AdminSessionManager.restoreVerifiedAdminSession(restartedPrefs)
    assertNotNull(restored)
    assertEquals("0772843861", restored!!.identifier)
    assertEquals(1_700_000_000_000L, restored.verifiedAtMs)
    assertTrue(AdminSessionManager.hasValidPersistedSession(restartedPrefs))

    // Tampering with identifier invalidates signature immediately
    restartedPrefs.edit().putString("admin_verified_identifier", "0717136085").commit()
    assertNull(AdminSessionManager.restoreVerifiedAdminSession(restartedPrefs))

    // Restore authentic identifier, then perform explicit Admin Logout
    AdminSessionManager.saveVerifiedAdminSession(restartedPrefs, "0772843861", verifiedAtMs = 1_700_000_000_000L)
    assertTrue(AdminSessionManager.hasValidPersistedSession(restartedPrefs))

    AdminSessionManager.clearAdminSession(restartedPrefs)
    assertFalse(AdminSessionManager.hasValidPersistedSession(restartedPrefs))
    assertNull(AdminSessionManager.restoreVerifiedAdminSession(restartedPrefs))
    assertNull(restartedPrefs.getString("logged_in_user_phone", null))

    // Student progress and student device prefs remain 100% untouched
    assertTrue(CompletionTrackingStore.isTimedPaperCompleted(trackingPrefs, "විද්‍යාව", "2024"))
    assertEquals("0771234567", restartedPrefs.getString("device_registered_phone", null))
  }

  @Test
  fun failedAttempts_enforceCooldownAfterFiveFailuresAndResetAfterExpiry() {
    val lockKey = "admin_tab_login"
    val t0 = 1_000_000L

    repeat(4) { i ->
      assertFalse(AdminSessionManager.recordFailedAttempt(authPrefs, lockKey, nowMs = t0 + i * 1000L))
      assertFalse(AdminSessionManager.isLockedOut(authPrefs, lockKey, nowMs = t0 + i * 1000L))
    }

    // 5th consecutive failed attempt triggers 60-second cooldown across restarts
    assertTrue(AdminSessionManager.recordFailedAttempt(authPrefs, lockKey, nowMs = t0 + 4000L))
    val restartedPrefs = InMemorySharedPreferences(authBacking)
    assertTrue(AdminSessionManager.isLockedOut(restartedPrefs, lockKey, nowMs = t0 + 10_000L))
    assertTrue(AdminSessionManager.getLockoutRemainingSeconds(restartedPrefs, lockKey, nowMs = t0 + 10_000L) > 0)

    // After 60s expires, lockout automatically clears
    assertFalse(AdminSessionManager.isLockedOut(restartedPrefs, lockKey, nowMs = t0 + 65_000L))
  }
}
