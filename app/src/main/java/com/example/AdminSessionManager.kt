package com.example

import android.content.Context
import java.security.MessageDigest
import java.util.UUID

/**
 * Persisted verified Admin session metadata stored in SharedPreferences.
 * Stores ONLY a verified session token, integrity signature, verified identifier,
 * and verification timestamp — NEVER raw passwords or NIC numbers.
 */
data class PersistedAdminSession(
  val identifier: String,
  val token: String,
  val verifiedAtMs: Long
)

sealed class AdminCredentialCheckResult {
  data class Verified(val normalizedIdentifier: String) : AdminCredentialCheckResult()
  data class Rejected(val sinhalaMessage: String, val countsAsFailedAttempt: Boolean) : AdminCredentialCheckResult()
}

/**
 * Centralized, strict 4-field Admin verification, persistent session restoration across restarts,
 * and persistent consecutive-failure lockout management.
 */
object AdminSessionManager {
  private const val AUTH_PREFS_NAME = "app_user_auth_store"

  private const val KEY_ADMIN_SESSION_ACTIVE = "is_admin_session_active"
  private const val KEY_ADMIN_SESSION_VERIFIED = "admin_session_verified"
  private const val KEY_ADMIN_SESSION_TOKEN = "admin_session_token"
  private const val KEY_ADMIN_SESSION_SIGNATURE = "admin_session_signature"
  private const val KEY_ADMIN_VERIFIED_IDENTIFIER = "admin_verified_identifier"
  private const val KEY_ADMIN_VERIFIED_TIMESTAMP = "admin_verified_timestamp"
  private const val KEY_LOGGED_IN_USER_PHONE = "logged_in_user_phone"
  private const val KEY_ADMIN_MASTER_PASSWORD = "admin_master_password"

  private const val KEY_FAIL_COUNT_PREFIX = "admin_fail_count_"
  private const val KEY_LOCK_UNTIL_PREFIX = "admin_lock_until_"

  private const val DEFAULT_ADMIN_PASSWORD = "A20020521PD"
  private const val ADMIN_NIC = "200214203683"
  private const val SESSION_INTEGRITY_SALT = "SL_OL_GURU_ADMIN_SESSION_V1"
  const val MAX_FAILED_ATTEMPTS = 5
  const val LOCKOUT_DURATION_MS = 60_000L

  fun isAuthorizedAdminPhoneOrEmail(phoneOrEmail: String?): Boolean {
    if (phoneOrEmail.isNullOrBlank()) return false
    val clean = phoneOrEmail.trim().lowercase().replace(" ", "").replace("-", "")
    return clean == "0772843861" ||
      clean == "0717136085" ||
      clean == "prabathakila450@gmail.com" ||
      clean == "+94772843861" ||
      clean == "+94717136085" ||
      clean == "94772843861" ||
      clean == "94717136085"
  }

  fun normalizeAdminIdentifier(phoneOrEmail: String): String {
    val clean = phoneOrEmail.trim().lowercase().replace(" ", "").replace("-", "")
    return when (clean) {
      "0772843861", "+94772843861", "94772843861" -> "0772843861"
      "0717136085", "+94717136085", "94717136085" -> "0717136085"
      "prabathakila450@gmail.com" -> "prabathakila450@gmail.com"
      else -> phoneOrEmail.trim()
    }
  }

  fun isValidStep2Credentials(
    username: String?,
    nic: String?,
    pass: String?,
    customMasterPassword: String? = null
  ): Boolean {
    if (username.isNullOrBlank() || nic.isNullOrBlank() || pass.isNullOrBlank()) return false
    val cleanUser = username.trim().lowercase().replace(" ", "").replace(".", "")
    val cleanNic = nic.trim().uppercase().replace(" ", "").replace("-", "")
    val cleanPass = pass.trim()
    val effectivePassword = customMasterPassword?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_ADMIN_PASSWORD

    val isUserValid = cleanUser == "akilaprabhathdisanayaka" ||
      cleanUser == "akilaprabhathdissanayaka" ||
      cleanUser == "akilaprabhathdissanayake" ||
      cleanUser == "akilaprabhath" ||
      cleanUser == "අකිලප්‍රභාත්දිසානායක" ||
      cleanUser == "අකිලප්‍රභාත්"
    val isNicValid = cleanNic == ADMIN_NIC
    val isPassValid = cleanPass == effectivePassword
    return isUserValid && isNicValid && isPassValid
  }

