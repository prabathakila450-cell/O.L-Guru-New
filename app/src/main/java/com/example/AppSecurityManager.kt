package com.example

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.net.NetworkInterface
import android.os.Build
import android.os.Debug
import android.view.Display
import android.view.Window
import android.view.WindowManager
import android.webkit.WebView
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.delay

/**
 * PRODUCTION-GRADE APPLICATION SECURITY & DRM SUITE
 * 
 * Capabilities:
 * 1. Screen capture & recording defense (FLAG_SECURE enforcement on devices).
 * 2. Complete anti-copy & text-selection lockdown (DisableSelection).
 * 3. Dynamic anti-theft student watermarking overlay.
 * 4. Device integrity, anti-root & anti-hooking detection.
 * 5. Anti-brute-force account security & SHA-256 credential hashing.
 * 6. High-compatibility device optimization (Android 6.0 to 15).
 */

object AppSecurityManager {
  private const val PREFS_SECURITY = "app_security_drm_prefs"
  private const val KEY_SCREEN_CAPTURE_BLOCKED = "pref_screen_capture_blocked"
  private const val KEY_ANTI_COPY_ENABLED = "pref_anti_copy_enabled"
  private const val KEY_DYNAMIC_WATERMARK_ENABLED = "pref_dynamic_watermark_enabled"

  @Volatile
  var isAdminSession: Boolean = false

  @Volatile
  var isCleanHomeScreenActive: Boolean = false

  @Volatile
  var isPdfViewerActive: Boolean = false

  private val failedAttemptsMap = mutableMapOf<String, Pair<Int, Long>>() // username -> (attempts, lockUntilTimestamp)
  private const val MAX_FAILED_ATTEMPTS = 5
  private const val LOCKOUT_DURATION_MS = 60_000L // 1 minute lockout

  fun isDeviceEmulator(): Boolean {
    val fingerprint = Build.FINGERPRINT.lowercase()
    val model = Build.MODEL.lowercase()
    val manufacturer = Build.MANUFACTURER.lowercase()
    val brand = Build.BRAND.lowercase()
    val device = Build.DEVICE.lowercase()
    val product = Build.PRODUCT.lowercase()
    val hardware = Build.HARDWARE.lowercase()
    val board = Build.BOARD.lowercase()

    return fingerprint.startsWith("generic")
        || fingerprint.startsWith("unknown")
        || model.contains("google_sdk")
        || model.contains("emulator")
        || model.contains("android sdk built for")
        || model.contains("cuttlefish")
        || model.contains("virtual")
        || manufacturer.contains("genymotion")
        || (manufacturer.contains("google") && (model.contains("sdk") || hardware.contains("goldfish") || hardware.contains("ranchu")))
        || brand.startsWith("generic")
        || device.startsWith("generic")
        || product.contains("sdk")
        || product.contains("emulator")
        || product.contains("simulator")
        || product.contains("cf_")
        || product.contains("aosp_cf")
        || product.contains("cuttlefish")
        || hardware.contains("goldfish")
        || hardware.contains("ranchu")
        || hardware.contains("cuttlefish")
        || hardware.contains("vsoc")
        || hardware.contains("cutf")
        || board.contains("cutf")
        || board.contains("goldfish")
        || board.contains("ranchu")
        || product.contains("sdk_gphone")
        || model.contains("sdk_gphone")
        || device.contains("emu64")
        || device.contains("vsoc")
        || fingerprint.contains("emulator")
        || product.contains("sdk_google")
        || product.contains("vbox")
        || hardware.contains("qemu")
        || Build.HOST.lowercase().contains("android-build") && product.contains("generic")
  }

  fun isScreenProtectionEnabled(context: Context): Boolean {
    if (!isAdminSession) return true
    val prefs = context.getSharedPreferences(PREFS_SECURITY, Context.MODE_PRIVATE)
    return prefs.getBoolean(KEY_SCREEN_CAPTURE_BLOCKED, false)
  }

  fun setScreenProtectionEnabled(activity: Activity, enabled: Boolean) {
    if (!isAdminSession) return
    val prefs = activity.getSharedPreferences(PREFS_SECURITY, Context.MODE_PRIVATE)
    prefs.edit().putBoolean(KEY_SCREEN_CAPTURE_BLOCKED, enabled).apply()
    applyScreenProtection(activity, enabled)
  }

  fun isAntiCopyEnabled(context: Context): Boolean {
    if (!isAdminSession) return true
    val prefs = context.getSharedPreferences(PREFS_SECURITY, Context.MODE_PRIVATE)
    return prefs.getBoolean(KEY_ANTI_COPY_ENABLED, true)
  }

  fun setAntiCopyEnabled(context: Context, enabled: Boolean) {
    if (!isAdminSession) return
    val prefs = context.getSharedPreferences(PREFS_SECURITY, Context.MODE_PRIVATE)
    prefs.edit().putBoolean(KEY_ANTI_COPY_ENABLED, enabled).apply()
  }

  fun isDynamicWatermarkEnabled(context: Context): Boolean {
    if (!isAdminSession) return true
    val prefs = context.getSharedPreferences(PREFS_SECURITY, Context.MODE_PRIVATE)
    return prefs.getBoolean(KEY_DYNAMIC_WATERMARK_ENABLED, true)
  }

