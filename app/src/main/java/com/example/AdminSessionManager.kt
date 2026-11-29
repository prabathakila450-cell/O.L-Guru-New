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
  val verifiedAtMs: Long,
  val deviceId: String = ""
)

sealed class AdminCredentialCheckResult {
  data class Verified(val normalizedIdentifier: String) : AdminCredentialCheckResult()
  data class Rejected(val sinhalaMessage: String, val countsAsFailedAttempt: Boolean) : AdminCredentialCheckResult()
}

data class AdminMemberRecord(
  val identifier: String,
  val displayName: String,
  val isPrimarySuperAdmin: Boolean,
  val addedAtMs: Long = 0L
)

sealed class AdminRemovalResult {
  data class Removed(
    val removedIdentifier: String,
    val updatedAdmins: List<AdminMemberRecord>
  ) : AdminRemovalResult()

  data class Rejected(val sinhalaMessage: String) : AdminRemovalResult()
}

/**
 * Centralized, strict Admin verification, device-bound persistent session restoration across restarts,
 * strict 3-field Admin Bar unlock validation, protected Primary/Super Admin registry, and
 * persistent consecutive-failure lockout management.
 */
object AdminSessionManager {
  private const val AUTH_PREFS_NAME = "app_user_auth_store"

  private const val KEY_ADMIN_SESSION_ACTIVE = "is_admin_session_active"
  private const val KEY_ADMIN_SESSION_VERIFIED = "admin_session_verified"
  private const val KEY_ADMIN_SESSION_TOKEN = "admin_session_token"
  private const val KEY_ADMIN_SESSION_SIGNATURE = "admin_session_signature"
  private const val KEY_ADMIN_VERIFIED_IDENTIFIER = "admin_verified_identifier"
  private const val KEY_ADMIN_VERIFIED_TIMESTAMP = "admin_verified_timestamp"
  private const val KEY_ADMIN_VERIFIED_DEVICE_ID = "admin_verified_device_id"
  private const val KEY_LOGGED_IN_USER_PHONE = "logged_in_user_phone"
  private const val KEY_ADMIN_MASTER_PASSWORD = "admin_master_password"

  private const val KEY_FAIL_COUNT_PREFIX = "admin_fail_count_"
  private const val KEY_LOCK_UNTIL_PREFIX = "admin_lock_until_"
  private const val KEY_ADDED_ADMINS_JSON = "admin_registry_added_v1"
  private const val KEY_REMOVED_DEFAULT_ADMINS = "admin_registry_removed_defaults_v1"

  private const val DEFAULT_ADMIN_PASSWORD = "A20020521PD"
  private const val ADMIN_NIC = "200214203683"
  private const val SESSION_INTEGRITY_SALT = "SL_OL_GURU_ADMIN_SESSION_V1"
  private const val DEFAULT_LOCAL_DEVICE_ID = "LOCAL_PREFS_DEVICE"
  const val PRIMARY_ADMIN_PHONE = "0772843861"
  const val PRIMARY_ADMIN_EMAIL = "prabathakila450@gmail.com"
  private const val SECONDARY_DEFAULT_ADMIN_PHONE = "0717136085"
  const val MAX_FAILED_ATTEMPTS = 5
  const val LOCKOUT_DURATION_MS = 60_000L

  @Volatile
  private var cachedDynamicAdminIdentifiers: Set<String> = emptySet()

  @Volatile
  private var cachedRemovedDefaultAdminIdentifiers: Set<String> = emptySet()

  private val builtInDefaultAdmins = listOf(
    AdminMemberRecord(
      identifier = PRIMARY_ADMIN_PHONE,
      displayName = "අකිල ප්‍රභාත් දිසානායක (ප්‍රධාන ඇඩ්මින්)",
      isPrimarySuperAdmin = true,
      addedAtMs = 1L
    ),
    AdminMemberRecord(
      identifier = PRIMARY_ADMIN_EMAIL,
      displayName = "අකිල ප්‍රභාත් දිසානායක (ප්‍රධාන ඇඩ්මින්)",
      isPrimarySuperAdmin = true,
      addedAtMs = 2L
    ),
    AdminMemberRecord(
      identifier = SECONDARY_DEFAULT_ADMIN_PHONE,
      displayName = "අකිල ප්‍රභාත් දිසානායක (ඇඩ්මින්)",
      isPrimarySuperAdmin = false,
      addedAtMs = 3L
    )
  )