  fun isValidBarUnlockStep2Credentials(
    username: String?,
    nic: String?,
    pass: String?,
    customMasterPassword: String? = null
  ): Boolean {
    if (username.isNullOrBlank() || nic.isNullOrBlank() || pass.isNullOrBlank()) return false
    if (isValidStep2Credentials(username, nic, pass, customMasterPassword)) return true

    val cleanUser = username.trim().replace("\\s+".toRegex(), " ")
    val cleanNic = nic.trim().uppercase().replace(" ", "").replace("-", "")
    val cleanPass = pass.trim()
    val effectivePassword = customMasterPassword?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_ADMIN_PASSWORD

    val isUserValid = cleanUser.equals("I Love you", ignoreCase = true) ||
      cleanUser.equals("akilaprabhath", ignoreCase = true) ||
      cleanUser.equals("akilaprabhathdisanayaka", ignoreCase = true) ||
      cleanUser.equals("akilaprabhathdissanayaka", ignoreCase = true) ||
      cleanUser.equals("akilaprabhathdissanayake", ignoreCase = true) ||
      cleanUser.equals("අකිලප්‍රභාත්", ignoreCase = true) ||
      cleanUser.equals("අකිලප්‍රභාත්දිසානායක", ignoreCase = true)
    val isNicValid = cleanNic == ADMIN_NIC
    val isPassValid = cleanPass == "Umma" || cleanPass == effectivePassword
    return isUserValid && isNicValid && isPassValid
  }

  fun verifyAdminLoginCredentials(
    phoneOrEmail: String?,
    username: String?,
    nic: String?,
    pass: String?,
    customMasterPassword: String? = null
  ): AdminCredentialCheckResult {
    val missingFields = collectMissingFieldLabels(phoneOrEmail, username, nic, pass)
    if (missingFields.isNotEmpty()) {
      return AdminCredentialCheckResult.Rejected(
        sinhalaMessage = "❌ ඇඩ්මින් ප්‍රවේශය ප්‍රතික්ෂේප විය! සියලුම ක්ෂේත්‍ර 4ම අනිවාර්යයෙන්ම පුරවන්න. අඩු ක්ෂේත්‍ර: ${missingFields.joinToString(", ")}",
        countsAsFailedAttempt = false
      )
    }

    val cleanPhoneOrEmail = phoneOrEmail!!.trim()
    if (!isAuthorizedAdminPhoneOrEmail(cleanPhoneOrEmail)) {
      return AdminCredentialCheckResult.Rejected(
        sinhalaMessage = "❌ අනවසර ප්‍රවේශයකි! ඇතුළත් කළ දුරකථන අංකය හෝ Email එක බලයලත් ඇඩ්මින් ගිණුමක් නොවේ.",
        countsAsFailedAttempt = true
      )
    }

    if (!isValidStep2Credentials(username, nic, pass, customMasterPassword)) {
      return AdminCredentialCheckResult.Rejected(
        sinhalaMessage = "❌ ඇඩ්මින් පරිශීලක නාමය (Username), NIC අංකය හෝ මුරපදය (Password) වැරදියි! සියලුම විස්තර 100% නිවැරදිව ඇතුළත් කරන්න.",
        countsAsFailedAttempt = true
      )
    }

    return AdminCredentialCheckResult.Verified(normalizeAdminIdentifier(cleanPhoneOrEmail))
  }

