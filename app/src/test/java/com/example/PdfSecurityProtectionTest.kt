package com.example

import android.view.Display
import androidx.compose.ui.window.SecureFlagPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PdfSecurityProtectionTest {

  private var prevAdminSession = false
  private var prevPdfActive = false

  @Before
  fun setUp() {
    prevAdminSession = AppSecurityManager.isAdminSession
    prevPdfActive = AppSecurityManager.isPdfViewerActive
    AppSecurityManager.isAdminSession = false
    AppSecurityManager.isPdfViewerActive = false
  }

  @After
  fun tearDown() {
    AppSecurityManager.isAdminSession = prevAdminSession
    AppSecurityManager.isPdfViewerActive = prevPdfActive
  }

  @Test
  fun pdfSecureFlagPolicy_enforcesSecureOnForAllPhysicalUsersEvenAdmin() {
    AppSecurityManager.isAdminSession = false
    assertEquals(
      SecureFlagPolicy.SecureOn,
      AppSecurityManager.getPdfSecureFlagPolicy(isEmulator = false)
    )

    // Even when an admin/owner opens a PDF on a real phone, FLAG_SECURE remains locked ON
    AppSecurityManager.isAdminSession = true
    assertEquals(
      SecureFlagPolicy.SecureOn,
      AppSecurityManager.getPdfSecureFlagPolicy(isEmulator = false)
    )

    // Only cloud preview emulators bypass FLAG_SECURE so the streaming emulator stays visible
    assertEquals(
      SecureFlagPolicy.SecureOff,
      AppSecurityManager.getPdfSecureFlagPolicy(isEmulator = true)
    )
  }

  @Test
  fun shouldBlockPdfCaptureOnDisplay_blocksExternalAndVirtualCaptureDisplays() {
    // Primary built-in display is allowed
    assertFalse(
      AppSecurityManager.shouldBlockPdfCaptureOnDisplay(
        displayId = Display.DEFAULT_DISPLAY,
        defaultDisplayId = Display.DEFAULT_DISPLAY,
        displayState = Display.STATE_ON,
        displayFlags = 0,
        displayName = "Built-in Screen"
      )
    )

    // Turned-off secondary display is harmless
    assertFalse(
      AppSecurityManager.shouldBlockPdfCaptureOnDisplay(
        displayId = 2,
        defaultDisplayId = Display.DEFAULT_DISPLAY,
        displayState = Display.STATE_OFF,
        displayFlags = Display.FLAG_PRESENTATION,
        displayName = "Wireless Display"
      )
    )

    // Hardware-protected HDCP/Secure external display is allowed
    assertFalse(
      AppSecurityManager.shouldBlockPdfCaptureOnDisplay(
        displayId = 3,
        defaultDisplayId = Display.DEFAULT_DISPLAY,
        displayState = Display.STATE_ON,
        displayFlags = Display.FLAG_SECURE or Display.FLAG_PRESENTATION,
        displayName = "Encrypted HDMI"
      )
    )

    // Unsecure presentation / HDMI mirror display MUST block PDF pages
    assertTrue(
      AppSecurityManager.shouldBlockPdfCaptureOnDisplay(
        displayId = 4,
        defaultDisplayId = Display.DEFAULT_DISPLAY,
        displayState = Display.STATE_ON,
        displayFlags = Display.FLAG_PRESENTATION,
        displayName = "HDMI Mirror"
      )
    )

    // Public non-secure virtual display (e.g. MediaProjection / Cast) MUST block PDF pages
    assertTrue(
      AppSecurityManager.shouldBlockPdfCaptureOnDisplay(
        displayId = 5,
        defaultDisplayId = Display.DEFAULT_DISPLAY,
        displayState = Display.STATE_ON,
        displayFlags = 0,
        displayName = "Overlay"
      )
    )

    // Private virtual display named after screen recording/mirroring/scrcpy MUST block PDF pages
    listOf(
      "ScreenRecordVirtualDisplay",
      "WifiMirrorDisplay",
      "Chromecast Session",
      "scrcpy-display",
      "MediaProjectionDisplay",
      "VirtualCapture"
    ).forEach { suspiciousName ->
      assertTrue(
        "Expected display '$suspiciousName' to trigger PDF blackout",
        AppSecurityManager.shouldBlockPdfCaptureOnDisplay(
          displayId = 6,
          defaultDisplayId = Display.DEFAULT_DISPLAY,
          displayState = Display.STATE_ON,
          displayFlags = Display.FLAG_PRIVATE,
          displayName = suspiciousName
        )
      )
    }
  }

  @Test
  fun pdfWebViewAntiCaptureJs_hardensSelectionPrintDownloadAndPopoutControls() {
    val js = AppSecurityManager.getPdfWebViewAntiCaptureJs()
    assertTrue(js.contains("@media print"))
    assertTrue(js.contains("window.print"))
    assertTrue(js.contains("contextmenu"))
    assertTrue(js.contains("copy"))
    assertTrue(js.contains("cut"))
    assertTrue(js.contains("selectstart"))
    assertTrue(js.contains("dragstart"))
    assertTrue(js.contains("printscreen"))
    assertTrue(js.contains("Pop-out"))
    assertTrue(js.contains("Download"))
    assertTrue(js.contains("Print"))
  }
}