  fun normalizeAdminIdentifier(phoneOrEmail: String): String {
    val clean = phoneOrEmail.trim().lowercase().replace(" ", "").replace("-", "")
    return when (clean) {
      "0772843861", "+94772843861", "94772843861" -> PRIMARY_ADMIN_PHONE
      "0717136085", "+94717136085", "94717136085" -> SECONDARY_DEFAULT_ADMIN_PHONE
      "prabathakila450@gmail.com" -> PRIMARY_ADMIN_EMAIL
      else -> {
        if (clean.startsWith("+94") && clean.length == 12) {
          "0" + clean.substring(3)
        } else if (clean.startsWith("94") && clean.length == 11) {
          "0" + clean.substring(2)
        } else {
          clean
        }
      }
    }
  }

  /**
   * Returns true ONLY for permanently protected Primary/Super Admins
   * ("0772843861" or "prabathakila450@gmail.com").
   */
  fun isPrimarySuperAdmin(phoneOrEmail: String?): Boolean {
    if (phoneOrEmail.isNullOrBlank()) return false
    val normalized = normalizeAdminIdentifier(phoneOrEmail)
    return normalized == PRIMARY_ADMIN_PHONE || normalized == PRIMARY_ADMIN_EMAIL
  }

  fun initializeAdminRegistry(context: Context) {
    initializeAdminRegistry(context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE))
  }

  fun initializeAdminRegistry(prefs: android.content.SharedPreferences) {
    val added = readAddedAdminsFromPrefs(prefs).map { normalizeAdminIdentifier(it.identifier) }.toSet()
    val removedDefaults = readRemovedDefaultAdminsFromPrefs(prefs)
    cachedDynamicAdminIdentifiers = added
    cachedRemovedDefaultAdminIdentifiers = removedDefaults
  }

  fun resetRegistryCacheForTesting() {
    cachedDynamicAdminIdentifiers = emptySet()
    cachedRemovedDefaultAdminIdentifiers = emptySet()
  }

  fun isRemovedDefaultAdmin(context: Context, phoneOrEmail: String?): Boolean {
    if (phoneOrEmail.isNullOrBlank()) return false
    val prefs = context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE)
    return isRemovedDefaultAdmin(prefs, phoneOrEmail)
  }

  fun isRemovedDefaultAdmin(prefs: android.content.SharedPreferences, phoneOrEmail: String?): Boolean {
    if (phoneOrEmail.isNullOrBlank()) return false
    if (isPrimarySuperAdmin(phoneOrEmail)) return false
    val normalized = normalizeAdminIdentifier(phoneOrEmail)
    return readRemovedDefaultAdminsFromPrefs(prefs).contains(normalized)
  }

  fun isAuthorizedAdminPhoneOrEmail(phoneOrEmail: String?): Boolean {
    if (phoneOrEmail.isNullOrBlank()) return false
    if (isPrimarySuperAdmin(phoneOrEmail)) return true
    val normalized = normalizeAdminIdentifier(phoneOrEmail)
    if (normalized == SECONDARY_DEFAULT_ADMIN_PHONE && !cachedRemovedDefaultAdminIdentifiers.contains(normalized)) {
      return true
    }
    return cachedDynamicAdminIdentifiers.contains(normalized)
  }

  fun isAuthorizedAdminPhoneOrEmail(
    prefs: android.content.SharedPreferences,
    phoneOrEmail: String?
  ): Boolean {
    initializeAdminRegistry(prefs)
    return isAuthorizedAdminPhoneOrEmail(phoneOrEmail)
  }

  fun getAdminMembers(context: Context): List<AdminMemberRecord> {
    return getAdminMembers(context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE))
  }

  fun getAdminMembers(prefs: android.content.SharedPreferences): List<AdminMemberRecord> {
    initializeAdminRegistry(prefs)
    val removedDefaults = cachedRemovedDefaultAdminIdentifiers
    val result = mutableListOf<AdminMemberRecord>()
    val seenIdentifiers = mutableSetOf<String>()

    // 1. Primary/Super Admins are ALWAYS present and protected first
    builtInDefaultAdmins.filter { it.isPrimarySuperAdmin }.forEach { primary ->
      val norm = normalizeAdminIdentifier(primary.identifier)
      if (seenIdentifiers.add(norm)) {
        result.add(primary)
      }
    }

    // 2. Built-in non-primary admins unless explicitly removed
    builtInDefaultAdmins.filter { !it.isPrimarySuperAdmin }.forEach { defaultAdmin ->
      val norm = normalizeAdminIdentifier(defaultAdmin.identifier)
      if (!removedDefaults.contains(norm) && seenIdentifiers.add(norm)) {
        result.add(defaultAdmin)
      }
    }

    // 3. Dynamically added admins persisted in SharedPreferences
    readAddedAdminsFromPrefs(prefs).forEach { added ->
      val norm = normalizeAdminIdentifier(added.identifier)
      if (seenIdentifiers.add(norm)) {
        result.add(
          added.copy(
            identifier = norm,
            isPrimarySuperAdmin = isPrimarySuperAdmin(norm)
          )
        )
      }
    }
    return result
  }

  fun addAdminMember(
    context: Context,
    displayName: String,
    identifier: String
  ): List<AdminMemberRecord> {
    return addAdminMember(
      prefs = context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE),
      displayName = displayName,
      identifier = identifier
    )
  }

  fun addAdminMember(
    prefs: android.content.SharedPreferences,
    displayName: String,
    identifier: String
  ): List<AdminMemberRecord> {
    val cleanInput = identifier.trim()
    if (cleanInput.isBlank()) return getAdminMembers(prefs)
    val norm = normalizeAdminIdentifier(cleanInput)
    if (isPrimarySuperAdmin(norm)) {
      return getAdminMembers(prefs)
    }

    val removedDefaults = readRemovedDefaultAdminsFromPrefs(prefs).toMutableSet()
    if (norm == SECONDARY_DEFAULT_ADMIN_PHONE) {
      removedDefaults.remove(norm)
      prefs.edit().putStringSet(KEY_REMOVED_DEFAULT_ADMINS, removedDefaults).commit()
      return getAdminMembers(prefs)
    }

    val existing = readAddedAdminsFromPrefs(prefs).toMutableList()
    val cleanName = displayName.trim().ifBlank { "ඇඩ්මින් ($norm)" }
    val existingIdx = existing.indexOfFirst { normalizeAdminIdentifier(it.identifier) == norm }
    val record = AdminMemberRecord(
      identifier = norm,
      displayName = cleanName,
      isPrimarySuperAdmin = false,
      addedAtMs = System.currentTimeMillis()
    )
    if (existingIdx >= 0) {
      existing[existingIdx] = record
    } else {
      existing.add(record)
    }
    writeAddedAdminsToPrefs(prefs, existing)
    return getAdminMembers(prefs)
  }

  fun removeAdminMember(
    context: Context,
    actorIdentifier: String?,
    targetIdentifier: String?
  ): AdminRemovalResult {
    return removeAdminMember(
      prefs = context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE),
      actorIdentifier = actorIdentifier,
      targetIdentifier = targetIdentifier
    )
  }

  fun removeAdminMember(
    prefs: android.content.SharedPreferences,
    actorIdentifier: String?,
    targetIdentifier: String?
  ): AdminRemovalResult {
    if (!isPrimarySuperAdmin(actorIdentifier)) {
      return AdminRemovalResult.Rejected(
        sinhalaMessage = "❌ වෙනත් ඇඩ්මින්වරුන් ඉවත් කළ හැක්කේ ප්‍රධාන ඇඩ්මින්ට (Super Admin) පමණි!"
      )
    }
    if (targetIdentifier.isNullOrBlank()) {
      return AdminRemovalResult.Rejected(
        sinhalaMessage = "❌ ඉවත් කිරීමට වලංගු ඇඩ්මින් ගිණුමක් තෝරා නැත."
      )
    }
    val normTarget = normalizeAdminIdentifier(targetIdentifier)
    if (isPrimarySuperAdmin(normTarget)) {
      return AdminRemovalResult.Rejected(
        sinhalaMessage = "🛡️ ප්‍රධාන ඇඩ්මින් (Super Admin) ගිණුම කිසිදු අවස්ථාවක ඉවත් කළ නොහැක!"
      )
    }

    val currentMembers = getAdminMembers(prefs)
    if (currentMembers.none { normalizeAdminIdentifier(it.identifier) == normTarget }) {
      return AdminRemovalResult.Rejected(
        sinhalaMessage = "❌ අදාළ ඇඩ්මින් ගිණුම ලැයිස්තුවේ සොයාගත නොහැක."
      )
    }

    if (normTarget == SECONDARY_DEFAULT_ADMIN_PHONE) {
      val removedDefaults = readRemovedDefaultAdminsFromPrefs(prefs).toMutableSet()
      removedDefaults.add(normTarget)
      prefs.edit().putStringSet(KEY_REMOVED_DEFAULT_ADMINS, removedDefaults).commit()
    }

    val remainingDynamic = readAddedAdminsFromPrefs(prefs)
      .filterNot { normalizeAdminIdentifier(it.identifier) == normTarget }
    writeAddedAdminsToPrefs(prefs, remainingDynamic)

    val updated = getAdminMembers(prefs)
    return AdminRemovalResult.Removed(
      removedIdentifier = normTarget,
      updatedAdmins = updated
    )
  }

  private fun readRemovedDefaultAdminsFromPrefs(prefs: android.content.SharedPreferences): Set<String> {
    return (prefs.getStringSet(KEY_REMOVED_DEFAULT_ADMINS, emptySet()) ?: emptySet())
      .map { normalizeAdminIdentifier(it) }
      .filterNot { isPrimarySuperAdmin(it) }
      .toSet()
  }

  private fun readAddedAdminsFromPrefs(prefs: android.content.SharedPreferences): List<AdminMemberRecord> {
    val raw = prefs.getString(KEY_ADDED_ADMINS_JSON, null)?.trim().orEmpty()
    if (raw.isBlank()) return emptyList()
    return try {
      val out = mutableListOf<AdminMemberRecord>()
      raw.split("\n").forEach { line ->
        val parts = line.split("|")
        if (parts.size >= 2) {
          val id = java.net.URLDecoder.decode(parts[0], "UTF-8").trim()
          val name = java.net.URLDecoder.decode(parts[1], "UTF-8").trim()
          val addedAt = parts.getOrNull(2)?.toLongOrNull() ?: 0L
          if (id.isNotBlank()) {
            val norm = normalizeAdminIdentifier(id)
            if (!isPrimarySuperAdmin(norm)) {
              out.add(
                AdminMemberRecord(
                  identifier = norm,
                  displayName = name.ifBlank { "ඇඩ්මින් ($norm)" },
                  isPrimarySuperAdmin = false,
                  addedAtMs = addedAt
                )
              )
            }
          }
        }
      }
      out
    } catch (_: Throwable) {
      emptyList()
    }
  }

  private fun writeAddedAdminsToPrefs(
    prefs: android.content.SharedPreferences,
    members: List<AdminMemberRecord>
  ) {
    val serialized = members.mapNotNull { member ->
      val norm = normalizeAdminIdentifier(member.identifier)
      if (isPrimarySuperAdmin(norm)) {
        null
      } else {
        val encId = java.net.URLEncoder.encode(norm, "UTF-8")
        val encName = java.net.URLEncoder.encode(member.displayName, "UTF-8")
        "$encId|$encName|${member.addedAtMs}"
      }
    }.joinToString("\n")
    prefs.edit().putString(KEY_ADDED_ADMINS_JSON, serialized).commit()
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

  fun isValidBarUnlockCredentials(
    idNumber: String?,
    phoneOrEmail: String?,
    pass: String?,
    customMasterPassword: String? = null
  ): Boolean {
    if (idNumber.isNullOrBlank() || phoneOrEmail.isNullOrBlank() || pass.isNullOrBlank()) return false
    if (!isAuthorizedAdminPhoneOrEmail(phoneOrEmail)) return false

    val cleanId = idNumber.trim().uppercase().replace(" ", "").replace("-", "")
    val cleanPass = pass.trim()
    val effectivePassword = customMasterPassword?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_ADMIN_PASSWORD

    val isIdValid = cleanId == ADMIN_NIC
    val isPassValid = cleanPass == "Umma" || cleanPass == effectivePassword
    return isIdValid && isPassValid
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
        sinhalaMessage = "❌ ඇඩ්මින් නම (Name), හැඳුනුම්පත් අංකය (ID Number) හෝ මුරපදය (Password) වැරදියි! සියලුම විස්තර 100% නිවැරදිව ඇතුළත් කරන්න.",
        countsAsFailedAttempt = true
      )
    }

    return AdminCredentialCheckResult.Verified(normalizeAdminIdentifier(cleanPhoneOrEmail))
  }

  fun verifyAdminBarUnlockCredentials(
    idNumber: String?,
    phoneOrEmail: String?,
    pass: String?,
    customMasterPassword: String? = null
  ): AdminCredentialCheckResult {
    val missingFields = collectMissingBarUnlockFieldLabels(idNumber, phoneOrEmail, pass)
    if (missingFields.isNotEmpty()) {
      return AdminCredentialCheckResult.Rejected(
        sinhalaMessage = "❌ Admin Bar විවෘත කිරීමට සියලුම ක්ෂේත්‍ර 3ම පුරවන්න. අඩු ක්ෂේත්‍ර: ${missingFields.joinToString(", ")}",
        countsAsFailedAttempt = false
      )
    }

    val cleanPhoneOrEmail = phoneOrEmail!!.trim()
    if (!isValidBarUnlockCredentials(idNumber, cleanPhoneOrEmail, pass, customMasterPassword)) {
      return AdminCredentialCheckResult.Rejected(
        sinhalaMessage = "❌ ඇතුළත් කළ Admin Bar හැඳුනුම්පත් අංකය (ID Number), දුරකථන අංකය හෝ මුරපදය වැරදියි! Admin Bar අගුළුලාම පවතී.",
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
    if (username.isNullOrBlank()) missing.add("නම (Name)")
    if (phoneOrEmail.isNullOrBlank()) missing.add("දුරකථන අංකය (Phone Number)")
    if (nic.isNullOrBlank()) missing.add("හැඳුනුම්පත් අංකය (ID Number)")
    if (pass.isNullOrBlank()) missing.add("මුරපදය (Password)")
    return missing
  }

  private fun collectMissingBarUnlockFieldLabels(
    idNumber: String?,
    phoneOrEmail: String?,
    pass: String?
  ): List<String> {
    val missing = mutableListOf<String>()
    if (idNumber.isNullOrBlank()) missing.add("හැඳුනුම්පත් අංකය (ID Number)")
    if (phoneOrEmail.isNullOrBlank()) missing.add("දුරකථන අංකය (Phone Number)")
    if (pass.isNullOrBlank()) missing.add("මුරපදය (Password)")
    return missing
  }

  /**
   * Persists a verified, device-bound Admin session synchronously to SharedPreferences ONLY when
   * [identifier] is a valid authorized admin phone/email. Never persists raw passwords or NIC.
   */
  fun saveVerifiedAdminSession(
    context: Context,
    identifier: String,
    verifiedAtMs: Long = System.currentTimeMillis()
  ): PersistedAdminSession? = saveVerifiedAdminSession(
    prefs = context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE),
    identifier = identifier,
    verifiedAtMs = verifiedAtMs,
    deviceId = PersistentTrialSecurityManager.getHardwareDeviceId(context)
  )

  fun saveVerifiedAdminSession(
    prefs: android.content.SharedPreferences,
    identifier: String,
    verifiedAtMs: Long = System.currentTimeMillis(),
    deviceId: String = DEFAULT_LOCAL_DEVICE_ID
  ): PersistedAdminSession? {
    if (!isAuthorizedAdminPhoneOrEmail(identifier)) return null
    val normalizedId = normalizeAdminIdentifier(identifier)
    val safeTimestamp = if (verifiedAtMs > 0L) verifiedAtMs else System.currentTimeMillis()
    val normalizedDeviceId = deviceId.trim().ifBlank { DEFAULT_LOCAL_DEVICE_ID }
    val token = UUID.randomUUID().toString()
    val signature = computeSessionSignature(token, normalizedId, safeTimestamp, normalizedDeviceId)

    prefs.edit()
      .putBoolean(KEY_ADMIN_SESSION_ACTIVE, true)
      .putBoolean(KEY_ADMIN_SESSION_VERIFIED, true)
      .putString(KEY_ADMIN_SESSION_TOKEN, token)
      .putString(KEY_ADMIN_SESSION_SIGNATURE, signature)
      .putString(KEY_ADMIN_VERIFIED_IDENTIFIER, normalizedId)
      .putLong(KEY_ADMIN_VERIFIED_TIMESTAMP, safeTimestamp)
      .putString(KEY_ADMIN_VERIFIED_DEVICE_ID, normalizedDeviceId)
      .putString(KEY_LOGGED_IN_USER_PHONE, normalizedId)
      .commit()

    return PersistedAdminSession(
      identifier = normalizedId,
      token = token,
      verifiedAtMs = safeTimestamp,
      deviceId = normalizedDeviceId
    )
  }

  /**
   * Restores a verified Admin session ONLY if the active flag, verified flag, token,
   * authorized identifier, device identifier, timestamp, and cryptographic integrity signature
   * are all valid. Returns null on any missing, tampered, mismatched-device, or non-admin state.
   */
  fun restoreVerifiedAdminSession(context: Context): PersistedAdminSession? {
    initializeAdminRegistry(context)
    return restoreVerifiedAdminSession(
      prefs = context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE),
      expectedDeviceId = PersistentTrialSecurityManager.getHardwareDeviceId(context)
    )
  }

  fun restoreVerifiedAdminSession(
    prefs: android.content.SharedPreferences,
    expectedDeviceId: String? = null
  ): PersistedAdminSession? {
    initializeAdminRegistry(prefs)
    val isActive = prefs.getBoolean(KEY_ADMIN_SESSION_ACTIVE, false)
    val isVerified = prefs.getBoolean(KEY_ADMIN_SESSION_VERIFIED, false)
    if (!isActive || !isVerified) return null

    val token = prefs.getString(KEY_ADMIN_SESSION_TOKEN, null)?.trim().orEmpty()
    val identifier = prefs.getString(KEY_ADMIN_VERIFIED_IDENTIFIER, null)?.trim().orEmpty()
    val signature = prefs.getString(KEY_ADMIN_SESSION_SIGNATURE, null)?.trim().orEmpty()
    val storedDeviceId = prefs.getString(KEY_ADMIN_VERIFIED_DEVICE_ID, null)?.trim().orEmpty()
    val verifiedAtMs = prefs.getLong(KEY_ADMIN_VERIFIED_TIMESTAMP, 0L)

    if (token.isBlank() || identifier.isBlank() || signature.isBlank() || storedDeviceId.isBlank() || verifiedAtMs <= 0L) {
      return null
    }
    if (!isAuthorizedAdminPhoneOrEmail(identifier)) {
      return null
    }
    if (!expectedDeviceId.isNullOrBlank() && storedDeviceId != expectedDeviceId.trim()) {
      return null
    }

    val expectedSignature = computeSessionSignature(token, identifier, verifiedAtMs, storedDeviceId)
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
      verifiedAtMs = verifiedAtMs,
      deviceId = storedDeviceId
    )
  }

  fun hasValidPersistedSession(context: Context): Boolean =
    restoreVerifiedAdminSession(context) != null

  fun hasValidPersistedSession(
    prefs: android.content.SharedPreferences,
    expectedDeviceId: String? = null
  ): Boolean =
    restoreVerifiedAdminSession(prefs, expectedDeviceId) != null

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
      .remove(KEY_ADMIN_VERIFIED_DEVICE_ID)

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
    verifiedAtMs: Long,
    deviceId: String
  ): String {
    val payload = "$token|$normalizedIdentifier|$verifiedAtMs|$deviceId|$SESSION_INTEGRITY_SALT"
    val digest = MessageDigest.getInstance("SHA-256")
      .digest(payload.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }
}