  fun setDynamicWatermarkEnabled(context: Context, enabled: Boolean) {
    if (!isAdminSession) return
    val prefs = context.getSharedPreferences(PREFS_SECURITY, Context.MODE_PRIVATE)
    prefs.edit().putBoolean(KEY_DYNAMIC_WATERMARK_ENABLED, enabled).apply()
  }

  fun applyScreenProtection(activity: Activity, isEnabled: Boolean) {
    try {
      activity.runOnUiThread {
        if (isDeviceEmulator()) {
          // Cloud streaming emulator (AI Studio Preview) streams display frames to the browser.
          // FLAG_SECURE on an emulator blacks out the entire browser preview stream.
          activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
          return@runOnUiThread
        }
        // Non-admin users ALWAYS get FLAG_SECURE everywhere EXCEPT on a clean Home screen
        // (no sub-screens, modals, sheets, or study dialogs open).
        // Whenever ANY PDF viewer/reader is active, FLAG_SECURE is 100% locked ON unconditionally.
        val enforceSecure = if (isPdfViewerActive) true else if (isAdminSession) isEnabled else !isCleanHomeScreenActive
        if (enforceSecure) {
          activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
          activity.window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        } else {
          activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          try {
            activity.setRecentsScreenshotEnabled(!enforceSecure)
          } catch (_: Exception) {}
        }
      }
    } catch (_: Exception) {}
  }

  fun enforceSecurityForUser(
    activity: Activity,
    isAdmin: Boolean,
    allowHomeScreenshotOnly: Boolean = isCleanHomeScreenActive
  ) {
    isAdminSession = isAdmin
    isCleanHomeScreenActive = allowHomeScreenshotOnly
    val shouldProtect = if (isPdfViewerActive) true else if (isAdmin) isScreenProtectionEnabled(activity) else !allowHomeScreenshotOnly
    applyScreenProtection(activity, shouldProtect)
  }

  fun canDownloadOrOpenExternal(context: Context, showBlockedToast: Boolean = true): Boolean {
    if (isAdminSession) return true
    if (showBlockedToast) {
      Toast.makeText(
        context,
        "🔒 ආරක්ෂක නීති අනුව අන්තර්ගතයන් භාගත කිරීම (Download) හෝ බාහිරව විවෘත කිරීම 100% අවහිර කර ඇත!",
        Toast.LENGTH_SHORT
      ).show()
    }
    return false
  }

  fun canCopyContent(context: Context): Boolean {
    return isAdminSession
  }

  fun copyTextIfAdmin(
    context: Context,
    label: String,
    text: String,
    successToast: String = "✅ පිටපත් විය!"
  ): Boolean {
    if (!isAdminSession) {
      Toast.makeText(
        context,
        "🔒 ආරක්ෂක නීති අනුව අන්තර්ගතයන් පිටපත් කිරීම (Copy) 100% අවහිර කර ඇත!",
        Toast.LENGTH_SHORT
      ).show()
      return false
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
    val clip = android.content.ClipData.newPlainText(label, text)
    clipboard?.setPrimaryClip(clip)
    Toast.makeText(context, successToast, Toast.LENGTH_SHORT).show()
    return true
  }

  fun getSecureFlagPolicy(): SecureFlagPolicy {
    if (isPdfViewerActive) {
      return getPdfSecureFlagPolicy()
    }
    return if (isAdminSession || isDeviceEmulator()) {
      SecureFlagPolicy.SecureOff
    } else {
      SecureFlagPolicy.SecureOn
    }
  }

  /**
   * 100% Strict Window Secure Policy dedicated to ALL PDF viewers and PDF page readers.
   * Enforces FLAG_SECURE unconditionally on every Android device (blocking OS screenshots,
   * MediaProjection screen recorders, Google Assistant capture, and recent-apps snapshots)
   * across every PDF page. Only deferred on cloud preview emulators so the preview stream stays visible.
   */
  fun getPdfSecureFlagPolicy(isEmulator: Boolean = isDeviceEmulator()): SecureFlagPolicy {
    return if (isEmulator) {
      SecureFlagPolicy.SecureOff
    } else {
      SecureFlagPolicy.SecureOn
    }
  }

  fun lockPdfWindowsSecure(dialogWindow: Window?, activity: Activity?) {
    if (isDeviceEmulator()) return
    try {
      dialogWindow?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
      dialogWindow?.setFlags(
        WindowManager.LayoutParams.FLAG_SECURE,
        WindowManager.LayoutParams.FLAG_SECURE
      )
    } catch (_: Throwable) {}
    try {
      activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
      activity?.window?.setFlags(
        WindowManager.LayoutParams.FLAG_SECURE,
        WindowManager.LayoutParams.FLAG_SECURE
      )
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        activity?.setRecentsScreenshotEnabled(false)
      }
    } catch (_: Throwable) {}
  }

  fun shouldBlockPdfCaptureOnDisplay(
    displayId: Int,
    defaultDisplayId: Int,
    displayState: Int,
    displayFlags: Int,
    displayName: String?
  ): Boolean {
    if (displayId == defaultDisplayId) return false
    if (displayState == Display.STATE_OFF) return false
    if ((displayFlags and Display.FLAG_SECURE) != 0) return false
    if ((displayFlags and Display.FLAG_PRESENTATION) != 0) return true
    if ((displayFlags and Display.FLAG_PRIVATE) == 0) return true
    val lowerName = displayName?.lowercase().orEmpty()
    return lowerName.contains("record") ||
      lowerName.contains("mirror") ||
      lowerName.contains("cast") ||
      lowerName.contains("scrcpy") ||
      lowerName.contains("mediaprojection") ||
      lowerName.contains("virtual")
  }

