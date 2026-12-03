package com.example

/**
 * Syllabus-exact metadata specification for a single (grade, subject, setNumber 1..25) lesson
 * inside Feature #5 ("5. ව්‍යුහගත/රචනා" / Marking Schemes).
 */
data class LessonSpec(
  val grade: String,
  val subjectKey: String,
  val setNumber: Int,
  val title: String,
  val focusTopics: List<String>,
  val overview: String,
  val keyFacts: List<String>,
  val ruleOrProcess: String,
  val workedExample: String,
  val comparison: String,
  val application: String,
  val pitfallAndFix: String
)

internal fun lesson(
  grade: String,
  subjectKey: String,
  setNumber: Int,
  title: String,
  focusTopics: List<String>,
  overview: String,
  keyFacts: List<String>,
  ruleOrProcess: String,
  workedExample: String,
  comparison: String,
  application: String,
  pitfallAndFix: String
): LessonSpec = LessonSpec(
  grade = grade,
  subjectKey = subjectKey,
  setNumber = setNumber,
  title = title,
  focusTopics = focusTopics,
  overview = overview,
  keyFacts = keyFacts,
  ruleOrProcess = ruleOrProcess,
  workedExample = workedExample,
  comparison = comparison,
  application = application,
  pitfallAndFix = pitfallAndFix
)

object LessonSpecRegistry {

  const val KEY_SCIENCE = "SCIENCE"
  const val KEY_MATH = "MATH"
  const val KEY_HISTORY = "HISTORY"
  const val KEY_ICT = "ICT"
  const val KEY_BUDDHISM = "BUDDHISM"
  const val KEY_SINHALA = "SINHALA"
  const val KEY_ENGLISH = "ENGLISH"
  const val KEY_GEOGRAPHY = "GEOGRAPHY"
  const val KEY_CIVICS = "CIVICS"
  const val KEY_COMMERCE = "COMMERCE"

  fun normalizeGrade(grade: String): String = when (grade.trim()) {
    "9", "10", "11" -> grade.trim()
    else -> "11"
  }

  fun supportsSubject(subject: String): Boolean = when {
    subject.contains("විද්‍යාව") && !subject.contains("භූගෝල") -> true
    subject.contains("ගණිතය") -> true
    subject.contains("ඉතිහාසය") -> true
    subject.contains("ICT", ignoreCase = true) || subject.contains("තොරතුරු") -> true
    subject.contains("බුද්ධ") -> true
    subject.contains("සිංහල") -> true
    subject.contains("English", ignoreCase = true) || subject.contains("ඉංග්‍රීසි") -> true
    subject.contains("භූගෝල") -> true
    subject.contains("පුරවැසි") -> true
    subject.contains("ව්‍යාපාර") || subject.contains("Commerce", ignoreCase = true) -> true
    else -> false
  }

  fun normalizeSubject(subject: String): String = when {
    subject.contains("විද්‍යාව") && !subject.contains("භූගෝල") -> KEY_SCIENCE
    subject.contains("ගණිතය") -> KEY_MATH
    subject.contains("ඉතිහාසය") -> KEY_HISTORY
    subject.contains("ICT", ignoreCase = true) || subject.contains("තොරතුරු") -> KEY_ICT
    subject.contains("බුද්ධ") -> KEY_BUDDHISM
    subject.contains("සිංහල") -> KEY_SINHALA
    subject.contains("English", ignoreCase = true) || subject.contains("ඉංග්‍රීසි") -> KEY_ENGLISH
    subject.contains("භූගෝල") -> KEY_GEOGRAPHY
    subject.contains("පුරවැසි") -> KEY_CIVICS
    subject.contains("ව්‍යාපාර") || subject.contains("Commerce", ignoreCase = true) -> KEY_COMMERCE
    else -> KEY_SCIENCE
  }

  private fun specKey(grade: String, subjectKey: String, setNumber: Int): String =
    "${normalizeGrade(grade)}|$subjectKey|${setNumber.coerceIn(1, 25)}"

  private val subjectMaps = java.util.concurrent.ConcurrentHashMap<String, Map<String, LessonSpec>>()

