package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.ui.theme.EyeCareThemeMode
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.net.CookieHandler
import java.net.CookieManager
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Metadata describing a PDF viewer request so the cache helper can strictly verify
 * whether it belongs ONLY to a Grade 10 or Grade 11 Subject PDF ("PDF බලන්න").
 */
data class SubjectPdfCacheRequest(
  val grade: String,
  val subject: String,
  val pdfUri: String,
  val isSubjectPdfViewer: Boolean,
  val sourceSection: String = Grade10And11SubjectPdfCache.SOURCE_SUBJECT_CONTENT
)

sealed class PdfCacheResolutionResult {
  data class CachedHit(val file: File) : PdfCacheResolutionResult()
  data class FetchedAndCached(val file: File) : PdfCacheResolutionResult()
  data object NotEligible : PdfCacheResolutionResult()
  data class NonPdfFallback(val reason: String) : PdfCacheResolutionResult()
  data class OfflineOrFetchError(val message: String) : PdfCacheResolutionResult()
}

/**
 * Dedicated offline PDF cache STRICTLY isolated to Grade 10 & Grade 11 Subject PDFs
 * opened via the Subject Content PDF viewer ("PDF බලන්න").
 *
 * Cache store directory: <filesDir>/grade-10-11-subject-pdfs-v1
 */
object Grade10And11SubjectPdfCache {

  const val CACHE_STORE_NAME = "grade-10-11-subject-pdfs-v1"
  const val SOURCE_SUBJECT_CONTENT = "SUBJECT_CONTENT"

  private val ALLOWED_GRADES = setOf("10", "11")
  private val DISALLOWED_SUBJECT_MARKERS = setOf(
    "ALL",
    "LIVE_DAILY_QUIZ",
    "MCQ",
    "MCQS",
    "QUIZ",
    "FLASHCARDS",
    "FEATURES_HUB",
    "PROGRESS",
    "FORMULAS",
    "AI_TUTOR",
    "ADMIN_PANEL",
    "EXTERNAL"
  )
  private val BUNDLED_READER_TOKENS = setOf(
    "sandu_theory_100_pages_reader",
    "sandu_commerce_theory_reader",
    "sinhala_vichara_dhara_30_pages_reader",
    "science_diagrams_11_pages_reader"
  )

  private val PDF_MAGIC_BYTES = byteArrayOf('%'.code.toByte(), 'P'.code.toByte(), 'D'.code.toByte(), 'F'.code.toByte(), '-'.code.toByte())
  private const val MAX_PDF_SIZE_BYTES = 64 * 1024 * 1024 // 64 MB safety cap

  fun getCacheStoreDir(context: Context): File = File(context.filesDir, CACHE_STORE_NAME)

  fun createSubjectPdfRequest(
    grade: String,
    subject: String,
    pdfUri: String?,
    isSubjectPdfViewer: Boolean
  ): SubjectPdfCacheRequest {
    return SubjectPdfCacheRequest(
      grade = grade,
      subject = subject,
      pdfUri = pdfUri.orEmpty(),
      isSubjectPdfViewer = isSubjectPdfViewer,
      sourceSection = SOURCE_SUBJECT_CONTENT
    )
  }

  /**
   * Normalizes grade strictly to "10" or "11". Returns null for any other grade
   * (e.g. 6, 7, 8, 9, 12), combined strings ("10 & 11"), or non-grade values.
   */
  fun normalizeAllowedGrade(rawGrade: String): String? {
    val trimmed = rawGrade.trim()
    if (trimmed.isBlank()) return null

    if (trimmed == "10") return "10"
    if (trimmed == "11") return "11"

    val has10 = Regex("""(^|[^0-9])10([^0-9]|$)""").containsMatchIn(trimmed)
    val has11 = Regex("""(^|[^0-9])11([^0-9]|$)""").containsMatchIn(trimmed)
    if (has10 && has11) return null

    return when {
      has10 && (trimmed.contains("ශ්‍රේණිය") || trimmed.contains("Grade", ignoreCase = true)) -> "10"
      has11 && (trimmed.contains("ශ්‍රේණිය") || trimmed.contains("Grade", ignoreCase = true)) -> "11"
      else -> null
    }
  }