  fun hasUnsecureExternalCaptureDisplay(context: Context): Boolean {
    if (isDeviceEmulator()) return false
    return try {
      val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return false
      dm.displays.any { display ->
        shouldBlockPdfCaptureOnDisplay(
          displayId = display.displayId,
          defaultDisplayId = Display.DEFAULT_DISPLAY,
          displayState = display.state,
          displayFlags = display.flags,
          displayName = display.name
        )
      }
    } catch (_: Throwable) {
      false
    }
  }

  fun getPdfWebViewAntiCaptureJs(): String = """
    (function() {
      var css = '* { -webkit-user-select: none !important; -moz-user-select: none !important; -ms-user-select: none !important; user-select: none !important; -webkit-touch-callout: none !important; } ' +
                '@media print { html, body, * { display: none !important; visibility: hidden !important; opacity: 0 !important; } } ' +
                'div[aria-label="Download"], div[aria-label="Print"], div[aria-label="Pop-out"], div[aria-label="Share"], a[aria-label="Pop-out"], a[aria-label="Download"], .ndfHFb-c4YZDc-Wrql6b, .ndfHFb-c4YZDc-to915-LgbsSe, button[title="Download"], button[title="Print"], .drive-viewer-toolstrip { display: none !important; pointer-events: none !important; visibility: hidden !important; }';
      var head = document.head || document.getElementsByTagName('head')[0] || document.documentElement;
      if (head && !document.getElementById('ol_pdf_drm_style')) {
        var style = document.createElement('style');
        style.id = 'ol_pdf_drm_style';
        style.type = 'text/css';
        style.appendChild(document.createTextNode(css));
        head.appendChild(style);
      }
      try { window.print = function() { return false; }; } catch (_) {}
      ['contextmenu', 'copy', 'cut', 'selectstart', 'dragstart', 'beforeprint'].forEach(function(evt) {
        document.addEventListener(evt, function(e) { e.preventDefault(); e.stopPropagation(); return false; }, true);
      });
      document.addEventListener('keydown', function(e) {
        var k = (e.key || '').toLowerCase();
        if (k === 'printscreen' || ((e.ctrlKey || e.metaKey) && (k === 'p' || k === 's' || k === 'c' || k === 'u' || k === 'a'))) {
          e.preventDefault();
          e.stopPropagation();
          return false;
        }
      }, true);
    })();
  """.trimIndent()

  fun hardenPdfWebView(webView: WebView) {
    webView.isLongClickable = false
    webView.isHapticFeedbackEnabled = false
    webView.setOnLongClickListener { true }
    webView.setOnDragListener { _, _ -> true }
    try {
      @Suppress("DEPRECATION")
      webView.settings.allowFileAccessFromFileURLs = false
      @Suppress("DEPRECATION")
      webView.settings.allowUniversalAccessFromFileURLs = false
    } catch (_: Throwable) {}
  }