  private fun mapForSubject(subjectKey: String): Map<String, LessonSpec> =
    subjectMaps.getOrPut(subjectKey) {
      val list = when (subjectKey) {
        KEY_SCIENCE -> ScienceLessonSpecs.specs
        KEY_MATH -> MathLessonSpecs.specs
        KEY_HISTORY -> HistoryLessonSpecs.specs
        KEY_ICT -> IctLessonSpecs.specs
        KEY_BUDDHISM -> BuddhismLessonSpecs.specs
        KEY_SINHALA -> SinhalaLessonSpecs.specs
        KEY_ENGLISH -> EnglishLessonSpecs.specs
        KEY_GEOGRAPHY -> GeographyLessonSpecs.specs
        KEY_CIVICS -> CivicsLessonSpecs.specs
        KEY_COMMERCE -> CommerceLessonSpecs.specs
        else -> ScienceLessonSpecs.specs
      }
      val map = HashMap<String, LessonSpec>(list.size * 2)
      for (spec in list) {
        map[specKey(spec.grade, spec.subjectKey, spec.setNumber)] = spec
      }
      map
    }

  fun hasExactSpec(grade: String, subject: String, setNumber: Int): Boolean {
    if (!supportsSubject(subject)) return false
    val subjectKey = normalizeSubject(subject)
    return mapForSubject(subjectKey).containsKey(specKey(grade, subjectKey, setNumber))
  }

  fun findSpec(grade: String, subject: String, cleanTheme: String, setNumber: Int): LessonSpec {
    val normGrade = normalizeGrade(grade)
    val subjectKey = normalizeSubject(subject)
    val clampedSet = setNumber.coerceIn(1, 25)
    return mapForSubject(subjectKey)[specKey(normGrade, subjectKey, clampedSet)]
      ?: LessonSpec(
        grade = normGrade,
        subjectKey = subjectKey,
        setNumber = clampedSet,
        title = cleanTheme.ifBlank { "$normGrade ශ්‍රේණිය $subject - කාණ්ඩය $clampedSet" },
        focusTopics = listOf(cleanTheme, "$normGrade ශ්‍රේණිය මූලික සංකල්ප", "ප්‍රායෝගික යෙදුම්", "විභාග ගැටලු විසඳීම"),
        overview = "$normGrade ශ්‍රේණිය $subject විෂය නිර්දේශයේ '$cleanTheme' පාඩමට අදාළ ප්‍රධාන න්‍යායාත්මක සංකල්ප.",
        keyFacts = listOf("$cleanTheme මූලික ලක්ෂණ", "$cleanTheme සම්මත නීති", "$cleanTheme ප්‍රායෝගික අංග", "$cleanTheme විභාග නිර්ණායක"),
        ruleOrProcess = "$cleanTheme ඒකකයේ මූලික මූලධර්මය සහ පියවර.",
        workedExample = "$cleanTheme පාඩමට අදාළ සම්මත විභාග උදාහරණය.",
        comparison = "$cleanTheme හි ප්‍රධාන සංකල්ප දෙක අතර වෙනස.",
        application = "$cleanTheme දැනුම ප්‍රායෝගිකව භාවිත කරන ආකාරය.",
        pitfallAndFix = "$cleanTheme හි සිදුවන පොදු දෝෂ සහ නිවැරදි කිරීමේ ක්‍රම."
      )
  }

  fun getTitleAndScenario(
    grade: String,
    subject: String,
    cleanTheme: String,
    type: String,
    qIndex: Int,
    setNumber: Int
  ): Pair<String, String> {
    val spec = findSpec(grade, subject, cleanTheme, setNumber)
    val q = qIndex.coerceIn(1, 20)
    return if (type.equals("STRUCTURED", ignoreCase = true) || q <= 12) {
      StructuredLessonQuestionBuilder.buildTitleAndScenario(spec, q)
    } else {
      EssayLessonQuestionBuilder.buildTitleAndScenario(spec, q)
    }
  }

  fun buildStructuredSubQuestions(
    grade: String,
    subject: String,
    cleanTheme: String,
    qIndex: Int,
    setNumber: Int
  ): List<StructuredSubQuestion> {
    val spec = findSpec(grade, subject, cleanTheme, setNumber)
    return StructuredLessonQuestionBuilder.buildSubQuestions(spec, qIndex.coerceIn(1, 12))
  }

  fun buildEssaySubQuestions(
    grade: String,
    subject: String,
    cleanTheme: String,
    qIndex: Int,
    setNumber: Int
  ): List<StructuredSubQuestion> {
    val spec = findSpec(grade, subject, cleanTheme, setNumber)
    return EssayLessonQuestionBuilder.buildSubQuestions(spec, qIndex.coerceIn(1, 20))
  }
}