  /**
   * Central strict guard enforced BEFORE any cache read or cache write.
   * Ensures ONLY Grade 10 and Grade 11 Subject PDFs opened from the Subject Content
   * PDF viewer can access `grade-10-11-subject-pdfs-v1`.
   */
  fun isEligibleForSubjectPdfCache(request: SubjectPdfCacheRequest): Boolean {
    if (!request.isSubjectPdfViewer) return false
    if (request.sourceSection != SOURCE_SUBJECT_CONTENT) return false

    val normalizedGrade = normalizeAllowedGrade(request.grade) ?: return false
    if (normalizedGrade !in ALLOWED_GRADES) return false

    val cleanSubject = request.subject.trim()
    if (cleanSubject.isBlank()) return false
    if (cleanSubject.uppercase() in DISALLOWED_SUBJECT_MARKERS) return false

    val cleanUri = request.pdfUri.trim()
    if (cleanUri.isBlank()) return false
    if (cleanUri in BUNDLED_READER_TOKENS) return false
    if (BUNDLED_READER_TOKENS.any { cleanUri.contains(it, ignoreCase = true) }) return false

    val lower = cleanUri.lowercase()
    val hasSupportedScheme =
      lower.startsWith("https://") ||
        lower.startsWith("http://") ||
        lower.startsWith("content://") ||
        lower.startsWith("file://") ||
        lower.contains("drive.google.com")
    return hasSupportedScheme
  }

  fun extractGoogleDriveFileId(rawUrl: String): String? {
    val cleanUrl = rawUrl.trim()
    if (cleanUrl.isBlank()) return null
    Regex("""drive\.google\.com/file/d/([a-zA-Z0-9_-]+)""").find(cleanUrl)?.let {
      return it.groupValues[1]
    }
    if (cleanUrl.contains("drive.google.com", ignoreCase = true) ||
      cleanUrl.contains("drive.usercontent.google.com", ignoreCase = true)
    ) {
      Regex("""[?&]id=([a-zA-Z0-9_-]+)""").find(cleanUrl)?.let {
        return it.groupValues[1]
      }
    }
    return null
  }

  fun canonicalizePdfUri(rawUri: String): String {
    val strippedFragment = rawUri.trim().substringBefore("#")
    val driveId = extractGoogleDriveFileId(strippedFragment)
    if (!driveId.isNullOrBlank()) {
      return "gdrive:$driveId"
    }
    return strippedFragment
  }

  fun resolveCandidateDownloadUrls(rawUrl: String): List<String> {
    val stripped = rawUrl.trim().substringBefore("#")
    val driveId = extractGoogleDriveFileId(stripped)
    if (!driveId.isNullOrBlank()) {
      return listOf(
        "https://drive.google.com/uc?export=download&id=$driveId",
        "https://drive.usercontent.google.com/download?id=$driveId&export=download&confirm=t"
      )
    }
    val normalized = if (stripped.startsWith("http://") || stripped.startsWith("https://")) {
      stripped
    } else {
      "https://$stripped"
    }
    return listOf(normalized)
  }

  fun buildCacheFile(cacheStoreDir: File, request: SubjectPdfCacheRequest): File? {
    if (!isEligibleForSubjectPdfCache(request)) return null
    val normalizedGrade = normalizeAllowedGrade(request.grade) ?: return null
    val normalizedSubject = request.subject.trim().lowercase()
    val canonicalUri = canonicalizePdfUri(request.pdfUri)
    val keyMaterial = "$normalizedGrade|$normalizedSubject|$canonicalUri"
    val digest = MessageDigest.getInstance("SHA-256")
      .digest(keyMaterial.toByteArray(Charsets.UTF_8))
      .joinToString("") { "%02x".format(it) }
      .take(40)
    return File(cacheStoreDir, "g${normalizedGrade}_$digest.pdf")
  }