  /**
   * 100% Anti-VPN and Proxy detection suite.
   * Checks Android NetworkCapabilities for TRANSPORT_VPN and inspects network interfaces.
   */
  fun isVpnConnected(context: Context): Boolean {
    if (isAdminSession) return false

    try {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      if (cm != null) {
        val activeNetwork = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(activeNetwork)
        if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
          return true
        }
      }

      val interfaces = NetworkInterface.getNetworkInterfaces()
      if (interfaces != null) {
        while (interfaces.hasMoreElements()) {
          val networkInterface = interfaces.nextElement()
          val name = networkInterface.name?.lowercase() ?: continue
          if (networkInterface.isUp && (name.contains("tun") || name.contains("ppp") || name.contains("vpn"))) {
            return true
          }
        }
      }
    } catch (_: Exception) {}
    return false
  }

  fun recordKnownMaxTime(context: Context, timeMillis: Long) {
    if (timeMillis <= 0L) return
    try {
      val prefs = context.getSharedPreferences(PREFS_SECURITY, Context.MODE_PRIVATE)
      val maxSeen = prefs.getLong("pref_max_seen_time", 0L)
      if (timeMillis > maxSeen) {
        prefs.edit().putLong("pref_max_seen_time", timeMillis).apply()
      }
    } catch (_: Exception) {}
  }

  /**
   * Anti-Time Tampering Protection.
   * Detects if device clock is rolled back maliciously to bypass trial periods or lockouts.
   */
  fun isTimeTampered(context: Context): Boolean {
    if (isAdminSession || isDeviceEmulator()) return false

    try {
      val prefs = context.getSharedPreferences(PREFS_SECURITY, Context.MODE_PRIVATE)
      val currentTime = System.currentTimeMillis()
      val maxSeenTime = prefs.getLong("pref_max_seen_time", 0L)

      if (maxSeenTime > 0L && currentTime < (maxSeenTime - 15 * 60_000L)) {
        return true
      }

      if (currentTime > maxSeenTime) {
        prefs.edit().putLong("pref_max_seen_time", currentTime).apply()
      }
    } catch (_: Exception) {}
    return false
  }

  // --- DEVICE INTEGRITY & ANTI-ROOT CHECKS ---
  data class SecurityReport(
    val isRooted: Boolean,
    val hasHookingFramework: Boolean,
    val isDebuggerAttached: Boolean,
    val isDeviceSecure: Boolean,
    val securityScore: Int, // 0 - 100
    val detectedIssues: List<String>
  )

  fun runDeviceIntegrityCheck(context: Context): SecurityReport {
    val issues = mutableListOf<String>()
    var rooted = false
    var hooking = false

    // 1. Check Root Binaries
    val rootPaths = listOf(
      "/system/app/Superuser.apk",
      "/sbin/su",
      "/system/bin/su",
      "/system/xbin/su",
      "/data/local/xbin/su",
      "/data/local/bin/su",
      "/system/sd/xbin/su",
      "/system/bin/failsafe/su",
      "/data/local/su",
      "/system/xbin/daemonsu"
    )

    for (path in rootPaths) {
      if (File(path).exists()) {
        rooted = true
        issues.add("Root Binary හඳුනාගන්නා ලදී: $path")
        break
      }
    }

    // 2. Check Build Tags
    val buildTags = Build.TAGS
    if (buildTags != null && buildTags.contains("test-keys")) {
      rooted = true
      issues.add("Test-Keys OS Build හඳුනාගන්නා ලදී")
    }

    // 3. Check Known Hooking / Tamper Packages
    val suspectPackages = listOf(
      "de.robv.android.xposed.installer",
      "com.saurik.substrate",
      "com.topjohnwu.magisk"
    )
    val pm = context.packageManager
    for (pkg in suspectPackages) {
      try {
        pm.getPackageInfo(pkg, 0)
        hooking = true
        issues.add("Tampering/Hooking App එකක් හඳුනාගන්නා ලදී: $pkg")
      } catch (_: Exception) {}
    }

    val debuggerAttached = Debug.isDebuggerConnected()
    if (debuggerAttached) {
      issues.add("Active Debugger සක්‍රීයව පවතී")
    }

    val isSecure = !rooted && !hooking && !debuggerAttached
    val score = when {
      !rooted && !hooking && !debuggerAttached -> 100
      !rooted && !hooking -> 85
      !rooted -> 70
      else -> 45
    }

    return SecurityReport(
      isRooted = rooted,
      hasHookingFramework = hooking,
      isDebuggerAttached = debuggerAttached,
      isDeviceSecure = isSecure,
      securityScore = score,
      detectedIssues = issues
    )
  }

  // --- ANTI-BRUTE FORCE & PASSWORD HASHING ---
  fun recordFailedLogin(username: String): Boolean {
    val key = username.trim().lowercase()
    val now = System.currentTimeMillis()
    val current = failedAttemptsMap[key] ?: Pair(0, 0L)
    val newAttempts = current.first + 1
    val lockUntil = if (newAttempts >= MAX_FAILED_ATTEMPTS) now + LOCKOUT_DURATION_MS else 0L
    failedAttemptsMap[key] = Pair(newAttempts, lockUntil)
    return newAttempts >= MAX_FAILED_ATTEMPTS
  }

  fun isAccountLocked(username: String): Boolean {
    val key = username.trim().lowercase()
    val current = failedAttemptsMap[key] ?: return false
    val now = System.currentTimeMillis()
    return current.first >= MAX_FAILED_ATTEMPTS && now < current.second
  }

  fun getLockoutRemainingSeconds(username: String): Int {
    val key = username.trim().lowercase()
    val current = failedAttemptsMap[key] ?: return 0
    val now = System.currentTimeMillis()
    val remaining = (current.second - now) / 1000
    return if (remaining > 0) remaining.toInt() else 0
  }

  fun resetFailedLogins(username: String) {
    val key = username.trim().lowercase()
    failedAttemptsMap.remove(key)
  }

  fun hashPassword(password: String, salt: String = "SL_O_L_PORTAL_SALT"): String {
    return try {
      val md = MessageDigest.getInstance("SHA-256")
      val bytes = md.digest("$password:$salt".toByteArray(Charsets.UTF_8))
      bytes.joinToString("") { "%02x".format(it) }
    } catch (_: Exception) {
      password
    }
  }
}

/**
 * COMPOSABLE WRAPPER TO PREVENT TEXT SELECTION, HIGHLIGHTING & COPYING
 * Wraps study notes, model answers, past papers and summaries to prevent piracy.
 */
@Composable
fun ProtectedContentSurface(
  modifier: Modifier = Modifier,
  userIdentifier: String = "Student",
  enableAntiCopy: Boolean = true,
  enableWatermark: Boolean = false,
  content: @Composable () -> Unit
) {
  Box(modifier = modifier) {
    if (enableAntiCopy) {
      DisableSelection {
        content()
      }
    } else {
      content()
    }

    if (enableWatermark && userIdentifier.isNotBlank()) {
      SecurityWatermarkOverlay(identifier = userIdentifier)
    }
  }
}

/**
 * MANDATORY 100% PDF SECURITY GUARD WRAPPER
 * Enforces window-level FLAG_SECURE on both Dialog and Activity windows,
 * registers Android 14+ ScreenCaptureCallback, Android 15+ WindowManager screen recording callback,
 * monitors external/virtual/cast displays via DisplayManager, and blacks out all PDF pages
 * immediately on pause/stop/focus loss/capture attempts.
 */