  fun verifyAdminBarUnlockCredentials(
    phoneOrEmail: String?,
    username: String?,
    nic: String?,
    pass: String?,
    customMasterPassword: String? = null
  ): AdminCredentialCheckResult {
    val missingFields = collectMissingFieldLabels(phoneOrEmail, username, nic, pass)
    if (missingFields.isNotEmpty()) {
      return AdminCredentialCheckResult.Rejected(
        sinhalaMessage = "❌ Admin Bar විවෘත කිරීමට සියලුම ක්ෂේත්‍ර 4ම පුරවන්න. අඩු ක්ෂේත්‍ර: ${missingFields.joinToString(", ")}",
        countsAsFailedAttempt = false
      )
    }

    val cleanPhoneOrEmail = phoneOrEmail!!.trim()
    if (!isAuthorizedAdminPhoneOrEmail(cleanPhoneOrEmail) ||
      !isValidBarUnlockStep2Credentials(username, nic, pass, customMasterPassword)
    ) {
      return AdminCredentialCheckResult.Rejected(
        sinhalaMessage = "❌ ඇතුළත් කළ දුරකථන අංකය / Email, පරිශීලක නාමය (Username), NIC අංකය හෝ මුරපදය (Password) වැරදියි! Admin Bar අගුළුලාම පවතී.",
        countsAsFailedAttempt = true
      )
    }

    return AdminCredentialCheckResult.Verified(normalizeAdminIdentifier(cleanPhoneOrEmail))
  }

  private fun collectMissingFieldLabels(
    phoneOrEmail: String?,
    username: String?,
    nic: String?,
    pass: String?
  ): List<String> {
    val missing = mutableListOf<String>()
    if (phoneOrEmail.isNullOrBlank()) missing.add("දුරකථන අංකය / Email")
    if (username.isNullOrBlank()) missing.add("පරිශීලක නාමය (Username)")
    if (nic.isNullOrBlank()) missing.add("NIC අංකය")
    if (pass.isNullOrBlank()) missing.add("මුරපදය (Password)")
    return missing
  }