  fun isValidPdfBytes(bytes: ByteArray): Boolean {
    if (bytes.size < PDF_MAGIC_BYTES.size) return false
    val searchLimit = minOf(bytes.size - PDF_MAGIC_BYTES.size, 1024)
    for (offset in 0..searchLimit) {
      var matched = true
      for (i in PDF_MAGIC_BYTES.indices) {
        if (bytes[offset + i] != PDF_MAGIC_BYTES[i]) {
          matched = false
          break
        }
      }
      if (matched) return true
    }
    return false
  }

  fun isValidPdfFile(file: File): Boolean {
    if (!file.exists() || !file.isFile || file.length() < PDF_MAGIC_BYTES.size) return false
    return try {
      val header = ByteArray(minOf(file.length().toInt(), 1024))
      FileInputStream(file).use { input ->
        val read = input.read(header)
        if (read < PDF_MAGIC_BYTES.size) return false
        isValidPdfBytes(header.copyOf(read))
      }
    } catch (_: Throwable) {
      false
    }
  }

  /**
   * Guarded cache read: returns cached File ONLY when request passes
   * [isEligibleForSubjectPdfCache] and the file in `grade-10-11-subject-pdfs-v1` is a valid PDF.
   */
  fun getCachedPdfIfEligible(cacheStoreDir: File, request: SubjectPdfCacheRequest): File? {
    if (!isEligibleForSubjectPdfCache(request)) return null
    val targetFile = buildCacheFile(cacheStoreDir, request) ?: return null
    return if (isValidPdfFile(targetFile)) targetFile else null
  }

  /**
   * Guarded cache write: writes PDF bytes atomically into `grade-10-11-subject-pdfs-v1`
   * ONLY when request passes [isEligibleForSubjectPdfCache] and bytes are a valid PDF.
   */
  fun writePdfBytesIfEligible(
    cacheStoreDir: File,
    request: SubjectPdfCacheRequest,
    bytes: ByteArray
  ): File? {
    if (!isEligibleForSubjectPdfCache(request)) return null
    if (!isValidPdfBytes(bytes)) return null

    val targetFile = buildCacheFile(cacheStoreDir, request) ?: return null
    if (!cacheStoreDir.exists() && !cacheStoreDir.mkdirs()) {
      return null
    }

    val tmpFile = File(cacheStoreDir, "${targetFile.name}.tmp")
    return try {
      FileOutputStream(tmpFile).use { out ->
        out.write(bytes)
        out.fd.sync()
      }
      if (targetFile.exists()) {
        targetFile.delete()
      }
      if (tmpFile.renameTo(targetFile)) {
        targetFile
      } else {
        FileOutputStream(targetFile).use { out ->
          out.write(bytes)
        }
        tmpFile.delete()
        if (isValidPdfFile(targetFile)) targetFile else null
      }
    } catch (_: Throwable) {
      tmpFile.delete()
      null
    }
  }

  suspend fun resolveOrFetchSubjectPdf(
    context: Context,
    request: SubjectPdfCacheRequest
  ): PdfCacheResolutionResult = withContext(Dispatchers.IO) {
    resolveOrFetchSubjectPdfInternal(
      cacheStoreDir = getCacheStoreDir(context),
      request = request,
      localStreamOpener = { uriString ->
        val parsed = Uri.parse(uriString)
        when (parsed.scheme?.lowercase()) {
          "content" -> context.contentResolver.openInputStream(parsed)
          "file" -> parsed.path?.let { FileInputStream(File(it)) }
          else -> null
        }
      },
      httpFetcher = { candidateUrls -> fetchPdfBytesOverHttp(candidateUrls) }
    )
  }

  internal sealed class HttpFetchOutcome {
    data class PdfBytes(val bytes: ByteArray) : HttpFetchOutcome()
    data class NonPdfContent(val reason: String) : HttpFetchOutcome()
    data class NetworkError(val message: String) : HttpFetchOutcome()
  }

