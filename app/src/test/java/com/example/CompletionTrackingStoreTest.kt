package com.example

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompletionTrackingStoreTest {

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

  @Test
  fun mathQuizMaster_persistsCompletionAcrossReloadAndAllowsUnlimitedRetakes() {
    val backingStore = mutableMapOf<String, Any?>()
    val prefsSession1 = InMemorySharedPreferences(backingStore)

    assertFalse(CompletionTrackingStore.isMathSetCompleted(prefsSession1, grade = 10, setNum = 1))
    assertFalse(CompletionTrackingStore.isMathSetCompleted(prefsSession1, grade = 11, setNum = 80))

    // Complete Set 1 (score 0) and Set 80 (score 18)
    CompletionTrackingStore.markMathSetCompleted(prefsSession1, grade = 10, setNum = 1, score = 0)
    CompletionTrackingStore.markMathSetCompleted(prefsSession1, grade = 11, setNum = 80, score = 18)

    // Simulated restart: fresh SharedPreferences instance reading persisted backing store
    val prefsSession2 = InMemorySharedPreferences(backingStore)
    assertTrue(CompletionTrackingStore.isMathSetCompleted(prefsSession2, grade = 10, setNum = 1))
    assertEquals(0, CompletionTrackingStore.getMathSetBestScore(prefsSession2, grade = 10, setNum = 1))
    assertFalse(CompletionTrackingStore.isMathSetCompleted(prefsSession2, grade = 11, setNum = 1))
    assertTrue(CompletionTrackingStore.isMathSetCompleted(prefsSession2, grade = 11, setNum = 80))

    // Unlimited retake: higher score updates best score, lower retake keeps best score & stays completed
    CompletionTrackingStore.markMathSetCompleted(prefsSession2, grade = 10, setNum = 1, score = 20)
    assertEquals(20, CompletionTrackingStore.getMathSetBestScore(prefsSession2, grade = 10, setNum = 1))
    CompletionTrackingStore.markMathSetCompleted(prefsSession2, grade = 10, setNum = 1, score = 12)
    assertEquals(20, CompletionTrackingStore.getMathSetBestScore(prefsSession2, grade = 10, setNum = 1))
    assertTrue(CompletionTrackingStore.isMathSetCompleted(prefsSession2, grade = 10, setNum = 1))

    // Backward-compatibility: pre-existing score_g10_s5 counts as completed
    prefsSession2.edit().putInt("score_g10_s5", 15).commit()
    assertTrue(CompletionTrackingStore.isMathSetCompleted(prefsSession2, grade = 10, setNum = 5))
  }

  @Test
  fun liveExamHall_persistsPerSubjectGradeTermPaperAndRetakeSafe() {
    val backingStore = mutableMapOf<String, Any?>()
    val prefsSession1 = InMemorySharedPreferences(backingStore)

    val examId1 = "mock_විද්‍යාව_g11_t1_p1"
    val examId2 = "mock_විද්‍යාව_g11_t2_p1"
    val examId3 = "mock_ගණිතය_g10_t1_p1"

    assertFalse(CompletionTrackingStore.isLiveExamCompleted(prefsSession1, examId1))

    CompletionTrackingStore.markLiveExamCompleted(prefsSession1, examId1)

    // Simulated restart
    val prefsSession2 = InMemorySharedPreferences(backingStore)
    assertTrue(CompletionTrackingStore.isLiveExamCompleted(prefsSession2, examId1))
    assertFalse(CompletionTrackingStore.isLiveExamCompleted(prefsSession2, examId2))
    assertFalse(CompletionTrackingStore.isLiveExamCompleted(prefsSession2, examId3))

    val reloaded = CompletionTrackingStore.getCompletedLiveExamIds(prefsSession2)
    assertTrue(reloaded.contains(examId1))
    assertFalse(reloaded.contains(examId2))

    // Retaking examId1 stays completed idempotently
    CompletionTrackingStore.markLiveExamCompleted(prefsSession2, examId1)
    assertTrue(CompletionTrackingStore.isLiveExamCompleted(prefsSession2, examId1))
  }

  @Test
  fun timedPastPaperSimulator_persistsPerSubjectAndYearAndRetakeSafe() {
    val backingStore = mutableMapOf<String, Any?>()
    val prefsSession1 = InMemorySharedPreferences(backingStore)

    val science = "විද්‍යාව (Science)"
    val math = "ගණිතය (Mathematics)"

    assertFalse(CompletionTrackingStore.isTimedPaperCompleted(prefsSession1, science, "2023"))

    CompletionTrackingStore.markTimedPaperCompleted(prefsSession1, science, "2023")

    // Simulated restart
    val prefsSession2 = InMemorySharedPreferences(backingStore)
    assertTrue(CompletionTrackingStore.isTimedPaperCompleted(prefsSession2, science, "2023"))
    assertFalse(CompletionTrackingStore.isTimedPaperCompleted(prefsSession2, science, "2022"))
    assertFalse(CompletionTrackingStore.isTimedPaperCompleted(prefsSession2, math, "2023"))

    val reloaded = CompletionTrackingStore.getCompletedTimedPaperKeys(prefsSession2)
    assertTrue(reloaded.contains(CompletionTrackingStore.timedPaperKey(science, "2023")))
    assertFalse(reloaded.contains(CompletionTrackingStore.timedPaperKey(math, "2023")))

    // Retake preserves completion
    CompletionTrackingStore.markTimedPaperCompleted(prefsSession2, science, "2023")
    assertTrue(CompletionTrackingStore.isTimedPaperCompleted(prefsSession2, science, "2023"))
  }

  @Test
  fun liveExamHall_attemptHistoryCountersRetakesAndTermReset_workCorrectly() {
    val backingStore = mutableMapOf<String, Any?>()
    val prefsSession1 = InMemorySharedPreferences(backingStore)

    val examIdP1 = "mock_විද්‍යාව_g11_t1_p1"
    val examIdP2 = "mock_විද්‍යාව_g11_t1_p2"
    val examIdT2P1 = "mock_විද්‍යාව_g11_t2_p1"

    // Attempt 1 on Paper 1 (42/60 = 70%)
    val first = CompletionTrackingStore.recordLiveExamAttempt(
      prefs = prefsSession1,
      examId = examIdP1,
      paperNumber = 1,
      grade = "11",
      term = 1,
      subject = "විද්‍යාව",
      score = 42,
      totalQuestions = 60,
      wrongCount = 18,
      userAnswers = mapOf(1 to 2, 2 to 4),
      completedAt = 1000L
    )
    assertEquals(1, first.attemptCount)
    assertEquals(70, first.latestPercentage)
    assertEquals(70, first.bestPercentage)

    // Retake Attempt 2 on Paper 1 with higher score (51/60 = 85%)
    val second = CompletionTrackingStore.recordLiveExamAttempt(
      prefs = prefsSession1,
      examId = examIdP1,
      paperNumber = 1,
      grade = "11",
      term = 1,
      subject = "විද්‍යාව",
      score = 51,
      totalQuestions = 60,
      wrongCount = 9,
      userAnswers = mapOf(1 to 1, 2 to 4),
      completedAt = 2000L
    )
    assertEquals(2, second.attemptCount)
    assertEquals(85, second.latestPercentage)
    assertEquals(85, second.bestPercentage)

    // Retake Attempt 3 on Paper 1 with lower score (36/60 = 60%) -> best stays 85%, latest becomes 60%, newest first
    CompletionTrackingStore.recordLiveExamAttempt(
      prefs = prefsSession1,
      examId = examIdP1,
      paperNumber = 1,
      grade = "11",
      term = 1,
      subject = "විද්‍යාව",
      score = 36,
      totalQuestions = 60,
      wrongCount = 24,
      userAnswers = mapOf(1 to 3),
      completedAt = 3000L
    )

    // Complete Paper 2 in Term 1 and Paper 1 in Term 2
    CompletionTrackingStore.recordLiveExamAttempt(
      prefs = prefsSession1,
      examId = examIdP2,
      paperNumber = 2,
      grade = "11",
      term = 1,
      subject = "විද්‍යාව",
      score = 48,
      totalQuestions = 60,
      wrongCount = 12,
      completedAt = 4000L
    )
    CompletionTrackingStore.recordLiveExamAttempt(
      prefs = prefsSession1,
      examId = examIdT2P1,
      paperNumber = 1,
      grade = "11",
      term = 2,
      subject = "විද්‍යාව",
      score = 45,
      totalQuestions = 60,
      wrongCount = 15,
      completedAt = 5000L
    )

    // Simulate reload with fresh SharedPreferences wrapper
    val prefsSession2 = InMemorySharedPreferences(backingStore)
    val reloadedAll = CompletionTrackingStore.getAllLiveExamProgress(prefsSession2)
    val reloadedIds = CompletionTrackingStore.getCompletedLiveExamIds(prefsSession2)

    val p1 = reloadedAll[examIdP1]!!
    assertEquals(3, p1.attemptCount)
    assertEquals(36, p1.latestScore)
    assertEquals(60, p1.latestPercentage)
    assertEquals(51, p1.bestScore)
    assertEquals(85, p1.bestPercentage)
    assertEquals(3, p1.attempts.size)
    assertEquals(3, p1.attempts[0].attemptNumber) // newest first
    assertEquals(1, p1.attempts[2].attemptNumber)
    assertEquals(mapOf(1 to 3), p1.attempts[0].userAnswers)

    // Counters: Term 1 has 2 unique papers, All 3 terms combined have 3 unique papers
    assertEquals(2, CompletionTrackingStore.getCompletedCountForSubjectTerm(reloadedAll, reloadedIds, "11", "විද්‍යාව", 1))
    assertEquals(1, CompletionTrackingStore.getCompletedCountForSubjectTerm(reloadedAll, reloadedIds, "11", "විද්‍යාව", 2))
    assertEquals(0, CompletionTrackingStore.getCompletedCountForSubjectTerm(reloadedAll, reloadedIds, "11", "විද්‍යාව", 3))
    assertEquals(3, CompletionTrackingStore.getCompletedCountForSubjectAllTerms(reloadedAll, reloadedIds, "11", "විද්‍යාව"))

    // Reset Term 1 progress only -> Term 2 remains untouched
    CompletionTrackingStore.clearLiveExamTermProgress(prefsSession2, "11", "විද්‍යාව", 1)
    val afterResetAll = CompletionTrackingStore.getAllLiveExamProgress(prefsSession2)
    val afterResetIds = CompletionTrackingStore.getCompletedLiveExamIds(prefsSession2)
    assertEquals(0, CompletionTrackingStore.getCompletedCountForSubjectTerm(afterResetAll, afterResetIds, "11", "විද්‍යාව", 1))
    assertEquals(1, CompletionTrackingStore.getCompletedCountForSubjectTerm(afterResetAll, afterResetIds, "11", "විද්‍යාව", 2))
  }

  @Test
  fun timedPastPaperSimulator_attemptHistoryCountersRetakesAndReset_workCorrectly() {
    val backingStore = mutableMapOf<String, Any?>()
    val prefsSession1 = InMemorySharedPreferences(backingStore)
    val availableYears = listOf("2024", "2023", "2022", "2021", "2020", "2019", "2018")
    val science = "විද්‍යාව (Science)"
    val math = "ගණිතය (Mathematics)"

    // Attempt 1 on Science 2023 (60 min standard, 45/60 = 75%)
    val first = CompletionTrackingStore.recordTimedPaperAttempt(
      prefs = prefsSession1,
      subject = science,
      year = "2023",
      modeMinutes = 60,
      score = 45,
      totalQuestions = 60,
      wrongCount = 15,
      userAnswers = mapOf(1 to 0, 2 to 2),
      completedAt = 1000L
    )
    assertEquals(1, first.attemptCount)
    assertEquals(75, first.latestPercentage)
    assertEquals(75, first.bestPercentage)
    assertEquals(60, first.lastModeMinutes)

    // Retake Attempt 2 on Science 2023 (45 min speed run, 50/60 = 83%)
    val second = CompletionTrackingStore.recordTimedPaperAttempt(
      prefs = prefsSession1,
      subject = science,
      year = "2023",
      modeMinutes = 45,
      score = 50,
      totalQuestions = 60,
      wrongCount = 10,
      userAnswers = mapOf(1 to 1, 2 to 2),
      completedAt = 2000L
    )
    assertEquals(2, second.attemptCount)
    assertEquals(83, second.latestPercentage)
    assertEquals(83, second.bestPercentage)
    assertEquals(45, second.lastModeMinutes)

    // Retake Attempt 3 on Science 2023 with lower score (36/60 = 60%) -> best stays 83%, latest becomes 60%
    CompletionTrackingStore.recordTimedPaperAttempt(
      prefs = prefsSession1,
      subject = science,
      year = "2023",
      modeMinutes = 60,
      score = 36,
      totalQuestions = 60,
      wrongCount = 24,
      userAnswers = mapOf(1 to 3),
      completedAt = 3000L
    )

    // Also mark Science 2022 (legacy boolean) and Math 2024
    CompletionTrackingStore.markTimedPaperCompleted(prefsSession1, science, "2022")
    CompletionTrackingStore.recordTimedPaperAttempt(
      prefs = prefsSession1,
      subject = math,
      year = "2024",
      modeMinutes = 45,
      score = 48,
      totalQuestions = 60,
      wrongCount = 12,
      completedAt = 4000L
    )

    // Reload from fresh SharedPreferences instance
    val prefsSession2 = InMemorySharedPreferences(backingStore)
    val reloadedProgress = CompletionTrackingStore.getAllTimedPaperProgress(prefsSession2)
    val reloadedKeys = CompletionTrackingStore.getCompletedTimedPaperKeys(prefsSession2)

    val sci2023 = reloadedProgress[CompletionTrackingStore.timedPaperKey(science, "2023")]!!
    assertEquals(3, sci2023.attemptCount)
    assertEquals(36, sci2023.latestScore)
    assertEquals(60, sci2023.latestPercentage)
    assertEquals(50, sci2023.bestScore)
    assertEquals(83, sci2023.bestPercentage)
    assertEquals(3, sci2023.attempts.size)
    assertEquals(3, sci2023.attempts[0].attemptNumber) // newest first
    assertEquals(45, sci2023.attempts[1].modeMinutes)
    assertEquals(1, sci2023.attempts[2].attemptNumber)
    assertEquals(mapOf(1 to 3), sci2023.attempts[0].userAnswers)

    // Subject completion counters
    assertEquals(2, CompletionTrackingStore.getCompletedTimedYearsCountForSubject(reloadedProgress, reloadedKeys, science, availableYears))
    assertEquals(1, CompletionTrackingStore.getCompletedTimedYearsCountForSubject(reloadedProgress, reloadedKeys, math, availableYears))
    assertTrue(CompletionTrackingStore.isTimedPaperCompleted(prefsSession2, science, "2022"))
    assertTrue(CompletionTrackingStore.isTimedPaperCompleted(prefsSession2, science, "2023"))

    // Reset History clears all timed paper progress & legacy completion flags cleanly
    CompletionTrackingStore.clearAllTimedPaperHistory(prefsSession2)
    assertTrue(CompletionTrackingStore.getAllTimedPaperProgress(prefsSession2).isEmpty())
    assertTrue(CompletionTrackingStore.getCompletedTimedPaperKeys(prefsSession2).isEmpty())
    assertFalse(CompletionTrackingStore.isTimedPaperCompleted(prefsSession2, science, "2023"))
    assertFalse(CompletionTrackingStore.isTimedPaperCompleted(prefsSession2, science, "2022"))
  }
}