  /**
   * Persists a verified Admin session synchronously to SharedPreferences ONLY when
   * [identifier] is a valid authorized admin phone/email. Never persists raw passwords or NIC.
   */
  fun saveVerifiedAdminSession(
    context: Context,
    identifier: String,
    verifiedAtMs: Long = System.currentTimeMillis()
  ): PersistedAdminSession? = saveVerifiedAdminSession(
    prefs = context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE),
    identifier = identifier,
    verifiedAtMs = verifiedAtMs
  )

  fun saveVerifiedAdminSession(
    prefs: android.content.SharedPreferences,
    identifier: String,
    verifiedAtMs: Long = System.currentTimeMillis()
  ): PersistedAdminSession? {
    if (!isAuthorizedAdminPhoneOrEmail(identifier)) return null
    val normalizedId = normalizeAdminIdentifier(identifier)
    val safeTimestamp = if (verifiedAtMs > 0L) verifiedAtMs else System.currentTimeMillis()
    val token = UUID.randomUUID().toString()
    val signature = computeSessionSignature(token, normalizedId, safeTimestamp)

    prefs.edit()
      .putBoolean(KEY_ADMIN_SESSION_ACTIVE, true)
      .putBoolean(KEY_ADMIN_SESSION_VERIFIED, true)
      .putString(KEY_ADMIN_SESSION_TOKEN, token)
      .putString(KEY_ADMIN_SESSION_SIGNATURE, signature)
      .putString(KEY_ADMIN_VERIFIED_IDENTIFIER, normalizedId)
      .putLong(KEY_ADMIN_VERIFIED_TIMESTAMP, safeTimestamp)
      .putString(KEY_LOGGED_IN_USER_PHONE, normalizedId)
      .commit()

    return PersistedAdminSession(
      identifier = normalizedId,
      token = token,
      verifiedAtMs = safeTimestamp
    )
  }

  /**
   * Restores a verified Admin session ONLY if the active flag, verified flag, token,
   * authorized identifier, timestamp, and cryptographic integrity signature are all valid.
   * Returns null on any missing, tampered, or non-admin state.
   */
  fun restoreVerifiedAdminSession(context: Context): PersistedAdminSession? =
    restoreVerifiedAdminSession(context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE))

  fun restoreVerifiedAdminSession(prefs: android.content.SharedPreferences): PersistedAdminSession? {
    val isActive = prefs.getBoolean(KEY_ADMIN_SESSION_ACTIVE, false)
    val isVerified = prefs.getBoolean(KEY_ADMIN_SESSION_VERIFIED, false)
    if (!isActive || !isVerified) return null

    val token = prefs.getString(KEY_ADMIN_SESSION_TOKEN, null)?.trim().orEmpty()
    val identifier = prefs.getString(KEY_ADMIN_VERIFIED_IDENTIFIER, null)?.trim().orEmpty()
    val signature = prefs.getString(KEY_ADMIN_SESSION_SIGNATURE, null)?.trim().orEmpty()
    val verifiedAtMs = prefs.getLong(KEY_ADMIN_VERIFIED_TIMESTAMP, 0L)

    if (token.isBlank() || identifier.isBlank() || signature.isBlank() || verifiedAtMs <= 0L) {
      return null
    }
    if (!isAuthorizedAdminPhoneOrEmail(identifier)) {
      return null
    }

    val expectedSignature = computeSessionSignature(token, identifier, verifiedAtMs)
    val signatureMatches = try {
      MessageDigest.isEqual(
        signature.toByteArray(Charsets.UTF_8),
        expectedSignature.toByteArray(Charsets.UTF_8)
      )
    } catch (_: Throwable) {
      signature == expectedSignature
    }

    if (!signatureMatches) return null
    return PersistedAdminSession(
      identifier = normalizeAdminIdentifier(identifier),
      token = token,
      verifiedAtMs = verifiedAtMs
    )
  }

  fun hasValidPersistedSession(context: Context): Boolean =
    restoreVerifiedAdminSession(context) != null

  fun hasValidPersistedSession(prefs: android.content.SharedPreferences): Boolean =
    restoreVerifiedAdminSession(prefs) != null

  /**
   * Cleanly clears ONLY the persisted Admin session on explicit Admin Logout without
   * altering student progress, registered student lists, or completion tracking stores.
   */
  fun clearAdminSession(context: Context) {
    clearAdminSession(context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE))
  }

  fun clearAdminSession(prefs: android.content.SharedPreferences) {
    val editor = prefs.edit()
      .remove(KEY_ADMIN_SESSION_ACTIVE)
      .remove(KEY_ADMIN_SESSION_VERIFIED)
      .remove(KEY_ADMIN_SESSION_TOKEN)
      .remove(KEY_ADMIN_SESSION_SIGNATURE)
      .remove(KEY_ADMIN_VERIFIED_IDENTIFIER)
      .remove(KEY_ADMIN_VERIFIED_TIMESTAMP)

    val savedPhone = prefs.getString(KEY_LOGGED_IN_USER_PHONE, null)
    if (!savedPhone.isNullOrBlank() && isAuthorizedAdminPhoneOrEmail(savedPhone)) {
      editor.remove(KEY_LOGGED_IN_USER_PHONE)
    }
    editor.commit()
  }

  fun getSavedAdminMasterPassword(context: Context): String {
    val prefs = context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getString(KEY_ADMIN_MASTER_PASSWORD, null)?.takeIf { it.isNotBlank() }
      ?: DEFAULT_ADMIN_PASSWORD
  }

  fun recordFailedAttempt(
    context: Context,
    lockKey: String,
    nowMs: Long = System.currentTimeMillis()
  ): Boolean = recordFailedAttempt(
    prefs = context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE),
    lockKey = lockKey,
    nowMs = nowMs
  )

  fun recordFailedAttempt(
    prefs: android.content.SharedPreferences,
    lockKey: String,
    nowMs: Long = System.currentTimeMillis()
  ): Boolean {
    val normalizedKey = lockKey.trim().lowercase()
    val failKey = KEY_FAIL_COUNT_PREFIX + normalizedKey
    val lockUntilKey = KEY_LOCK_UNTIL_PREFIX + normalizedKey

    val existingLockUntil = prefs.getLong(lockUntilKey, 0L)
    val baseAttempts = if (existingLockUntil in 1..nowMs) 0 else prefs.getInt(failKey, 0)
    val newAttempts = baseAttempts + 1
    val newLockUntil = if (newAttempts >= MAX_FAILED_ATTEMPTS) nowMs + LOCKOUT_DURATION_MS else 0L

    prefs.edit()
      .putInt(failKey, newAttempts)
      .putLong(lockUntilKey, newLockUntil)
      .commit()

    AppSecurityManager.recordFailedLogin(normalizedKey)
    return newAttempts >= MAX_FAILED_ATTEMPTS
  }

  fun isLockedOut(
    context: Context,
    lockKey: String,
    nowMs: Long = System.currentTimeMillis()
  ): Boolean = isLockedOut(
    prefs = context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE),
    lockKey = lockKey,
    nowMs = nowMs
  )

  fun isLockedOut(
    prefs: android.content.SharedPreferences,
    lockKey: String,
    nowMs: Long = System.currentTimeMillis()
  ): Boolean {
    val normalizedKey = lockKey.trim().lowercase()
    val failKey = KEY_FAIL_COUNT_PREFIX + normalizedKey
    val lockUntilKey = KEY_LOCK_UNTIL_PREFIX + normalizedKey
    val attempts = prefs.getInt(failKey, 0)
    val lockUntil = prefs.getLong(lockUntilKey, 0L)

    if (attempts >= MAX_FAILED_ATTEMPTS && nowMs < lockUntil) {
      return true
    }
    if (lockUntil > 0L && nowMs >= lockUntil) {
      prefs.edit().remove(failKey).remove(lockUntilKey).commit()
      AppSecurityManager.resetFailedLogins(normalizedKey)
    }
    return AppSecurityManager.isAccountLocked(normalizedKey)
  }

  fun getLockoutRemainingSeconds(
    context: Context,
    lockKey: String,
    nowMs: Long = System.currentTimeMillis()
  ): Int = getLockoutRemainingSeconds(
    prefs = context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE),
    lockKey = lockKey,
    nowMs = nowMs
  )

  fun getLockoutRemainingSeconds(
    prefs: android.content.SharedPreferences,
    lockKey: String,
    nowMs: Long = System.currentTimeMillis()
  ): Int {
    val normalizedKey = lockKey.trim().lowercase()
    val lockUntil = prefs.getLong(KEY_LOCK_UNTIL_PREFIX + normalizedKey, 0L)
    val persistedRemaining = if (lockUntil > nowMs) ((lockUntil - nowMs + 999L) / 1000L).toInt() else 0
    val memRemaining = AppSecurityManager.getLockoutRemainingSeconds(normalizedKey)
    return maxOf(persistedRemaining, memRemaining)
  }

  fun resetFailedAttempts(context: Context, lockKey: String) {
    resetFailedAttempts(context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE), lockKey)
  }

  fun resetFailedAttempts(prefs: android.content.SharedPreferences, lockKey: String) {
    val normalizedKey = lockKey.trim().lowercase()
    prefs.edit()
      .remove(KEY_FAIL_COUNT_PREFIX + normalizedKey)
      .remove(KEY_LOCK_UNTIL_PREFIX + normalizedKey)
      .commit()
    AppSecurityManager.resetFailedLogins(normalizedKey)
  }

  private fun computeSessionSignature(
    token: String,
    normalizedIdentifier: String,
    verifiedAtMs: Long
  ): String {
    val payload = "$token|$normalizedIdentifier|$verifiedAtMs|$SESSION_INTEGRITY_SALT"
    val digest = MessageDigest.getInstance("SHA-256")
      .digest(payload.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }
}