  internal fun resolveOrFetchSubjectPdfInternal(
    cacheStoreDir: File,
    request: SubjectPdfCacheRequest,
    localStreamOpener: (String) -> InputStream?,
    httpFetcher: (List<String>) -> HttpFetchOutcome
  ): PdfCacheResolutionResult {
    // 1. Strict Grade 10 & Grade 11 Subject PDF gate before ANY cache read or write
    if (!isEligibleForSubjectPdfCache(request)) {
      return PdfCacheResolutionResult.NotEligible
    }

    // 2. Cache-first lookup in grade-10-11-subject-pdfs-v1 (opens offline immediately)
    val cachedFile = getCachedPdfIfEligible(cacheStoreDir, request)
    if (cachedFile != null) {
      return PdfCacheResolutionResult.CachedHit(cachedFile)
    }

    // 3. Not cached yet -> fetch from local URI or network and save a copy in grade-10-11-subject-pdfs-v1
    val trimmedUri = request.pdfUri.trim()
    if (trimmedUri.startsWith("content://", ignoreCase = true) || trimmedUri.startsWith("file://", ignoreCase = true)) {
      return try {
        val bytes = localStreamOpener(trimmedUri)?.use { readBoundedBytes(it) }
        if (bytes != null && isValidPdfBytes(bytes)) {
          val saved = writePdfBytesIfEligible(cacheStoreDir, request, bytes)
          if (saved != null) {
            PdfCacheResolutionResult.FetchedAndCached(saved)
          } else {
            PdfCacheResolutionResult.OfflineOrFetchError("PDF ගොනුව Offline සඳහා සුරැකීම අසාර්ථක විය.")
          }
        } else {
          PdfCacheResolutionResult.OfflineOrFetchError("වලංගු PDF ගොනුවක් කියවීමට නොහැකි විය.")
        }
      } catch (e: Throwable) {
        PdfCacheResolutionResult.OfflineOrFetchError(e.message ?: "PDF ගොනුව කියවීමේ දෝෂයකි.")
      }
    }

    val candidateUrls = resolveCandidateDownloadUrls(trimmedUri)
    return when (val fetchResult = httpFetcher(candidateUrls)) {
      is HttpFetchOutcome.PdfBytes -> {
        val saved = writePdfBytesIfEligible(cacheStoreDir, request, fetchResult.bytes)
        if (saved != null) {
          PdfCacheResolutionResult.FetchedAndCached(saved)
        } else {
          PdfCacheResolutionResult.OfflineOrFetchError("PDF ගොනුව Offline cache වෙත සුරැකීම අසාර්ථක විය.")
        }
      }
      is HttpFetchOutcome.NonPdfContent -> PdfCacheResolutionResult.NonPdfFallback(fetchResult.reason)
      is HttpFetchOutcome.NetworkError -> PdfCacheResolutionResult.OfflineOrFetchError(fetchResult.message)
    }
  }

  private fun readBoundedBytes(input: InputStream): ByteArray {
    val buffer = ByteArray(16 * 1024)
    val output = ByteArrayOutputStream()
    var total = 0
    while (true) {
      val read = input.read(buffer)
      if (read <= 0) break
      total += read
      if (total > MAX_PDF_SIZE_BYTES) {
        throw IllegalStateException("PDF file exceeds max cache limit ($MAX_PDF_SIZE_BYTES bytes)")
      }
      output.write(buffer, 0, read)
    }
    return output.toByteArray()
  }

  private fun fetchPdfBytesOverHttp(candidateUrls: List<String>): HttpFetchOutcome {
    var lastError = "අන්තර්ජාල සම්බන්ධතාවය පරීක්ෂා කරන්න."
    var sawNonPdfHtml = false

    for (initialUrl in candidateUrls) {
      try {
        val cookieManager = CookieManager()
        val outcome = executeHttpPdfGetWithRedirects(initialUrl, cookieManager, depth = 0)
        when (outcome) {
          is HttpFetchOutcome.PdfBytes -> return outcome
          is HttpFetchOutcome.NonPdfContent -> sawNonPdfHtml = true
          is HttpFetchOutcome.NetworkError -> lastError = outcome.message
        }
      } catch (e: Throwable) {
        lastError = e.message ?: lastError
      }
    }

    return if (sawNonPdfHtml) {
      HttpFetchOutcome.NonPdfContent("Online WebViewer fallback required")
    } else {
      HttpFetchOutcome.NetworkError(lastError)
    }
  }

