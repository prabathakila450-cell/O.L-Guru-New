package com.example

import android.content.Context
import android.content.SharedPreferences

/**
 * SharedPreferences-backed persistence store for tracking completed items
 * across:
 * 1. ගණිතය ක්විස් මාස්ටර් (Grade 10 & 11, Sets 1..80)
 * 2. සැබෑ විභාග ශාලා අනුකරණය (Subject, Grade, Term, Paper)
 * 3. Timed Past Paper Simulator (Subject & Year)
 *
 * Completion status never locks retakes — students can retake any completed item unlimited times.
 */
object CompletionTrackingStore {
  private const val PREFS_MATH = "math_quiz_master_scores"
  private const val PREFS_LIVE_EXAM = "live_mock_exam_completion"
  private const val PREFS_TIMED_PAPER = "timed_past_paper_completion"

  // -------------------------------------------------------------------------
  // 1. Math Quiz Master (Sets 1..80 for Grade 10 & 11)
  // -------------------------------------------------------------------------
  private fun mathScoreKey(grade: Int, setNum: Int): String = "score_g${grade}_s$setNum"
  private fun mathCompletedKey(grade: Int, setNum: Int): String = "completed_g${grade}_s$setNum"

  fun isMathSetCompleted(context: Context, grade: Int, setNum: Int): Boolean {
    return isMathSetCompleted(context.getSharedPreferences(PREFS_MATH, Context.MODE_PRIVATE), grade, setNum)
  }

  internal fun isMathSetCompleted(prefs: SharedPreferences, grade: Int, setNum: Int): Boolean {
    return prefs.getBoolean(mathCompletedKey(grade, setNum), false) ||
      prefs.getInt(mathScoreKey(grade, setNum), -1) >= 0
  }

  fun getMathSetBestScore(context: Context, grade: Int, setNum: Int): Int {
    return getMathSetBestScore(context.getSharedPreferences(PREFS_MATH, Context.MODE_PRIVATE), grade, setNum)
  }

  internal fun getMathSetBestScore(prefs: SharedPreferences, grade: Int, setNum: Int): Int {
    return prefs.getInt(mathScoreKey(grade, setNum), -1)
  }

  fun markMathSetCompleted(context: Context, grade: Int, setNum: Int, score: Int) {
    markMathSetCompleted(context.getSharedPreferences(PREFS_MATH, Context.MODE_PRIVATE), grade, setNum, score)
  }

  internal fun markMathSetCompleted(prefs: SharedPreferences, grade: Int, setNum: Int, score: Int) {
    val sKey = mathScoreKey(grade, setNum)
    val oldScore = prefs.getInt(sKey, -1)
    prefs.edit().apply {
      putBoolean(mathCompletedKey(grade, setNum), true)
      if (score > oldScore) {
        putInt(sKey, score)
      }
      apply()
    }
  }

  // -------------------------------------------------------------------------
  // 2. Live Mock Exam Hall Simulation (Subject, Grade, Term, Paper)
  // -------------------------------------------------------------------------
  private const val LIVE_PREFIX = "completed_"
  private const val LIVE_PROGRESS_PREFIX = "progress_"
  private const val MAX_STORED_ANSWER_MAPS = 20

  data class LiveExamAttemptRecord(
    val attemptNumber: Int,
    val score: Int,
    val totalQuestions: Int,
    val percentage: Int,
    val wrongCount: Int,
    val completedAt: Long,
    val userAnswers: Map<Int, Int> = emptyMap()
  )

  data class LiveExamPaperProgress(
    val examId: String,
    val paperNumber: Int,
    val grade: String,
    val term: Int,
    val subject: String,
    val attemptCount: Int,
    val latestScore: Int,
    val latestTotalQuestions: Int,
    val latestPercentage: Int,
    val bestScore: Int,
    val bestPercentage: Int,
    val wrongCount: Int,
    val lastCompletedAt: Long,
    val attempts: List<LiveExamAttemptRecord>
  )

  fun markLiveExamCompleted(context: Context, examId: String) {
    markLiveExamCompleted(context.getSharedPreferences(PREFS_LIVE_EXAM, Context.MODE_PRIVATE), examId)
  }

