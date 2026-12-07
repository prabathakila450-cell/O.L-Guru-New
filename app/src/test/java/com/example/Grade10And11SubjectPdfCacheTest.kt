package com.example

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files

class Grade10And11SubjectPdfCacheTest {

  private fun samplePdfBytes(label: String): ByteArray {
    return "%PDF-1.4\n%Sample-$label\n1 0 obj\n<< /Type /Catalog >>\nendobj\n%%EOF\n".toByteArray(Charsets.UTF_8)
  }

  @Test
  fun guardAllowsAllGrade10And11SubjectPdfRequests() {
    val subjects = listOf(
      "විද්‍යාව",
      "ගණිතය",
      "ඉතිහාසය",
      "බුද්ධ ධර්මය",
      "නර්තනය",
      "සංගීතය",
      "චිත්‍ර කලාව",
      "තොරතුරු තාක්ෂණය",
      "ව්‍යාපාර අධ්‍යයනය හා ගිණුම්කරණය",
      "සිංහල",
      "ඉංග්‍රීසි"
    )
    val grades = listOf("10", "11", "10 ශ්‍රේණිය (Grade 10)", "11 ශ්‍රේණිය (Grade 11)")

    for (grade in grades) {
      for (subject in subjects) {
        val req = Grade10And11SubjectPdfCache.createSubjectPdfRequest(
          grade = grade,
          subject = subject,
          pdfUri = "https://drive.google.com/file/d/1IQntv3Yh1Oaxh42-btqYaFNNA9uijfx_/preview",
          isSubjectPdfViewer = true
        )
        assertTrue(
          "Expected Grade $grade Subject $subject PDF to be eligible",
          Grade10And11SubjectPdfCache.isEligibleForSubjectPdfCache(req)
        )
      }
    }
  }

  @Test
  fun guardStrictlyRejectsOtherGradesNonSubjectSectionsAndBundledReaders() {
    val disallowedGrades = listOf("6", "06", "7", "8", "9", "09", "12", "10 & 11", "", "ALL")
    for (g in disallowedGrades) {
      val req = Grade10And11SubjectPdfCache.createSubjectPdfRequest(
        grade = g,
        subject = "විද්‍යාව",
        pdfUri = "https://drive.google.com/file/d/1IQntv3Yh1Oaxh42-btqYaFNNA9uijfx_/preview",
        isSubjectPdfViewer = true
      )
      assertFalse(
        "Grade '$g' must NEVER be eligible for grade-10-11-subject-pdfs-v1",
        Grade10And11SubjectPdfCache.isEligibleForSubjectPdfCache(req)
      )
    }

    val nonViewerReq = Grade10And11SubjectPdfCache.createSubjectPdfRequest(
      grade = "10",
      subject = "විද්‍යාව",
      pdfUri = "https://drive.google.com/file/d/1IQntv3Yh1Oaxh42-btqYaFNNA9uijfx_/preview",
      isSubjectPdfViewer = false
    )
    assertFalse(Grade10And11SubjectPdfCache.isEligibleForSubjectPdfCache(nonViewerReq))

    val wrongSectionReq = SubjectPdfCacheRequest(
      grade = "11",
      subject = "ගණිතය",
      pdfUri = "https://drive.google.com/file/d/1IQntv3Yh1Oaxh42-btqYaFNNA9uijfx_/preview",
      isSubjectPdfViewer = true,
      sourceSection = "LIVE_DAILY_QUIZ"
    )
    assertFalse(Grade10And11SubjectPdfCache.isEligibleForSubjectPdfCache(wrongSectionReq))

    val disallowedSubjects = listOf("", "ALL", "LIVE_DAILY_QUIZ", "FLASHCARDS", "FEATURES_HUB", "PROGRESS", "FORMULAS", "AI_TUTOR", "ADMIN_PANEL")
    for (marker in disallowedSubjects) {
      val markerReq = Grade10And11SubjectPdfCache.createSubjectPdfRequest(
        grade = "10",
        subject = marker,
        pdfUri = "https://drive.google.com/file/d/1IQntv3Yh1Oaxh42-btqYaFNNA9uijfx_/preview",
        isSubjectPdfViewer = true
      )
      assertFalse(
        "Disallowed subject marker '$marker' must be rejected",
        Grade10And11SubjectPdfCache.isEligibleForSubjectPdfCache(markerReq)
      )
    }

    val bundledReq = Grade10And11SubjectPdfCache.createSubjectPdfRequest(
      grade = "11",
      subject = "ගණිතය",
      pdfUri = "sandu_theory_100_pages_reader",
      isSubjectPdfViewer = true
    )
    assertFalse(Grade10And11SubjectPdfCache.isEligibleForSubjectPdfCache(bundledReq))
  }