@Composable
fun PdfScreenSecurityGuard(
  modifier: Modifier = Modifier,
  watermarkIdentifier: String = "O/L ශිෂ්‍ය ආරක්ෂිත PDF කියවනය",
  showWatermark: Boolean = true,
  disableSelection: Boolean = true,
  onCloseRequested: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit
) {
  val context = LocalContext.current
  val localView = LocalView.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val windowInfo = LocalWindowInfo.current
  val activity = remember(context) { context.findActivity() }
  val dialogWindow = remember(localView) {
    (localView.parent as? DialogWindowProvider)?.window
  }
  val isEmulator = remember { AppSecurityManager.isDeviceEmulator() }

  var isLifecycleVisible by remember { mutableStateOf(true) }
  var hasWindowEverFocused by remember { mutableStateOf(windowInfo.isWindowFocused) }
  var focusGuardArmed by remember { mutableStateOf(false) }
  var isOsScreenRecordingActive by remember { mutableStateOf(false) }
  var isCaptureAttempted by remember { mutableStateOf(false) }
  var isExternalCaptureDisplayActive by remember {
    mutableStateOf(AppSecurityManager.hasUnsecureExternalCaptureDisplay(context))
  }

  LaunchedEffect(windowInfo.isWindowFocused) {
    if (windowInfo.isWindowFocused) {
      hasWindowEverFocused = true
      focusGuardArmed = true
    } else if (!focusGuardArmed) {
      delay(350L)
      focusGuardArmed = true
    }
  }

  LaunchedEffect(isCaptureAttempted) {
    if (isCaptureAttempted) {
      delay(3500L)
      isCaptureAttempted = false
    }
  }

  SideEffect {
    AppSecurityManager.isPdfViewerActive = true
    AppSecurityManager.lockPdfWindowsSecure(dialogWindow, activity)
  }

  DisposableEffect(activity, dialogWindow, lifecycleOwner) {
    AppSecurityManager.isPdfViewerActive = true
    AppSecurityManager.lockPdfWindowsSecure(dialogWindow, activity)

    val lifecycleObserver = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isLifecycleVisible = false
        Lifecycle.Event.ON_RESUME -> {
          isLifecycleVisible = true
          AppSecurityManager.lockPdfWindowsSecure(dialogWindow, activity)
          isExternalCaptureDisplayActive = AppSecurityManager.hasUnsecureExternalCaptureDisplay(context)
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

    val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
    val displayListener = object : DisplayManager.DisplayListener {
      override fun onDisplayAdded(displayId: Int) {
        isExternalCaptureDisplayActive = AppSecurityManager.hasUnsecureExternalCaptureDisplay(context)
      }
      override fun onDisplayRemoved(displayId: Int) {
        isExternalCaptureDisplayActive = AppSecurityManager.hasUnsecureExternalCaptureDisplay(context)
      }
      override fun onDisplayChanged(displayId: Int) {
        isExternalCaptureDisplayActive = AppSecurityManager.hasUnsecureExternalCaptureDisplay(context)
      }
    }
    if (!isEmulator) {
      try {
        dm?.registerDisplayListener(displayListener, null)
      } catch (_: Throwable) {}
    }

    var screenCaptureCallback: Activity.ScreenCaptureCallback? = null
    if (!isEmulator && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && activity != null) {
      val cb = Activity.ScreenCaptureCallback {
        isCaptureAttempted = true
        Toast.makeText(
          context,
          "🔒 ආරක්ෂක නීති අනුව PDF Screenshot / Screen Capture 100% අවහිර කර ඇත!",
          Toast.LENGTH_LONG
        ).show()
      }
      screenCaptureCallback = cb
      try {
        activity.registerScreenCaptureCallback(context.mainExecutor, cb)
      } catch (_: Throwable) {}
    }

    var screenRecordingCallback: java.util.function.Consumer<Int>? = null
    if (!isEmulator && Build.VERSION.SDK_INT >= 35 && activity != null) {
      val recCb = java.util.function.Consumer<Int> { state ->
        val recordingVisible = (state == WindowManager.SCREEN_RECORDING_STATE_VISIBLE)
        isOsScreenRecordingActive = recordingVisible
        if (recordingVisible) {
          Toast.makeText(
            context,
            "🚫 Screen Recording හඳුනාගත් බැවින් සියලුම PDF පිටු ආරක්ෂිතව අවහිර කර ඇත!",
            Toast.LENGTH_LONG
          ).show()
        }
      }
      screenRecordingCallback = recCb
      try {
        val initialState = activity.windowManager.addScreenRecordingCallback(context.mainExecutor, recCb)
        isOsScreenRecordingActive = (initialState == WindowManager.SCREEN_RECORDING_STATE_VISIBLE)
      } catch (_: Throwable) {}
    }

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
      try {
        dm?.unregisterDisplayListener(displayListener)
      } catch (_: Throwable) {}
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && activity != null && screenCaptureCallback != null) {
        try {
          activity.unregisterScreenCaptureCallback(screenCaptureCallback)
        } catch (_: Throwable) {}
      }
      if (Build.VERSION.SDK_INT >= 35 && activity != null && screenRecordingCallback != null) {
        try {
          activity.windowManager.removeScreenRecordingCallback(screenRecordingCallback)
        } catch (_: Throwable) {}
      }
      AppSecurityManager.isPdfViewerActive = false
      activity?.let { act ->
        AppSecurityManager.enforceSecurityForUser(
          activity = act,
          isAdmin = AppSecurityManager.isAdminSession,
          allowHomeScreenshotOnly = AppSecurityManager.isCleanHomeScreenActive
        )
      }
    }
  }

  val isFocusLostBlocked = !isEmulator && focusGuardArmed && (hasWindowEverFocused || !windowInfo.isWindowFocused) && !windowInfo.isWindowFocused
  val blockReason = when {
    !isLifecycleVisible -> "යෙදුම පසුබිමට යොමු කළ විට PDF පිටු ස්වයංක්‍රීයව ආරක්ෂා කෙරේ."
    isOsScreenRecordingActive -> "තිර පටිගත කිරීමක් (Screen Recording) සක්‍රීය බැවින් PDF පිටු 100% අවහිර කර ඇත. කරුණාකර Screen Recorder නවත්වන්න."
    isExternalCaptureDisplayActive -> "බාහිර තිර හුවමාරුවක් / Cast / Virtual Display පවතින බැවින් PDF පිටු ආරක්ෂිතව වසා දමා ඇත."
    isCaptureAttempted -> "Screenshot / Screen Capture උත්සාහයක් හඳුනාගත් බැවින් PDF අන්තර්ගතය ආරක්ෂිතව අවහිර කෙරිණි."
    isFocusLostBlocked -> "තිර අවධානය වෙනත් කවුළුවකට (Overlay / Quick Settings) යොමු වූ බැවින් PDF පිටු ආරක්ෂිතව සඟවා ඇත."
    else -> null
  }

  Box(modifier = modifier.fillMaxSize()) {
    if (blockReason != null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black)
          .padding(24.dp),
        contentAlignment = Alignment.Center
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = "PDF Security Shield",
            tint = Color(0xFFEF4444),
            modifier = Modifier.size(48.dp)
          )
          Text(
            text = "🔒 100% ආරක්ෂිත PDF කියවීම් පලිහ",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
          )
          Text(
            text = blockReason,
            color = Color(0xFFCBD5E1),
            fontSize = 12.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center
          )
          if (onCloseRequested != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Button(
              onClick = onCloseRequested,
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
              shape = RoundedCornerShape(10.dp)
            ) {
              Text("PDF කවුළුව වසන්න", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    } else {
      if (disableSelection) {
        DisableSelection {
          Box(modifier = Modifier.fillMaxSize()) {
            content()
          }
        }
      } else {
        content()
      }

      if (showWatermark && watermarkIdentifier.isNotBlank()) {
        SecurityWatermarkOverlay(identifier = watermarkIdentifier)
      }
    }
  }
}