  private fun executeHttpPdfGetWithRedirects(
    urlString: String,
    cookieManager: CookieManager,
    depth: Int
  ): HttpFetchOutcome {
    if (depth > 6) {
      return HttpFetchOutcome.NetworkError("Too many redirects while downloading PDF")
    }

    val url = URL(urlString)
    val connection = (url.openConnection() as HttpURLConnection).apply {
      instanceFollowRedirects = false
      connectTimeout = 15_000
      readTimeout = 30_000
      requestMethod = "GET"
      setRequestProperty("User-Agent", "Mozilla/5.0 (Android) StudyAppPdfCache/1.0")
      val cookies = cookieManager.cookieStore.cookies
      if (cookies.isNotEmpty()) {
        setRequestProperty("Cookie", cookies.joinToString("; ") { "${it.name}=${it.value}" })
      }
    }

    return try {
      val status = connection.responseCode
      // Persist any response cookies for Google Drive confirm flows
      connection.headerFields["Set-Cookie"]?.forEach { rawCookie ->
        try {
          val parsed = java.net.HttpCookie.parse(rawCookie)
          parsed.forEach { cookieManager.cookieStore.add(url.toURI(), it) }
        } catch (_: Throwable) {}
      }

      if (status in 300..399) {
        val location = connection.getHeaderField("Location")
        if (!location.isNullOrBlank()) {
          val resolved = URL(url, location).toString()
          return executeHttpPdfGetWithRedirects(resolved, cookieManager, depth + 1)
        }
      }

      if (status !in 200..299) {
        return HttpFetchOutcome.NetworkError("HTTP $status")
      }

      val bytes = connection.inputStream.use { readBoundedBytes(it) }
      if (isValidPdfBytes(bytes)) {
        return HttpFetchOutcome.PdfBytes(bytes)
      }

      val contentType = connection.contentType.orEmpty().lowercase()
      if (contentType.contains("text/html") || bytes.take(64).toByteArray().decodeToString().contains("<html", ignoreCase = true)) {
        val html = bytes.decodeToString()
        val driveConfirmUrl = extractGoogleDriveConfirmUrl(html, urlString)
        if (driveConfirmUrl != null && depth < 5) {
          return executeHttpPdfGetWithRedirects(driveConfirmUrl, cookieManager, depth + 1)
        }
        return HttpFetchOutcome.NonPdfContent("HTML response instead of binary PDF")
      }

      HttpFetchOutcome.NonPdfContent("Unsupported content-type: $contentType")
    } finally {
      connection.disconnect()
    }
  }