  internal fun markLiveExamCompleted(prefs: SharedPreferences, examId: String) {
    if (examId.isBlank()) return
    prefs.edit().putBoolean("$LIVE_PREFIX$examId", true).apply()
  }

  fun isLiveExamCompleted(context: Context, examId: String): Boolean {
    return isLiveExamCompleted(context.getSharedPreferences(PREFS_LIVE_EXAM, Context.MODE_PRIVATE), examId)
  }

  internal fun isLiveExamCompleted(prefs: SharedPreferences, examId: String): Boolean {
    if (examId.isBlank()) return false
    return prefs.getBoolean("$LIVE_PREFIX$examId", false) ||
      !prefs.getString("$LIVE_PROGRESS_PREFIX$examId", null).isNullOrBlank()
  }

  fun getCompletedLiveExamIds(context: Context): Set<String> {
    return getCompletedLiveExamIds(context.getSharedPreferences(PREFS_LIVE_EXAM, Context.MODE_PRIVATE))
  }

  internal fun getCompletedLiveExamIds(prefs: SharedPreferences): Set<String> {
    val result = mutableSetOf<String>()
    prefs.all.forEach { (key, value) ->
      if (key.startsWith(LIVE_PREFIX) && value == true) {
        result.add(key.removePrefix(LIVE_PREFIX))
      } else if (key.startsWith(LIVE_PROGRESS_PREFIX) && value is String && value.isNotBlank()) {
        result.add(key.removePrefix(LIVE_PROGRESS_PREFIX))
      }
    }
    return result
  }

  fun recordLiveExamAttempt(
    context: Context,
    exam: MockExamPaper,
    score: Int,
    totalQuestions: Int,
    wrongCount: Int,
    userAnswers: Map<Int, Int> = emptyMap(),
    completedAt: Long = System.currentTimeMillis()
  ): LiveExamPaperProgress {
    return recordLiveExamAttempt(
      prefs = context.getSharedPreferences(PREFS_LIVE_EXAM, Context.MODE_PRIVATE),
      examId = exam.id,
      paperNumber = exam.paperNumber,
      grade = exam.grade,
      term = exam.term,
      subject = exam.subject,
      score = score,
      totalQuestions = totalQuestions,
      wrongCount = wrongCount,
      userAnswers = userAnswers,
      completedAt = completedAt
    )
  }

  internal fun recordLiveExamAttempt(
    prefs: SharedPreferences,
    examId: String,
    paperNumber: Int,
    grade: String,
    term: Int,
    subject: String,
    score: Int,
    totalQuestions: Int,
    wrongCount: Int,
    userAnswers: Map<Int, Int> = emptyMap(),
    completedAt: Long = System.currentTimeMillis()
  ): LiveExamPaperProgress {
    val safeTotal = totalQuestions.coerceAtLeast(1)
    val safeScore = score.coerceIn(0, safeTotal)
    val safeWrong = wrongCount.coerceIn(0, safeTotal)
    val percentage = ((safeScore.toFloat() / safeTotal.toFloat()) * 100f).toInt().coerceIn(0, 100)

    val existing = getLiveExamProgress(prefs, examId)
    val nextAttemptNumber = (existing?.attemptCount ?: 0) + 1
    val newAttempt = LiveExamAttemptRecord(
      attemptNumber = nextAttemptNumber,
      score = safeScore,
      totalQuestions = safeTotal,
      percentage = percentage,
      wrongCount = safeWrong,
      completedAt = completedAt,
      userAnswers = userAnswers.toMap()
    )

    val mergedAttempts = (listOf(newAttempt) + (existing?.attempts ?: emptyList())).mapIndexed { idx, rec ->
      if (idx < MAX_STORED_ANSWER_MAPS) rec else rec.copy(userAnswers = emptyMap())
    }

    val bestScore = maxOf(existing?.bestScore ?: 0, safeScore)
    val bestPercentage = maxOf(existing?.bestPercentage ?: 0, percentage)

    val updated = LiveExamPaperProgress(
      examId = examId,
      paperNumber = paperNumber,
      grade = grade,
      term = term,
      subject = subject,
      attemptCount = nextAttemptNumber,
      latestScore = safeScore,
      latestTotalQuestions = safeTotal,
      latestPercentage = percentage,
      bestScore = bestScore,
      bestPercentage = bestPercentage,
      wrongCount = safeWrong,
      lastCompletedAt = completedAt,
      attempts = mergedAttempts
    )

    prefs.edit().apply {
      putBoolean("$LIVE_PREFIX$examId", true)
      putString("$LIVE_PROGRESS_PREFIX$examId", serializeProgress(updated))
      apply()
    }
    return updated
  }