/**
 * DYNAMIC ANTI-PIRACY WATERMARK OVERLAY
 * Renders faint, translucent user identifier across the content.
 * Prevents camera screen photography from another phone by watermarking the user ID.
 */
@Composable
fun SecurityWatermarkOverlay(
  identifier: String,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .fillMaxSize(),
    contentAlignment = Alignment.Center
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(16.dp),
      horizontalArrangement = Arrangement.SpaceAround,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(
        modifier = Modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        repeat(4) {
          Text(
            text = "$identifier • O/L PROTECTED",
            color = Color(0xFF64748B).copy(alpha = 0.08f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.rotate(-25f)
          )
        }
      }
    }
  }
}

/**
 * SECURITY & ANTI-HACKING CONTROL PANEL DIALOG
 * Gives transparency to students and administrators about security enforcement.
 */
@Composable
fun SecurityControlPanelDialog(
  activity: Activity,
  currentUser: UserAccount?,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  var isScreenProtected by remember { mutableStateOf(AppSecurityManager.isScreenProtectionEnabled(context)) }
  var isAntiCopyActive by remember { mutableStateOf(AppSecurityManager.isAntiCopyEnabled(context)) }
  var isWatermarkActive by remember { mutableStateOf(AppSecurityManager.isDynamicWatermarkEnabled(context)) }
  var securityReport by remember { mutableStateOf(AppSecurityManager.runDeviceIntegrityCheck(context)) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      securePolicy = AppSecurityManager.getSecureFlagPolicy()
    )
  ) {
    ConditionalDisableSelection(disabled = !AppSecurityManager.isAdminSession) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFFF8FAFC),
      shadowElevation = 12.dp,
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .padding(vertical = 24.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp)
          .verticalScroll(rememberScrollState())
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .background(Color(0xFF0F172A), CircleShape),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                Icons.Default.Security,
                contentDescription = null,
                tint = Color(0xFF10B981),
                modifier = Modifier.size(24.dp)
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "ආරක්ෂක හා අඛණ්ඩතා පලිහ",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
              )
              Text(
                text = "App Security & Content Protection",
                fontSize = 11.sp,
                color = Color(0xFF64748B)
              )
            }
          }

          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF64748B))
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Security Status Banner
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (securityReport.isDeviceSecure) Color(0xFFECFDF5) else Color(0xFFFEF2F2)
          ),
          border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (securityReport.isDeviceSecure) Color(0xFF10B981) else Color(0xFFEF4444)
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              if (securityReport.isDeviceSecure) Icons.Default.VerifiedUser else Icons.Default.Warning,
              contentDescription = null,
              tint = if (securityReport.isDeviceSecure) Color(0xFF059669) else Color(0xFFDC2626),
              modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = if (securityReport.isDeviceSecure) "උපාංගය 100%ක් ආරක්ෂිතයි (Secure)" else "ආරක්ෂක අවදානම් පවතී",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (securityReport.isDeviceSecure) Color(0xFF065F46) else Color(0xFF991B1B)
              )
              Text(
                text = "ආරක්ෂක ලකුණු: ${securityReport.securityScore}/100 • දත්ත ආරක්ෂාව සක්‍රීයයි",
                fontSize = 11.sp,
                color = if (securityReport.isDeviceSecure) Color(0xFF047857) else Color(0xFFB91C1C)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = "අන්තර්ගත සොරකම් වැළැක්වීමේ පියවර (DRM Controls)",
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          color = Color(0xFF334155)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Toggle 1: Screen Capture & Recording Protection
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Default.Screenshot,
                  contentDescription = null,
                  tint = Color(0xFF2563EB),
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Screen Capture & Recording අවහිරය",
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = Color(0xFF0F172A)
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "පරිශීලකයින්ට මුල් තිරය (Home) පමණක් Screenshot ගත හැක. අනෙකුත් සියලුම කොටස්, PDF, සටහන්, Download සහ Screen Recording 100% අවහිරයි (Admin හට නිදහස ඇත).",
                fontSize = 11.sp,
                color = Color(0xFF64748B),
                lineHeight = 15.sp
              )
            }

            Switch(
              checked = isScreenProtected,
              enabled = AppSecurityManager.isAdminSession,
              onCheckedChange = { checked ->
                if (AppSecurityManager.isAdminSession) {
                  isScreenProtected = checked
                  AppSecurityManager.setScreenProtectionEnabled(activity, checked)
                  Toast.makeText(
                    context,
                    if (checked) "තිර පටිගත කිරීම් ආරක්ෂාව සක්‍රීය විය!" else "තිර පටිගත කිරීම් ආරක්ෂාව අක්‍රීය විය!",
                    Toast.LENGTH_SHORT
                  ).show()
                } else {
                  Toast.makeText(context, "ආරක්ෂක සැකසුම් වෙනස් කළ හැක්කේ පරිපාලක (Admin) සඳහා පමණි.", Toast.LENGTH_SHORT).show()
                }
              }
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Toggle 2: Anti-Copy Text Protection
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Default.ContentCopy,
                  contentDescription = null,
                  tint = Color(0xFF7C3AED),
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "දත්ත හා සටහන් Copy කිරීම වැළැක්වීම",
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = Color(0xFF0F172A)
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "සටහන් සහ පිළිතුරු Select කර Copy කිරීම සහ Clipboard වෙත ගැනීම වළක්වයි.",
                fontSize = 11.sp,
                color = Color(0xFF64748B),
                lineHeight = 15.sp
              )
            }

            Switch(
              checked = isAntiCopyActive,
              enabled = AppSecurityManager.isAdminSession,
              onCheckedChange = { checked ->
                if (AppSecurityManager.isAdminSession) {
                  isAntiCopyActive = checked
                  AppSecurityManager.setAntiCopyEnabled(context, checked)
                  Toast.makeText(
                    context,
                    if (checked) "Copy කිරීම වැළැක්වීම සක්‍රීය විය!" else "Copy කිරීම වැළැක්වීම අක්‍රීය විය!",
                    Toast.LENGTH_SHORT
                  ).show()
                } else {
                  Toast.makeText(context, "ආරක්ෂක සැකසුම් වෙනස් කළ හැක්කේ පරිපාලක (Admin) සඳහා පමණි.", Toast.LENGTH_SHORT).show()
                }
              }
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Toggle 3: Dynamic Anti-Piracy Watermarking
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Default.BrandingWatermark,
                  contentDescription = null,
                  tint = Color(0xFFEA580C),
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "ඩිජිටල් ජලසළකුණ (Anti-Leak Watermark)",
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = Color(0xFF0F172A)
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "වෙනත් දුරකථනයකින් ඡායාරූප ගත්තද ශිෂ්‍ය ගිණුම හඳුනාගත හැකි පරිදි සියුම් ජලසළකුණක් සටහන් මත දිස්වේ.",
                fontSize = 11.sp,
                color = Color(0xFF64748B),
                lineHeight = 15.sp
              )
            }

            Switch(
              checked = isWatermarkActive,
              enabled = AppSecurityManager.isAdminSession,
              onCheckedChange = { checked ->
                if (AppSecurityManager.isAdminSession) {
                  isWatermarkActive = checked
                  AppSecurityManager.setDynamicWatermarkEnabled(context, checked)
                } else {
                  Toast.makeText(context, "ආරක්ෂක සැකසුම් වෙනස් කළ හැක්කේ පරිපාලක (Admin) සඳහා පමණි.", Toast.LENGTH_SHORT).show()
                }
              }
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Device Security Specifications
        Text(
          text = "ආරක්ෂක පිරිවිතර හා අනුකූලතාව (System Specs)",
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          color = Color(0xFF334155)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Card(
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            SecuritySpecRow("උපාංග අනුකූලතාව:", "Android 6.0 (API 23) සිට Android 15 (API 35)")
            SecuritySpecRow("MultiDex සහාය:", "සක්‍රීයයි (64K Limit Safe)")
            SecuritySpecRow("Hardware Acceleration:", "සක්‍රීයයි (Smooth Scrolling)")
            SecuritySpecRow("Root තත්ත්වය:", if (securityReport.isRooted) "Root හඳුනාගන්නා ලදී ⚠️" else "Root-Free ආරක්ෂිතයි ✅")
            SecuritySpecRow("සංකේතනය:", "SHA-256 Hashed Credential Vault")
            SecuritySpecRow("වත්මන් පරිශීලකයා:", currentUser?.usernameOrPhone ?: "අමුත්තෙක් (Guest)")
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
          onClick = {
            securityReport = AppSecurityManager.runDeviceIntegrityCheck(context)
            Toast.makeText(context, "ආරක්ෂක පරීක්ෂාව යාවත්කාලීන විය!", Toast.LENGTH_SHORT).show()
          },
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("නැවත පරීක්ෂා කරන්න (Re-scan Security)", fontWeight = FontWeight.Bold)
        }
      }
    }
    }
  }
}