  @Test
  fun ineligibleRequestsNeverReadOrWriteCacheStore() {
    val tempRoot = Files.createTempDirectory("pdf_cache_guard_test").toFile()
    val cacheStoreDir = File(tempRoot, Grade10And11SubjectPdfCache.CACHE_STORE_NAME)
    try {
      val nonSubjectReq = Grade10And11SubjectPdfCache.createSubjectPdfRequest(
        grade = "9",
        subject = "විද්‍යාව",
        pdfUri = "https://example.com/grade9_science.pdf",
        isSubjectPdfViewer = true
      )

      assertNull(Grade10And11SubjectPdfCache.writePdfBytesIfEligible(cacheStoreDir, nonSubjectReq, samplePdfBytes("g9")))
      assertFalse("Cache store must not be created for Grade 9", cacheStoreDir.exists())
      assertNull(Grade10And11SubjectPdfCache.getCachedPdfIfEligible(cacheStoreDir, nonSubjectReq))

      var fetcherCalled = false
      val resolution = Grade10And11SubjectPdfCache.resolveOrFetchSubjectPdfInternal(
        cacheStoreDir = cacheStoreDir,
        request = nonSubjectReq,
        localStreamOpener = { null },
        httpFetcher = {
          fetcherCalled = true
          Grade10And11SubjectPdfCache.HttpFetchOutcome.PdfBytes(samplePdfBytes("should_not_fetch"))
        }
      )
      assertEquals(PdfCacheResolutionResult.NotEligible, resolution)
      assertFalse("Fetcher must not be called for ineligible request", fetcherCalled)
      assertFalse("Cache store must remain untouched", cacheStoreDir.exists())
    } finally {
      tempRoot.deleteRecursively()
    }
  }

  @Test
  fun cacheFirstFetchSavesToStoreAndOpensOfflineOnSubsequentRequests() {
    val tempRoot = Files.createTempDirectory("pdf_cache_flow_test").toFile()
    val cacheStoreDir = File(tempRoot, Grade10And11SubjectPdfCache.CACHE_STORE_NAME)
    try {
      val request = Grade10And11SubjectPdfCache.createSubjectPdfRequest(
        grade = "10",
        subject = "නර්තනය",
        pdfUri = "https://drive.google.com/file/d/13_lUv-lnGHs_1QDCZj_rlZNT0TWh8ppU/preview",
        isSubjectPdfViewer = true
      )

      var fetchCount = 0
      var capturedUrls: List<String> = emptyList()
      val expectedBytes = samplePdfBytes("dancing_g10")

      // 1st open (cache miss -> fetches & writes into grade-10-11-subject-pdfs-v1)
      val firstResult = Grade10And11SubjectPdfCache.resolveOrFetchSubjectPdfInternal(
        cacheStoreDir = cacheStoreDir,
        request = request,
        localStreamOpener = { null },
        httpFetcher = { urls ->
          fetchCount++
          capturedUrls = urls
          Grade10And11SubjectPdfCache.HttpFetchOutcome.PdfBytes(expectedBytes)
        }
      )

      assertTrue(firstResult is PdfCacheResolutionResult.FetchedAndCached)
      val cachedFile = (firstResult as PdfCacheResolutionResult.FetchedAndCached).file
      assertTrue(cachedFile.exists())
      assertEquals(Grade10And11SubjectPdfCache.CACHE_STORE_NAME, cachedFile.parentFile?.name)
      assertArrayEquals(expectedBytes, cachedFile.readBytes())
      assertEquals(1, fetchCount)
      assertTrue(capturedUrls.first().contains("uc?export=download&id=13_lUv-lnGHs_1QDCZj_rlZNT0TWh8ppU"))

      // 2nd open (offline -> must hit cache without calling httpFetcher)
      val offlineResult = Grade10And11SubjectPdfCache.resolveOrFetchSubjectPdfInternal(
        cacheStoreDir = cacheStoreDir,
        request = request.copy(
          pdfUri = "https://drive.google.com/file/d/13_lUv-lnGHs_1QDCZj_rlZNT0TWh8ppU/view"
        ),
        localStreamOpener = { null },
        httpFetcher = {
          fail("HTTP fetcher must NOT be called when Grade 10/11 subject PDF is already cached offline")
          Grade10And11SubjectPdfCache.HttpFetchOutcome.NetworkError("Offline")
        }
      )

      assertTrue(offlineResult is PdfCacheResolutionResult.CachedHit)
      assertEquals(cachedFile.absolutePath, (offlineResult as PdfCacheResolutionResult.CachedHit).file.absolutePath)
    } finally {
      tempRoot.deleteRecursively()
    }
  }

  @Test
  fun localContentPdfIsCopiedIntoStoreAndNonPdfBytesAreRejected() {
    val tempRoot = Files.createTempDirectory("pdf_cache_local_test").toFile()
    val cacheStoreDir = File(tempRoot, Grade10And11SubjectPdfCache.CACHE_STORE_NAME)
    try {
      val localReq = Grade10And11SubjectPdfCache.createSubjectPdfRequest(
        grade = "11",
        subject = "චිත්‍ර කලාව",
        pdfUri = "content://com.example.provider/documents/art_notes.pdf",
        isSubjectPdfViewer = true
      )

      // Invalid non-PDF payload must NOT be saved
      assertNull(
        Grade10And11SubjectPdfCache.writePdfBytesIfEligible(
          cacheStoreDir,
          localReq,
          "<html>Not a PDF</html>".toByteArray(Charsets.UTF_8)
        )
      )

      val pdfPayload = samplePdfBytes("art_g11")
      val result = Grade10And11SubjectPdfCache.resolveOrFetchSubjectPdfInternal(
        cacheStoreDir = cacheStoreDir,
        request = localReq,
        localStreamOpener = { ByteArrayInputStream(pdfPayload) },
        httpFetcher = {
          fail("HTTP fetcher should not be invoked for content:// URI")
          Grade10And11SubjectPdfCache.HttpFetchOutcome.NetworkError("unused")
        }
      )

      assertTrue(result is PdfCacheResolutionResult.FetchedAndCached)
      val cachedFile = (result as PdfCacheResolutionResult.FetchedAndCached).file
      assertArrayEquals(pdfPayload, cachedFile.readBytes())
    } finally {
      tempRoot.deleteRecursively()
    }
  }
}