  fun getLiveExamProgress(context: Context, examId: String): LiveExamPaperProgress? {
    return getLiveExamProgress(context.getSharedPreferences(PREFS_LIVE_EXAM, Context.MODE_PRIVATE), examId)
  }

  internal fun getLiveExamProgress(prefs: SharedPreferences, examId: String): LiveExamPaperProgress? {
    if (examId.isBlank()) return null
    val raw = prefs.getString("$LIVE_PROGRESS_PREFIX$examId", null) ?: return null
    return deserializeProgress(raw)
  }

  fun getAllLiveExamProgress(context: Context): Map<String, LiveExamPaperProgress> {
    return getAllLiveExamProgress(context.getSharedPreferences(PREFS_LIVE_EXAM, Context.MODE_PRIVATE))
  }

  internal fun getAllLiveExamProgress(prefs: SharedPreferences): Map<String, LiveExamPaperProgress> {
    val result = linkedMapOf<String, LiveExamPaperProgress>()
    prefs.all.forEach { (key, value) ->
      if (key.startsWith(LIVE_PROGRESS_PREFIX) && value is String && value.isNotBlank()) {
        val parsed = deserializeProgress(value)
        if (parsed != null) {
          result[parsed.examId] = parsed
        }
      }
    }
    return result
  }

  fun getCompletedCountForSubjectTerm(
    progressMap: Map<String, LiveExamPaperProgress>,
    completedIds: Set<String>,
    grade: String,
    subject: String,
    term: Int
  ): Int {
    val cleanGrade = normalizeGrade(grade)
    var count = 0
    for (paperIdx in 1..30) {
      val id = "mock_${subject}_g${cleanGrade}_t${term}_p${paperIdx}"
      if (progressMap.containsKey(id) || completedIds.contains(id)) {
        count++
      }
    }
    return count
  }

  fun getCompletedCountForSubjectAllTerms(
    progressMap: Map<String, LiveExamPaperProgress>,
    completedIds: Set<String>,
    grade: String,
    subject: String
  ): Int {
    return (1..3).sumOf { t ->
      getCompletedCountForSubjectTerm(progressMap, completedIds, grade, subject, t)
    }
  }

  fun clearLiveExamTermProgress(context: Context, grade: String, subject: String, term: Int) {
    clearLiveExamTermProgress(
      context.getSharedPreferences(PREFS_LIVE_EXAM, Context.MODE_PRIVATE),
      grade = grade,
      subject = subject,
      term = term
    )
  }

  internal fun clearLiveExamTermProgress(
    prefs: SharedPreferences,
    grade: String,
    subject: String,
    term: Int
  ) {
    val cleanGrade = normalizeGrade(grade)
    prefs.edit().apply {
      for (paperIdx in 1..30) {
        val id = "mock_${subject}_g${cleanGrade}_t${term}_p${paperIdx}"
        remove("$LIVE_PREFIX$id")
        remove("$LIVE_PROGRESS_PREFIX$id")
      }
      apply()
    }
  }

  private fun normalizeGrade(grade: String): String {
    return if (grade.contains("11")) "11"
    else if (grade.contains("10")) "10"
    else if (grade.contains("9") || grade.contains("09")) "09"
    else if (grade.contains("8") || grade.contains("08")) "08"
    else if (grade.contains("7") || grade.contains("07")) "07"
    else if (grade.contains("6") || grade.contains("06")) "06"
    else "11"
  }