  internal fun extractGoogleDriveConfirmUrl(html: String, baseUrl: String): String? {
    // Handle Google Drive virus scan confirmation form/link
    val actionMatch = Regex("""action="([^"]+)"""").find(html)
    val idMatch = Regex("""name="id"\s+value="([^"]+)"""").find(html)
    val uuidMatch = Regex("""name="uuid"\s+value="([^"]+)"""").find(html)
    val confirmMatch = Regex("""name="confirm"\s+value="([^"]+)"""").find(html)
      ?: Regex("""confirm=([a-zA-Z0-9_-]+)""").find(html)

    if (actionMatch != null && idMatch != null) {
      val action = actionMatch.groupValues[1].replace("&amp;", "&")
      val id = idMatch.groupValues[1]
      val confirm = confirmMatch?.groupValues?.getOrNull(1) ?: "t"
      val uuidPart = uuidMatch?.groupValues?.getOrNull(1)?.let { "&uuid=$it" } ?: ""
      val sep = if (action.contains("?")) "&" else "?"
      return "${action}${sep}id=$id&export=download&confirm=$confirm$uuidPart"
    }

    val confirmToken = confirmMatch?.groupValues?.getOrNull(1) ?: return null
    val fileId = extractGoogleDriveFileId(baseUrl) ?: return null
    return "https://drive.usercontent.google.com/download?id=$fileId&export=download&confirm=$confirmToken"
  }
}

@Composable
fun Grade10And11OfflinePdfView(
  pdfFile: File,
  fromCache: Boolean,
  eyeCareMode: EyeCareThemeMode,
  zoomScale: Float,
  modifier: Modifier = Modifier
) {
  val density = LocalDensity.current

  PdfScreenSecurityGuard(
    modifier = modifier,
    showWatermark = false,
    disableSelection = true
  ) {
  val pdfHandle = remember(pdfFile.absolutePath) {
    try {
      val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
      val renderer = PdfRenderer(pfd)
      Triple(pfd, renderer, Mutex())
    } catch (_: Throwable) {
      null
    }
  }

  DisposableEffect(pdfFile.absolutePath) {
    onDispose {
      try {
        pdfHandle?.second?.close()
      } catch (_: Throwable) {}
      try {
        pdfHandle?.first?.close()
      } catch (_: Throwable) {}
    }
  }

  if (pdfHandle == null) {
    Box(
      modifier = Modifier.fillMaxSize().padding(24.dp),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = "PDF ගොනුව විවෘත කිරීමට නොහැකි විය.",
        color = Color(0xFFDC2626),
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        textAlign = TextAlign.Center
      )
    }
    return@PdfScreenSecurityGuard
  }

  val (_, renderer, renderMutex) = pdfHandle
  val pageCount = remember(pdfFile.absolutePath) { renderer.pageCount }
  val eyeCareFilter = remember(eyeCareMode) {
    when (eyeCareMode) {
      EyeCareThemeMode.LIGHT -> null
      EyeCareThemeMode.SEPIA -> ColorFilter.colorMatrix(
        ColorMatrix(
          floatArrayOf(
            0.94f, 0f, 0f, 0f, 8f,
            0f, 0.89f, 0f, 0f, 4f,
            0f, 0f, 0.76f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
          )
        )
      )
      EyeCareThemeMode.DARK -> ColorFilter.colorMatrix(
        ColorMatrix(
          floatArrayOf(
            -0.88f, 0f, 0f, 0f, 235f,
            0f, -0.88f, 0f, 0f, 235f,
            0f, 0f, -0.88f, 0f, 235f,
            0f, 0f, 0f, 1f, 0f
          )
        )
      )
      EyeCareThemeMode.BLUE_LIGHT_SHIELD -> ColorFilter.colorMatrix(
        ColorMatrix(
          floatArrayOf(
            0.95f, 0f, 0f, 0f, 0f,
            0f, 0.88f, 0f, 0f, 0f,
            0f, 0f, 0.72f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
          )
        )
      )
    }
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .testTag("grade_10_11_offline_pdf_renderer")
  ) {
    val baseWidthPx = with(density) { maxWidth.toPx().toInt().coerceAtLeast(360) }
    val targetRenderWidthPx = (baseWidthPx * zoomScale.coerceIn(0.85f, 1.45f)).toInt().coerceIn(360, 2200)
    val horizontalScrollState = rememberScrollState()
    val pageWidthDp = with(density) { (maxWidth * zoomScale.coerceIn(0.85f, 1.45f)) }

    Column(modifier = Modifier.fillMaxSize()) {
      // Compact offline cache indicator bar inside viewer modal
      Surface(
        color = if (fromCache) Color(0xFF065F46) else Color(0xFF1E3A8A),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = if (fromCache) {
              "⚡ Offline Cache මගින් විවෘත විය (අන්තර්ජාලය අවශ්‍ය නොවේ)"
            } else {
              "✅ Offline සඳහා Cache වෙත සුරැකුණි"
            },
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
          )
          Text(
            text = "පිටු $pageCount",
            color = Color(0xFFBAE6FD),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .let { base ->
            if (zoomScale > 1.02f) base.horizontalScroll(horizontalScrollState) else base
          },
        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        items(count = pageCount, key = { idx -> "${pdfFile.absolutePath}_$idx" }) { pageIndex ->
          PdfPageCard(
            renderer = renderer,
            renderMutex = renderMutex,
            pageIndex = pageIndex,
            targetRenderWidthPx = targetRenderWidthPx,
            pageWidthDp = pageWidthDp,
            eyeCareFilter = eyeCareFilter
          )
        }
      }
    }
  }
  }
}

@Composable
private fun PdfPageCard(
  renderer: PdfRenderer,
  renderMutex: Mutex,
  pageIndex: Int,
  targetRenderWidthPx: Int,
  pageWidthDp: androidx.compose.ui.unit.Dp,
  eyeCareFilter: ColorFilter?
) {
  val bitmapState by produceState<Bitmap?>(initialValue = null, pageIndex, targetRenderWidthPx) {
    value = withContext(Dispatchers.IO) {
      renderMutex.withLock {
        try {
          renderer.openPage(pageIndex).use { page ->
            val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
            val width = targetRenderWidthPx.coerceAtLeast(1)
            val height = (width * ratio).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
          }
        } catch (_: Throwable) {
          null
        }
      }
    }
  }

  Surface(
    shape = RoundedCornerShape(6.dp),
    color = Color.White,
    shadowElevation = 2.dp,
    border = BorderStroke(0.5.dp, Color(0xFFCBD5E1)),
    modifier = Modifier.width(pageWidthDp)
  ) {
    val rendered = bitmapState
    if (rendered != null) {
      val aspect = rendered.width.toFloat() / rendered.height.toFloat().coerceAtLeast(1f)
      Image(
        bitmap = rendered.asImageBitmap(),
        contentDescription = "PDF Page ${pageIndex + 1}",
        contentScale = ContentScale.FillWidth,
        colorFilter = eyeCareFilter,
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(aspect)
      )
    } else {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(340.dp)
          .background(Color(0xFFF8FAFC)),
        contentAlignment = Alignment.Center
      ) {
        CircularProgressIndicator(
          modifier = Modifier.size(24.dp),
          strokeWidth = 2.dp,
          color = Color(0xFF0284C7)
        )
      }
    }
  }
}

@Composable
fun Grade10And11OfflinePdfErrorView(
  message: String,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .padding(24.dp)
      .testTag("grade_10_11_offline_pdf_error"),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(
        imageVector = Icons.Default.CloudOff,
        contentDescription = "Offline PDF Not Cached",
        tint = Color(0xFFF59E0B),
        modifier = Modifier.size(44.dp)
      )
      Text(
        text = "Offline PDF ලබාගත නොහැක",
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF0F172A),
        textAlign = TextAlign.Center
      )
      Text(
        text = message,
        fontSize = 12.sp,
        color = Color(0xFF475569),
        textAlign = TextAlign.Center
      )
      Button(
        onClick = onRetry,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
        shape = RoundedCornerShape(10.dp)
      ) {
        Icon(
          imageVector = Icons.Default.Refresh,
          contentDescription = "Retry",
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("නැවත උත්සාහ කරන්න", fontSize = 12.sp, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
fun Grade10And11OfflinePdfLoadingView(
  grade: String,
  subject: String,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .padding(24.dp)
      .testTag("grade_10_11_offline_pdf_loading"),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      CircularProgressIndicator(
        modifier = Modifier.size(34.dp),
        strokeWidth = 3.dp,
        color = Color(0xFF0284C7)
      )
      Text(
        text = "${grade} ශ්‍රේණිය • $subject",
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF0F172A),
        textAlign = TextAlign.Center
      )
      Text(
        text = "Offline Cache පරීක්ෂා කර PDF ගොනුව සූදානම් කරමින් පවතී...",
        fontSize = 11.5.sp,
        color = Color(0xFF475569),
        textAlign = TextAlign.Center
      )
    }
  }
}