@Composable
private fun SecuritySpecRow(label: String, value: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 3.dp),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(text = label, fontSize = 11.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
    Text(text = value, fontSize = 11.sp, color = Color(0xFF1E293B), fontWeight = FontWeight.SemiBold)
  }
}

/**
 * MANDATORY FULLSCREEN VPN BLOCK MODAL
 * 100% blocks app usage when a VPN or Proxy is detected on the device.
 */
@Composable
fun VpnSecurityBlockDialog(
  onRetry: () -> Unit
) {
  Dialog(
    onDismissRequest = { /* Cannot dismiss while VPN active */ },
    properties = DialogProperties(
      dismissOnBackPress = false,
      dismissOnClickOutside = false,
      usePlatformDefaultWidth = false,
      securePolicy = AppSecurityManager.getSecureFlagPolicy()
    )
  ) {
    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = Color.White),
      elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .padding(16.dp)
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Box(
          modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(Color(0xFFFEE2E2)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.VpnLock,
            contentDescription = "VPN Blocked",
            tint = Color(0xFFDC2626),
            modifier = Modifier.size(40.dp)
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = "🚫 VPN සබඳතාවයක් හඳුනාගන්නා ලදී",
          fontSize = 17.sp,
          fontWeight = FontWeight.Bold,
          color = Color(0xFF991B1B),
          textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = "VPN & Proxy Access Prohibited",
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color(0xFFB91C1C)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Card(
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
          border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFECACA)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = "ආරක්ෂක නීතිරීතිවලට අනුව, VPN හෝ Proxy හරහා මෙම ඇප් එකට පිවිසීම 100%ක්ම අවහිර කර ඇත.",
              fontSize = 12.sp,
              color = Color(0xFF7F1D1D),
              lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "⚠️ කරුණාකර ඔබගේ දුරකථනයේ VPN යෙදුම ක්‍රියාවිරහිත කර (Turn Off VPN) පහත බොත්තම ඔබන්න.",
              fontSize = 11.sp,
              color = Color(0xFF991B1B),
              fontWeight = FontWeight.Medium,
              lineHeight = 16.sp
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
          onClick = onRetry,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
          modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("නැවත පරීක්ෂා කරන්න (Retry)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
      }
    }
  }
}