  private fun escapeField(value: String): String {
    val sb = StringBuilder(value.length)
    for (ch in value) {
      when (ch) {
        '%' -> sb.append("%25")
        '|' -> sb.append("%7C")
        ';' -> sb.append("%3B")
        ',' -> sb.append("%2C")
        '=' -> sb.append("%3D")
        '\n' -> sb.append("%0A")
        '\r' -> sb.append("%0D")
        else -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  private fun unescapeField(value: String): String {
    val sb = StringBuilder(value.length)
    var i = 0
    while (i < value.length) {
      if (value[i] == '%' && i + 2 < value.length) {
        when (value.substring(i, i + 3)) {
          "%25" -> { sb.append('%'); i += 3; continue }
          "%7C" -> { sb.append('|'); i += 3; continue }
          "%3B" -> { sb.append(';'); i += 3; continue }
          "%2C" -> { sb.append(','); i += 3; continue }
          "%3D" -> { sb.append('='); i += 3; continue }
          "%0A" -> { sb.append('\n'); i += 3; continue }
          "%0D" -> { sb.append('\r'); i += 3; continue }
        }
      }
      sb.append(value[i])
      i++
    }
    return sb.toString()
  }

  private fun serializeProgress(progress: LiveExamPaperProgress): String {
    val header = listOf(
      escapeField(progress.examId),
      progress.paperNumber.toString(),
      escapeField(progress.grade),
      progress.term.toString(),
      escapeField(progress.subject),
      progress.attemptCount.toString(),
      progress.latestScore.toString(),
      progress.latestTotalQuestions.toString(),
      progress.latestPercentage.toString(),
      progress.bestScore.toString(),
      progress.bestPercentage.toString(),
      progress.wrongCount.toString(),
      progress.lastCompletedAt.toString()
    ).joinToString("|")

    val attemptsEncoded = progress.attempts.joinToString(";") { att ->
      val ansStr = att.userAnswers.entries.joinToString(",") { "${it.key}=${it.value}" }
      listOf(
        att.attemptNumber.toString(),
        att.score.toString(),
        att.totalQuestions.toString(),
        att.percentage.toString(),
        att.wrongCount.toString(),
        att.completedAt.toString(),
        ansStr
      ).joinToString("|")
    }

    return "$header\n$attemptsEncoded"
  }

  private fun deserializeProgress(raw: String): LiveExamPaperProgress? {
    return try {
      val lines = raw.split('\n')
      if (lines.isEmpty()) return null
      val h = lines[0].split('|')
      if (h.size < 13) return null

      val attemptsList = if (lines.size > 1 && lines[1].isNotBlank()) {
        lines[1].split(';').mapNotNull { attRaw ->
          if (attRaw.isBlank()) return@mapNotNull null
          val f = attRaw.split('|')
          if (f.size < 6) return@mapNotNull null
          val ansMap = mutableMapOf<Int, Int>()
          if (f.size >= 7 && f[6].isNotBlank()) {
            f[6].split(',').forEach { pair ->
              val kv = pair.split('=')
              if (kv.size == 2) {
                val qId = kv[0].toIntOrNull()
                val opt = kv[1].toIntOrNull()
                if (qId != null && opt != null) ansMap[qId] = opt
              }
            }
          }
          LiveExamAttemptRecord(
            attemptNumber = f[0].toIntOrNull() ?: 1,
            score = f[1].toIntOrNull() ?: 0,
            totalQuestions = f[2].toIntOrNull() ?: 60,
            percentage = f[3].toIntOrNull() ?: 0,
            wrongCount = f[4].toIntOrNull() ?: 0,
            completedAt = f[5].toLongOrNull() ?: 0L,
            userAnswers = ansMap
          )
        }
      } else emptyList()

      LiveExamPaperProgress(
        examId = unescapeField(h[0]),
        paperNumber = h[1].toIntOrNull() ?: 1,
        grade = unescapeField(h[2]),
        term = h[3].toIntOrNull() ?: 1,
        subject = unescapeField(h[4]),
        attemptCount = h[5].toIntOrNull() ?: attemptsList.size.coerceAtLeast(1),
        latestScore = h[6].toIntOrNull() ?: 0,
        latestTotalQuestions = h[7].toIntOrNull() ?: 60,
        latestPercentage = h[8].toIntOrNull() ?: 0,
        bestScore = h[9].toIntOrNull() ?: 0,
        bestPercentage = h[10].toIntOrNull() ?: 0,
        wrongCount = h[11].toIntOrNull() ?: 0,
        lastCompletedAt = h[12].toLongOrNull() ?: 0L,
        attempts = attemptsList
      )
    } catch (_: Exception) {
      null
    }
  }

  // -------------------------------------------------------------------------
  // 3. Timed Past Paper Simulator (Subject & Year)
  // -------------------------------------------------------------------------
  private const val TIMED_PREFIX = "completed_"
  private const val TIMED_PROGRESS_PREFIX = "timed_progress_"

  data class TimedPastPaperAttemptRecord(
    val attemptNumber: Int,
    val modeMinutes: Int,
    val score: Int,
    val totalQuestions: Int,
    val percentage: Int,
    val wrongCount: Int,
    val completedAt: Long,
    val userAnswers: Map<Int, Int> = emptyMap()
  )

  data class TimedPastPaperProgress(
    val paperKey: String,
    val subject: String,
    val year: String,
    val lastModeMinutes: Int,
    val attemptCount: Int,
    val latestScore: Int,
    val latestTotalQuestions: Int,
    val latestPercentage: Int,
    val bestScore: Int,
    val bestPercentage: Int,
    val wrongCount: Int,
    val lastCompletedAt: Long,
    val attempts: List<TimedPastPaperAttemptRecord>
  )

  fun timedPaperKey(subject: String, year: String): String = "${subject}__${year}"

  fun markTimedPaperCompleted(context: Context, subject: String, year: String) {
    markTimedPaperCompleted(context.getSharedPreferences(PREFS_TIMED_PAPER, Context.MODE_PRIVATE), subject, year)
  }

  internal fun markTimedPaperCompleted(prefs: SharedPreferences, subject: String, year: String) {
    if (subject.isBlank() || year.isBlank()) return
    prefs.edit().putBoolean("$TIMED_PREFIX${timedPaperKey(subject, year)}", true).apply()
  }

  fun isTimedPaperCompleted(context: Context, subject: String, year: String): Boolean {
    return isTimedPaperCompleted(context.getSharedPreferences(PREFS_TIMED_PAPER, Context.MODE_PRIVATE), subject, year)
  }

  internal fun isTimedPaperCompleted(prefs: SharedPreferences, subject: String, year: String): Boolean {
    if (subject.isBlank() || year.isBlank()) return false
    val key = timedPaperKey(subject, year)
    return prefs.getBoolean("$TIMED_PREFIX$key", false) ||
      !prefs.getString("$TIMED_PROGRESS_PREFIX$key", null).isNullOrBlank()
  }

  fun getCompletedTimedPaperKeys(context: Context): Set<String> {
    return getCompletedTimedPaperKeys(context.getSharedPreferences(PREFS_TIMED_PAPER, Context.MODE_PRIVATE))
  }

  internal fun getCompletedTimedPaperKeys(prefs: SharedPreferences): Set<String> {
    val result = mutableSetOf<String>()
    prefs.all.forEach { (key, value) ->
      if (key.startsWith(TIMED_PREFIX) && value == true) {
        result.add(key.removePrefix(TIMED_PREFIX))
      } else if (key.startsWith(TIMED_PROGRESS_PREFIX) && value is String && value.isNotBlank()) {
        result.add(key.removePrefix(TIMED_PROGRESS_PREFIX))
      }
    }
    return result
  }

  fun recordTimedPaperAttempt(
    context: Context,
    subject: String,
    year: String,
    modeMinutes: Int,
    score: Int,
    totalQuestions: Int,
    wrongCount: Int,
    userAnswers: Map<Int, Int> = emptyMap(),
    completedAt: Long = System.currentTimeMillis()
  ): TimedPastPaperProgress {
    return recordTimedPaperAttempt(
      prefs = context.getSharedPreferences(PREFS_TIMED_PAPER, Context.MODE_PRIVATE),
      subject = subject,
      year = year,
      modeMinutes = modeMinutes,
      score = score,
      totalQuestions = totalQuestions,
      wrongCount = wrongCount,
      userAnswers = userAnswers,
      completedAt = completedAt
    )
  }

  internal fun recordTimedPaperAttempt(
    prefs: SharedPreferences,
    subject: String,
    year: String,
    modeMinutes: Int,
    score: Int,
    totalQuestions: Int,
    wrongCount: Int,
    userAnswers: Map<Int, Int> = emptyMap(),
    completedAt: Long = System.currentTimeMillis()
  ): TimedPastPaperProgress {
    val key = timedPaperKey(subject, year)
    val safeTotal = totalQuestions.coerceAtLeast(1)
    val safeScore = score.coerceIn(0, safeTotal)
    val safeWrong = wrongCount.coerceIn(0, safeTotal)
    val percentage = ((safeScore.toFloat() / safeTotal.toFloat()) * 100f).toInt().coerceIn(0, 100)

    val existing = getTimedPaperProgress(prefs, subject, year)
    val nextAttemptNumber = (existing?.attemptCount ?: 0) + 1
    val newAttempt = TimedPastPaperAttemptRecord(
      attemptNumber = nextAttemptNumber,
      modeMinutes = modeMinutes,
      score = safeScore,
      totalQuestions = safeTotal,
      percentage = percentage,
      wrongCount = safeWrong,
      completedAt = completedAt,
      userAnswers = userAnswers.toMap()
    )

    val mergedAttempts = (listOf(newAttempt) + (existing?.attempts ?: emptyList())).mapIndexed { idx, rec ->
      if (idx < MAX_STORED_ANSWER_MAPS) rec else rec.copy(userAnswers = emptyMap())
    }

    val bestScore = maxOf(existing?.bestScore ?: 0, safeScore)
    val bestPercentage = maxOf(existing?.bestPercentage ?: 0, percentage)

    val updated = TimedPastPaperProgress(
      paperKey = key,
      subject = subject,
      year = year,
      lastModeMinutes = modeMinutes,
      attemptCount = nextAttemptNumber,
      latestScore = safeScore,
      latestTotalQuestions = safeTotal,
      latestPercentage = percentage,
      bestScore = bestScore,
      bestPercentage = bestPercentage,
      wrongCount = safeWrong,
      lastCompletedAt = completedAt,
      attempts = mergedAttempts
    )

    prefs.edit().apply {
      putBoolean("$TIMED_PREFIX$key", true)
      putString("$TIMED_PROGRESS_PREFIX$key", serializeTimedProgress(updated))
      apply()
    }
    return updated
  }

  fun getTimedPaperProgress(context: Context, subject: String, year: String): TimedPastPaperProgress? {
    return getTimedPaperProgress(
      context.getSharedPreferences(PREFS_TIMED_PAPER, Context.MODE_PRIVATE),
      subject = subject,
      year = year
    )
  }

  internal fun getTimedPaperProgress(
    prefs: SharedPreferences,
    subject: String,
    year: String
  ): TimedPastPaperProgress? {
    if (subject.isBlank() || year.isBlank()) return null
    val raw = prefs.getString("$TIMED_PROGRESS_PREFIX${timedPaperKey(subject, year)}", null) ?: return null
    return deserializeTimedProgress(raw)
  }

  fun getAllTimedPaperProgress(context: Context): Map<String, TimedPastPaperProgress> {
    return getAllTimedPaperProgress(context.getSharedPreferences(PREFS_TIMED_PAPER, Context.MODE_PRIVATE))
  }

  internal fun getAllTimedPaperProgress(prefs: SharedPreferences): Map<String, TimedPastPaperProgress> {
    val result = linkedMapOf<String, TimedPastPaperProgress>()
    prefs.all.forEach { (key, value) ->
      if (key.startsWith(TIMED_PROGRESS_PREFIX) && value is String && value.isNotBlank()) {
        val parsed = deserializeTimedProgress(value)
        if (parsed != null) {
          result[parsed.paperKey] = parsed
        }
      }
    }
    return result
  }

  fun getCompletedTimedYearsCountForSubject(
    progressMap: Map<String, TimedPastPaperProgress>,
    completedKeys: Set<String>,
    subject: String,
    availableYears: List<String>
  ): Int {
    return availableYears.count { yr ->
      val key = timedPaperKey(subject, yr)
      progressMap.containsKey(key) || completedKeys.contains(key)
    }
  }

  fun clearAllTimedPaperHistory(context: Context) {
    clearAllTimedPaperHistory(context.getSharedPreferences(PREFS_TIMED_PAPER, Context.MODE_PRIVATE))
  }

  internal fun clearAllTimedPaperHistory(prefs: SharedPreferences) {
    val keysToRemove = prefs.all.keys.filter {
      it.startsWith(TIMED_PREFIX) || it.startsWith(TIMED_PROGRESS_PREFIX)
    }
    if (keysToRemove.isEmpty()) return
    prefs.edit().apply {
      keysToRemove.forEach { remove(it) }
      apply()
    }
  }

  private fun serializeTimedProgress(progress: TimedPastPaperProgress): String {
    val header = listOf(
      escapeField(progress.paperKey),
      escapeField(progress.subject),
      escapeField(progress.year),
      progress.lastModeMinutes.toString(),
      progress.attemptCount.toString(),
      progress.latestScore.toString(),
      progress.latestTotalQuestions.toString(),
      progress.latestPercentage.toString(),
      progress.bestScore.toString(),
      progress.bestPercentage.toString(),
      progress.wrongCount.toString(),
      progress.lastCompletedAt.toString()
    ).joinToString("|")

    val attemptsEncoded = progress.attempts.joinToString(";") { att ->
      val ansStr = att.userAnswers.entries.joinToString(",") { "${it.key}=${it.value}" }
      listOf(
        att.attemptNumber.toString(),
        att.modeMinutes.toString(),
        att.score.toString(),
        att.totalQuestions.toString(),
        att.percentage.toString(),
        att.wrongCount.toString(),
        att.completedAt.toString(),
        ansStr
      ).joinToString("|")
    }

    return "$header\n$attemptsEncoded"
  }

  private fun deserializeTimedProgress(raw: String): TimedPastPaperProgress? {
    return try {
      val lines = raw.split('\n')
      if (lines.isEmpty()) return null
      val h = lines[0].split('|')
      if (h.size < 12) return null

      val attemptsList = if (lines.size > 1 && lines[1].isNotBlank()) {
        lines[1].split(';').mapNotNull { attRaw ->
          if (attRaw.isBlank()) return@mapNotNull null
          val f = attRaw.split('|')
          if (f.size < 7) return@mapNotNull null
          val ansMap = mutableMapOf<Int, Int>()
          if (f.size >= 8 && f[7].isNotBlank()) {
            f[7].split(',').forEach { pair ->
              val kv = pair.split('=')
              if (kv.size == 2) {
                val qId = kv[0].toIntOrNull()
                val opt = kv[1].toIntOrNull()
                if (qId != null && opt != null) ansMap[qId] = opt
              }
            }
          }
          TimedPastPaperAttemptRecord(
            attemptNumber = f[0].toIntOrNull() ?: 1,
            modeMinutes = f[1].toIntOrNull() ?: 60,
            score = f[2].toIntOrNull() ?: 0,
            totalQuestions = f[3].toIntOrNull() ?: 60,
            percentage = f[4].toIntOrNull() ?: 0,
            wrongCount = f[5].toIntOrNull() ?: 0,
            completedAt = f[6].toLongOrNull() ?: 0L,
            userAnswers = ansMap
          )
        }
      } else emptyList()

      TimedPastPaperProgress(
        paperKey = unescapeField(h[0]),
        subject = unescapeField(h[1]),
        year = unescapeField(h[2]),
        lastModeMinutes = h[3].toIntOrNull() ?: 60,
        attemptCount = h[4].toIntOrNull() ?: attemptsList.size.coerceAtLeast(1),
        latestScore = h[5].toIntOrNull() ?: 0,
        latestTotalQuestions = h[6].toIntOrNull() ?: 60,
        latestPercentage = h[7].toIntOrNull() ?: 0,
        bestScore = h[8].toIntOrNull() ?: 0,
        bestPercentage = h[9].toIntOrNull() ?: 0,
        wrongCount = h[10].toIntOrNull() ?: 0,
        lastCompletedAt = h[11].toLongOrNull() ?: 0L,
        attempts = attemptsList
      )
    } catch (_: Exception) {
      null
    }
  }
}