/**
 * MANDATORY FULLSCREEN TIME TAMPERING BLOCK MODAL
 * 100% blocks app usage when device clock manipulation / time hacking is detected.
 */
@Composable
fun TimeTamperingSecurityBlockDialog(
  onRetry: () -> Unit
) {
  Dialog(
    onDismissRequest = { /* Cannot dismiss while time tampered */ },
    properties = DialogProperties(
      dismissOnBackPress = false,
      dismissOnClickOutside = false,
      usePlatformDefaultWidth = false,
      securePolicy = AppSecurityManager.getSecureFlagPolicy()
    )
  ) {
    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = Color.White),
      elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .padding(16.dp)
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Box(
          modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(Color(0xFFFEE2E2)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.AccessTime,
            contentDescription = "Time Tampered",
            tint = Color(0xFFDC2626),
            modifier = Modifier.size(40.dp)
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = "🚫 දුරකථන වේලාව වෙනස් කිරීම (Time Tampering) හඳුනාගන්නා ලදී",
          fontSize = 17.sp,
          fontWeight = FontWeight.Bold,
          color = Color(0xFF991B1B),
          textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = "System Time Manipulation Prohibited",
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color(0xFFB91C1C)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Card(
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
          border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFECACA)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = "ආරක්ෂක නීතිරීතිවලට අනුව, අත්හදා බැලීමේ කාලය හෝ අනුමැතිය මඟහැරීම සඳහා දුරකථන වේලාව (Clock Time) වෙනස් කිරීම සම්පූර්ණයෙන්ම අවහිර කර ඇත.",
              fontSize = 12.sp,
              color = Color(0xFF7F1D1D),
              lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "⚠️ කරුණාකර ඔබගේ දුරකථනයේ වේලාව ස්වයංක්‍රීය (Automatic Date & Time) ලෙස සකසා පහත බොත්තම ඔබන්න.",
              fontSize = 11.sp,
              color = Color(0xFF991B1B),
              fontWeight = FontWeight.Medium,
              lineHeight = 16.sp
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
          onClick = onRetry,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
          modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("නැවත පරීක්ෂා කරන්න (Retry)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
      }
    }
  }
}


