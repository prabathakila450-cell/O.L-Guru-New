package com.example

import com.example.ExamQuestionHelper.QSpec
import com.example.ExamQuestionHelper.dedupPool
import com.example.ExamQuestionHelper.quizQuestionToSpec
import com.example.ExamQuestionHelper.selectFromMasterPool
import kotlin.math.abs

/**
 * ICT (තොරතුරු හා සන්නිවේදන තාක්ෂණය) Question Bank for Live Exam Hall.
 * Strictly compliant with G.C.E. O/L Sri Lankan school curriculum.
 * - 100% natural, standard Sinhala O/L ICT questions with balanced options (1-4).
 * - ZERO "(උදා: ...)" parenthetical hints or raw HTML tags (<sup>/<sub> converted to Unicode).
 * - ZERO unrelated HTML/CSS distractors on programming, language, hardware, or network questions.
 * - Interleaved across syllabus domains so every 60-question paper has authentic topic variety.
 */
object IctMockQuestionBank {

  private val pool: List<QSpec> by lazy { buildMasterPool() }

  fun getQuestion(grade: String, term: Int, paperIdx: Int, qNum: Int): MockExamQuestion {
    return selectFromMasterPool(pool, grade, term, paperIdx, qNum)
  }

  fun cleanIctText(raw: String): String {
    var s = raw.trim()
    // Convert <sup> / <sub> HTML markup into Unicode superscripts/subscripts
    s = s.replace(Regex("<sup>\\s*2\\s*</sup>", RegexOption.IGNORE_CASE), "²")
    s = s.replace(Regex("<sup>\\s*3\\s*</sup>", RegexOption.IGNORE_CASE), "³")
    s = s.replace(Regex("<sup>\\s*0\\s*</sup>", RegexOption.IGNORE_CASE), "⁰")
    s = s.replace(Regex("<sup>\\s*1\\s*</sup>", RegexOption.IGNORE_CASE), "¹")
    s = s.replace(Regex("<sup>\\s*n\\s*</sup>", RegexOption.IGNORE_CASE), "ⁿ")
    s = s.replace(Regex("<sub>\\s*2\\s*</sub>", RegexOption.IGNORE_CASE), "₂")
    s = s.replace(Regex("<sub>\\s*8\\s*</sub>", RegexOption.IGNORE_CASE), "₈")
    s = s.replace(Regex("<sub>\\s*10\\s*</sub>", RegexOption.IGNORE_CASE), "₁₀")
    s = s.replace(Regex("<sub>\\s*16\\s*</sub>", RegexOption.IGNORE_CASE), "₁₆")
    // Strip any remaining <sup> or <sub> tags cleanly (preserving valid HTML tags like <p>, <br>, <h1> in HTML questions)
    s = s.replace(Regex("</?(sup|sub)[^>]*>", RegexOption.IGNORE_CASE), "")
    // Remove "(උදා: ...)" / "(උදාහරණ: ...)" / "(eg: ...)" parenthetical hints
    s = s.replace(Regex("\\s*\\(උදාහරණ\\s*:[^)]*\\)"), "")
    s = s.replace(Regex("\\s*\\(උදා\\s*:[^)]*\\)"), "")
    s = s.replace(Regex("\\s*\\(උදා\\s*-[^)]*\\)"), "")
    s = s.replace(Regex("\\s*\\(e\\.?g\\.?\\s*:?[^)]*\\)", RegexOption.IGNORE_CASE), "")
    // Remove standalone trailing "උදා: ..." sentences
    s = s.replace(Regex("\\s*[.;]?\\s*උදා\\s*:[^.!?]*[.!?]?$"), "")
    // Remove empty parentheses
    s = s.replace(Regex("\\(\\s*\\)"), "")
    return s.replace(Regex("\\s+"), " ").trim()
  }

  private val formulaParenRegex = Regex("^=[A-Z]+\\([^)]*\\)$")
  private val symbolParenRegex = Regex("\\([^A-Za-z]{1,4}\\)")
  private val latinInParenRegex = Regex("\\s*\\([^)]*[A-Za-z][^)]*\\)")

  fun cleanIctOption(opt: String): String {
    var s = ExamQuestionHelper.normalizeOption(opt)
    s = cleanIctText(s)
    // Remove duplicate consecutive words
    val words = s.split(Regex("\\s+")).filter { it.isNotBlank() }
    val cleanedWords = mutableListOf<String>()
    for (w in words) {
      if (cleanedWords.isEmpty() || cleanedWords.last() != w) {
        cleanedWords.add(w)
      }
    }
    s = cleanedWords.joinToString(" ").trim()
    return s
  }

  fun balanceIctOptions(stem: String, rawCorrect: String, rawDistractors: List<String>): Pair<String, List<String>> {
    var c = cleanIctOption(rawCorrect)
    var ds = rawDistractors.map { cleanIctOption(it) }.toMutableList()

    // Remove giveaway English parentheticals when they create asymmetry across options
    val hasLatinParenC = latinInParenRegex.containsMatchIn(c) &&
      !formulaParenRegex.matches(c) &&
      !symbolParenRegex.containsMatchIn(c)
    val latinParenDsCount = ds.count { latinInParenRegex.containsMatchIn(it) }

    if (hasLatinParenC && latinParenDsCount <= 1) {
      val strippedC = c.replace(latinInParenRegex, "").replace(Regex("\\s+"), " ").trim()
      if (strippedC.length >= 2) {
        c = strippedC
      }
      ds = ds.map { d ->
        if (latinInParenRegex.containsMatchIn(d) && !formulaParenRegex.matches(d)) {
          d.replace(latinInParenRegex, "").replace(Regex("\\s+"), " ").trim().ifBlank { d }
        } else d
      }.toMutableList()
    }

    // If all 4 options end inconsistently with " වේ." or ".", strip trailing " වේ." for cleaner MCQ look
    val allEndWithPeriodOrWe = (listOf(c) + ds).any { it.endsWith(" වේ.") || it.endsWith(" වේ") }
    if (allEndWithPeriodOrWe) {
      c = c.removeSuffix(" වේ.").removeSuffix(" වේ").trim().ifBlank { c }
      ds = ds.map { it.removeSuffix(" වේ.").removeSuffix(" වේ").trim().ifBlank { it } }.toMutableList()
    }

    return Pair(c, ds)
  }

  private fun isBalanced(correct: String, distractors: List<String>): Boolean {
    val all = listOf(correct) + distractors
    if (all.size != 4 || all.any { it.isBlank() } || all.distinct().size != 4) return false
    val lengths = all.map { it.length }
    val minLen = lengths.minOrNull() ?: 1
    val maxLen = lengths.maxOrNull() ?: 1
    val ratio = maxLen.toDouble() / minLen.coerceAtLeast(1)
    if (maxLen >= 40 && ratio >= 2.1) return false
    return true
  }

  private fun buildMasterPool(): List<QSpec> {
    val curated = buildCuratedCoreIctQuestions()
    val quizApplied = buildCleanedQuizAppliedIct()
    val parametricBuckets = buildParametricIctBuckets()
    val subjectMaster = buildWithinCategoryIctPool(SubjectMasterOtherSubjects20x20.getIctCategories())
    val shortAnswers = buildWithinTopicShortAnswersIct()

    // Interleave sources round-robin so every 60-question paper covers diverse syllabus units
    val buckets = ArrayList<List<QSpec>>()
    buckets.add(curated)
    buckets.add(quizApplied)
    buckets.addAll(parametricBuckets)
    // Chunk subjectMaster and shortAnswers across 4 buckets to blend smoothly
    val smChunks = subjectMaster.chunked((subjectMaster.size / 4).coerceAtLeast(1))
    buckets.addAll(smChunks)
    buckets.add(shortAnswers)

    val interleaved = ArrayList<QSpec>(2800)
    val maxLen = buckets.maxOfOrNull { it.size } ?: 0
    for (i in 0 until maxLen) {
      for (b in buckets) {
        if (i < b.size) {
          interleaved.add(b[i])
        }
      }
    }

    val cleanedRaw = interleaved.mapNotNull { spec ->
      val cleanStem = cleanIctText(ExamQuestionHelper.cleanStem(spec.questionText))
      if (cleanStem.isBlank()) return@mapNotNull null
      val (cleanCorrect, balancedDistractors) = balanceIctOptions(cleanStem, spec.correct, spec.distractors)
      val distinctDistractors = balancedDistractors
        .filter { it.isNotBlank() && it != cleanCorrect }
        .distinct()
        .take(3)
      if (!isBalanced(cleanCorrect, distinctDistractors)) return@mapNotNull null
      spec.copy(
        questionText = cleanStem,
        correct = cleanCorrect,
        distractors = distinctDistractors
      )
    }

    return dedupPool(cleanedRaw)
  }

  private fun buildCleanedQuizAppliedIct(): List<QSpec> {
    val out = ArrayList<QSpec>(100)
    for (setIdx in 1..10) {
      for (qIdx in 1..10) {
        val qq = QuizBankApplied.getIctQuestion("10", setIdx, qIdx, qIdx, "ICT")
        val spec = quizQuestionToSpec("තොරතුරු හා සන්නිවේදන තාක්ෂණය", qq)
        // Refine specific QuizBankApplied items whose options are length-imbalanced or mixed-script
        val refined = when {
          spec.questionText.contains("ශක්තිමත් මුරපදයක") -> spec.copy(
            correct = "අකුරු, ඉලක්කම් සහ සංකේත මිශ්‍ර කර යෙදීම",
            distractors = listOf(
              "තමාගේ නම හෝ උපන්දිනය පමණක් යෙදීම",
              "අනුක්‍රමික සරල ඉලක්කම් පෙළක් යෙදීම",
              "ඉතා කෙටි හා පහසුවෙන් අනුමාන කළ හැකි පද යෙදීම"
            )
          )
          spec.questionText.contains("හානිකර මෘදුකාංග") -> spec.copy(
            correct = "මැල්වෙයාර් (Malware)",
            distractors = listOf("ප්‍රතිවයිරස (Antivirus)", "මෙහෙයුම් පද්ධති (OS)", "උපයෝගිතා මෘදුකාංග (Utility)")
          )
          spec.questionText.contains("දත්ත සමුදාය කළමනාකරණ පද්ධතියක්") -> spec.copy(
            correct = "Adobe Photoshop",
            distractors = listOf("MySQL", "Oracle Database", "Microsoft Access")
          )
          spec.questionText.contains("තනි පරිගණකයක එකවර ක්‍රමලේඛ කිහිපයක්") -> spec.copy(
            correct = "බහු කාර්යකරණය (Multitasking)",
            distractors = listOf("තනි පරිශීලක ක්‍රමය", "බහු ඇරඹුම් ක්‍රමය", "ජාලගත සැකසුම")
          )
          spec.questionText.contains("පරිගණක දෘඩාංග සහ පරිශීලකයා අතර") -> spec.copy(
            correct = "මෙහෙයුම් පද්ධතිය",
            distractors = listOf("වදන් සැකසුම් මෘදුකාංගය", "වෙබ් බ්‍රවුසරය", "ක්‍රීඩා මෘදුකාංගය")
          )
          else -> spec
        }
        out.add(refined)
      }
    }
    return out
  }

  /**
   * Curated high-precision G.C.E. O/L ICT MCQs covering every Grade 10 & 11 unit,
   * including Q2 WHILE loop, Q4 5 language generations, Q5 Machine Language, Q6 Assembly Language.
   */
  private fun buildCuratedCoreIctQuestions(): List<QSpec> {
    val list = mutableListOf<QSpec>()

    fun addQ(topic: String, q: String, a: String, wrongs: List<String>, exp: String) {
      list.add(QSpec(topic, cleanIctText(q), cleanIctOption(a), wrongs.map { cleanIctOption(it) }, exp))
    }

    // Programming & Control Structures (including WHILE loop, 5 Language Generations, Machine Language, Assembly Language)
    addQ(
      "ක්‍රමලේඛනය සහ ඇල්ගොරිතම",
      "ව්‍යාජ කේතයක ලූපයට ඇතුළු වීමට පෙර කොන්දේසිය පරීක්ෂා කර, කොන්දේසිය සත්‍ය වන තාක් ක්‍රියාත්මක වන ලූපය කුමක්ද?",
      "WHILE ලූපය",
      listOf("FOR ලූපය", "REPEAT-UNTIL ලූපය", "IF-ELSE ව්‍යුහය"),
      "WHILE යනු පූර්ව-පරීක්ෂණ ලූපයක් වන අතර කොන්දේසිය මුලින්ම අසත්‍ය වුවහොත් ලූපය එක්වරක්වත් ධාවනය නොවේ."
    )
    addQ(
      "ක්‍රමලේඛන භාෂා සහ පරිවර්තක",
      "පරිගණක ක්‍රමලේඛන භාෂා පරම්පරා පළමු පරම්පරාවේ (1GL) සිට පස්වන පරම්පරාව (5GL) දක්වා නිවැරදි අනුපිළිවෙළ කුමක්ද?",
      "යන්ත්‍ර භාෂාව, ඇසෙම්බ්ලි, ඉහළ මට්ටමේ, 4GL, කෘත්‍රිම බුද්ධි භාෂා",
      listOf(
        "ඇසෙම්බ්ලි, යන්ත්‍ර භාෂාව, 4GL, ඉහළ මට්ටමේ, කෘත්‍රිම බුද්ධි භාෂා",
        "ඉහළ මට්ටමේ, යන්ත්‍ර භාෂාව, ඇසෙම්බ්ලි, කෘත්‍රිම බුද්ධි භාෂා, 4GL",
        "යන්ත්‍ර භාෂාව, ඉහළ මට්ටමේ, ඇසෙම්බ්ලි, 4GL, කෘත්‍රිම බුද්ධි භාෂා"
      ),
      "1GL යන්ත්‍ර භාෂාව, 2GL ඇසෙම්බ්ලි, 3GL ඉහළ මට්ටමේ භාෂා, 4GL විමසුම් භාෂා (SQL), 5GL කෘත්‍රිම බුද්ධි භාෂා වේ."
    )
    addQ(
      "ක්‍රමලේඛන භාෂා සහ පරිවර්තක",
      "පරිගණකයක මධ්‍ය සැකසුම් ඒකකයට (CPU) කිසිදු පරිවර්තනයකින් තොරව සෘජුවම තේරුම් ගත හැකි එකම ක්‍රමලේඛන භාෂාව කුමක්ද?",
      "යන්ත්‍ර භාෂාව",
      listOf("ඇසෙම්බ්ලි භාෂාව", "ඉහළ මට්ටමේ භාෂා", "සිව්වන පරම්පරාවේ භාෂා"),
      "යන්ත්‍ර භාෂාව 0 සහ 1 ද්විමය සංකේත වලින් සමන්විත වන අතර CPU එකට සෘජුවම ක්‍රියාත්මක කළ හැක."
    )
    addQ(
      "ක්‍රමලේඛන භාෂා සහ පරිවර්තක",
      "ද්විමය යන්ත්‍ර කේත වෙනුවට මතක තබාගත හැකි කෙටි ඉංග්‍රීසි සංකේතාත්මක විධාන (Mnemonics) භාවිත කරන පහළ මට්ටමේ භාෂාව කුමක්ද?",
      "ඇසෙම්බ්ලි භාෂාව",
      listOf("යන්ත්‍ර භාෂාව", "ඉහළ මට්ටමේ භාෂා", "ස්වභාවික භාෂා"),
      "ඇසෙම්බ්ලි භාෂාව ADD, SUB, MOV වැනි කෙටි විධාන භාවිත කරන අතර එය යන්ත්‍ර භාෂාවට හැරවීමට Assembler අවශ්‍ය වේ."
    )
    addQ(
      "ක්‍රමලේඛනය සහ ඇල්ගොරිතම",
      "නියමිත නිශ්චිත වාර ගණනක් කිසියම් උපදෙස් සමූහයක් නැවත නැවත ක්‍රියාත්මක කිරීමට වඩාත්ම සුදුසු ලූපය කුමක්ද?",
      "FOR ලූපය",
      listOf("WHILE ලූපය", "REPEAT-UNTIL ලූපය", "IF-THEN ව්‍යුහය"),
      "FOR ලූපය ගණන් කිරීම් පාලිත ලූපයක් වන අතර වාර ගණන කලින් දන්නා විට යොදයි."
    )
    addQ(
      "ක්‍රමලේඛනය සහ ඇල්ගොරිතම",
      "ලූපය අවම වශයෙන් එක්වරක් ක්‍රියාත්මක වී අවසානයේදී කොන්දේසිය පරීක්ෂා කරන පසු-පරීක්ෂණ (Post-test) ලූපය කුමක්ද?",
      "REPEAT-UNTIL ලූපය",
      listOf("WHILE ලූපය", "FOR ලූපය", "IF-ELSE ව්‍යුහය"),
      "REPEAT-UNTIL පසු-පරීක්ෂණ ලූපයක් වන අතර කොන්දේසිය සත්‍ය වන තුරු ක්‍රියාත්මක වේ."
    )
    addQ(
      "ක්‍රමලේඛන භාෂා සහ පරිවර්තක",
      "සම්පූර්ණ ප්‍රභව කේත වැඩසටහනම එකවර යන්ත්‍ර කේත බවට පරිවර්තනය කර ස්වාධීන ගොනුවක් සාදන පද්ධති මෘදුකාංගය කුමක්ද?",
      "සම්පාදකය (Compiler)",
      listOf("අර්ථකථකය (Interpreter)", "ඇසෙම්බ්ලරය (Assembler)", "දෝෂ නිවාරකය (Debugger)"),
      "Compiler මුළු කේතයම එකවර කියවා දෝෂ වාර්තා කරයි."
    )
    addQ(
      "ක්‍රමලේඛන භාෂා සහ පරිවර්තක",
      "ක්‍රමලේඛයක ප්‍රභව කේතය පේළියෙන් පේළිය කියවා පරිවර්තනය කරමින් ක්ෂණිකව ක්‍රියාත්මක කරවන පරිවර්තකය කුමක්ද?",
      "අර්ථකථකය (Interpreter)",
      listOf("සම්පාදකය (Compiler)", "ඇසෙම්බ්ලරය (Assembler)", "සම්බන්ධකය (Linker)"),
      "Interpreter පේළියෙන් පේළිය කියවන අතර දෝෂයක් හමු වූ වහාම නවතී."
    )
    addQ(
      "ක්‍රමලේඛන භාෂා සහ පරිවර්තක",
      "ඇසෙම්බ්ලි භාෂාවෙන් ලියන ලද ප්‍රභව කේතය යන්ත්‍ර භාෂාවට පරිවර්තනය කරන භාෂා පරිවර්තකය කුමක්ද?",
      "ඇසෙම්බ්ලරය (Assembler)",
      listOf("සම්පාදකය (Compiler)", "අර්ථකථකය (Interpreter)", "මෙහෙයුම් පද්ධතිය (OS)"),
      "Assembler මඟින් ඇසෙම්බ්ලි විධාන ද්විමය යන්ත්‍ර කේත බවට පරිවර්තනය කරයි."
    )
    addQ(
      "ක්‍රමලේඛන දෝෂ සහ නිවාරණය",
      "ක්‍රමලේඛන භාෂාවේ ව්‍යාකරණ සහ නීති කඩකිරීම නිසා කේතය පරිවර්තනය කිරීමේදී හමුවන දෝෂ වර්ගය කුමක්ද?",
      "වාක්‍ය වින්‍යාස දෝෂ (Syntax)",
      listOf("තාර්කික දෝෂ (Logical)", "ධාවන කාල දෝෂ (Runtime)", "දෘඩාංග දෝෂ (Hardware)"),
      "වරහන් නොවැසීම, සෙමිකෝලන අමතක වීම වැනි දෝෂ Syntax දෝෂ වේ."
    )
    addQ(
      "ක්‍රමලේඛන දෝෂ සහ නිවාරණය",
      "වැඩසටහන දෝෂ රහිතව සාර්ථකව ධාවනය වුවද වැරදි ප්‍රතිඵල ලබාදීමට හේතුවන දෝෂ වර්ගය කුමක්ද?",
      "තාර්කික දෝෂ (Logical)",
      listOf("වාක්‍ය වින්‍යාස දෝෂ (Syntax)", "ධාවන කාල දෝෂ (Runtime)", "සම්පාදන දෝෂ (Compile)"),
      "සූත්‍ර හෝ ඇල්ගොරිතමයේ වැරදි නිසා තාර්කික දෝෂ හටගනී."
    )
    addQ(
      "ක්‍රමලේඛන දෝෂ සහ නිවාරණය",
      "වැඩසටහන ධාවනය වන අතරතුර ශුන්‍යයෙන් බෙදීම වැනි හේතු නිසා හදිසියේ බිඳවැටීමට ලක්වන දෝෂ වර්ගය කුමක්ද?",
      "ධාවන කාල දෝෂ (Runtime)",
      listOf("වාක්‍ය වින්‍යාස දෝෂ (Syntax)", "තාර්කික දෝෂ (Logical)", "අර්ථකථන දෝෂ (Semantic)"),
      "සංඛ්‍යාවක් 0න් බෙදීම හෝ ගොනුවක් හමුනොවීම වැනි අවස්ථාවල Runtime දෝෂ හටගනී."
    )
    addQ(
      "ගැලීම් සටහන් සහ ඇල්ගොරිතම",
      "ගැලීම් සටහනක කොන්දේසියක් මත පදනම්ව තීරණයක් ගැනීම දැක්වීමට භාවිත කරන සම්මත ජ්‍යාමිතික සංකේතය කුමක්ද?",
      "රොම්බසය",
      listOf("සෘජුකෝණාස්‍රය", "ඉලිප්සය", "සමාන්තරාස්‍රය"),
      "රොම්බසය තීරණ ගැනීම (Yes/No) සඳහා යොදාගනී."
    )
    addQ(
      "ගැලීම් සටහන් සහ ඇල්ගොරිතම",
      "ගැලීම් සටහනක දත්ත ආදානය හෝ තොරතුරු ප්‍රතිදානය කිරීම නිරූපණය කිරීමට යොදන සංකේතය කුමක්ද?",
      "සමාන්තරාස්‍රය",
      listOf("සෘජුකෝණාස්‍රය", "ඉලිප්සය", "රොම්බසය"),
      "සමාන්තරාස්‍රය INPUT සහ OUTPUT පියවර නිරූපණය කරයි."
    )
    addQ(
      "ගැලීම් සටහන් සහ ඇල්ගොරිතම",
      "ගැලීම් සටහනක ගණනය කිරීම් හෝ දත්ත සැකසුම් පියවරක් දැක්වීමට යොදන සම්මත සංකේතය කුමක්ද?",
      "සෘජුකෝණාස්‍රය",
      listOf("සමාන්තරාස්‍රය", "ඉලිප්සය", "රොම්බසය"),
      "සෘජුකෝණාස්‍රය සැකසුම් (Processing) සඳහා භාවිත කරයි."
    )
    addQ(
      "ගැලීම් සටහන් සහ ඇල්ගොරිතම",
      "ගැලීම් සටහනක ආරම්භය (START) සහ අවසානය (STOP) දැක්වීමට යොදන සංකේතය කුමක්ද?",
      "ඉලිප්සය",
      listOf("සෘජුකෝණාස්‍රය", "රොම්බසය", "සමාන්තරාස්‍රය"),
      "ඉලිප්සය Terminator සංකේතය ලෙස හඳුන්වයි."
    )
    addQ(
      "ක්‍රමලේඛනය සහ ඇල්ගොරිතම",
      "ක්‍රමලේඛයක ලූපයක් ඇතුළත සංඛ්‍යාවල එකතුව පියවරෙන් පියවර රැස් කර ගබඩා කර ගන්නා විචල්‍යය කුමක්ද?",
      "එකතුකාරකය (Accumulator)",
      listOf("ගණකය (Counter)", "දර්ශකය (Index)", "නියතය (Constant)"),
      "total = total + x ලෙස එකතුව රඳවා ගන්නා විචල්‍යය Accumulator වේ."
    )
    addQ(
      "ක්‍රමලේඛනය සහ ඇල්ගොරිතම",
      "ලූපයක් ක්‍රියාත්මක වන වාර ගණන එක බැගින් ගණනය කර තබා ගන්නා විචල්‍යය කුමක්ද?",
      "ගණකය (Counter)",
      listOf("එකතුකාරකය (Accumulator)", "නියතය (Constant)", "ශ්‍රිතය (Function)"),
      "count = count + 1 ලෙස වාර ගණන් කරන විචල්‍යය Counter වේ."
    )
    addQ(
      "ක්‍රමලේඛනය සහ ඇල්ගොරිතම",
      "ලූපයක ආදාන ක්‍රියාවලිය අවසන් බව ඇඟවීම සඳහා පරිශීලකයා විසින් ඇතුළත් කරන විශේෂ සංඥා අගය කුමක්ද?",
      "සෙන්ටිනල් අගය (Sentinel)",
      listOf("ශුන්‍ය අගය (Null)", "පෙරනිමි අගය (Default)", "නියත අගය (Constant)"),
      "ලූපය නැවැත්වීමට දෙන විශේෂ සංඥා අගය Sentinel අගයයි."
    )
    addQ(
      "ක්‍රමලේඛනය සහ අරාවන්",
      "එකම දත්ත වර්ගයට අයත් අගයන් සමූහයක් තනි නමක් යටතේ අනුක්‍රමික මතක ස්ථානවල ගබඩා කරන ව්‍යුහය කුමක්ද?",
      "අරාව (Array)",
      listOf("විචල්‍යය (Variable)", "නියතය (Constant)", "ලූපය (Loop)"),
      "Array මඟින් එකම දත්ත වර්ගයේ අගයන් සමූහයක් පහසුවෙන් හැසිරවිය හැක."
    )
    addQ(
      "ක්‍රමලේඛනය සහ අරාවන්",
      "බොහෝ ක්‍රමලේඛන භාෂාවල අරාවක (Array) පළමු මූලද්‍රව්‍යය සඳහා යොදන ආරම්භක දර්ශක (Index) අගය කීයද?",
      "0",
      listOf("1", "-1", "2"),
      "0-based indexing ක්‍රමයේදී පළමු ස්ථානයේ දර්ශකය 0 වේ."
    )
    addQ(
      "පරිගණක දෘඩාංග සහ ගෘහ නිර්මාණ ශිල්පය",
      "පරිගණකයක CPU තුළ සියලුම අංකගණිතමය ගණනය කිරීම් සහ තාර්කික සංසන්දනයන් සිදුකරන කොටස කුමක්ද?",
      "අංකගණිත හා තාර්කික ඒකකය (ALU)",
      listOf("පාලන ඒකකය (CU)", "ප්‍රධාන මතකය (RAM)", "රෙජිස්ටර මතකය (Register)"),
      "ALU මඟින් ගණිත හා තර්ක ක්‍රියා සිදුකරයි."
    )
    addQ(
      "පරිගණක දෘඩාංග සහ ගෘහ නිර්මාණ ශිල්පය",
      "පරිගණකයේ සියලු දෘඩාංග උපාංග අතර දත්ත ගලායාම සහ උපදෙස් ක්‍රියාත්මක කිරීම මෙහෙයවන CPU හි කොටස කුමක්ද?",
      "පාලන ඒකකය (CU)",
      listOf("අංකගණිත හා තාර්කික ඒකකය (ALU)", "දෘඪ තැටිය (HDD)", "මවු පුවරුව (Motherboard)"),
      "CU මඟින් උපදෙස් ලබාගැනීම, විකේතනය සහ පාලනය කරයි."
    )
    addQ(
      "පරිගණක දෘඩාංග සහ ගෘහ නිර්මාණ ශිල්පය",
      "මධ්‍ය සැකසුම් ඒකකය (CPU) තුළම පිහිටා ඇති අතිශය අධිවේගී තාවකාලික මතක ස්ථාන මොනවාද?",
      "රෙජිස්ටර (Registers)",
      listOf("සසම්භාවී ප්‍රවේශ මතකය (RAM)", "පඨන මාත්‍ර මතකය (ROM)", "දෘඪ තැටිය (HDD)"),
      "රෙජිස්ටර පරිගණක මතක ධූරාවලියේ වේගවත්ම මතක වර්ගයයි."
    )
    addQ(
      "පරිගණක දෘඩාංග සහ ගෘහ නිර්මාණ ශිල්පය",
      "CPU සහ RAM අතර වේගවත් දත්ත හුවමාරුවට යොදන අතිශය අධිවේගී කුඩා බෆර මතකය කුමක්ද?",
      "සැඟවුණු මතකය (Cache)",
      listOf("ද්විතීයික මතකය (Secondary)", "අථත්‍ය මතකය (Virtual)", "ෆ්ලෑෂ් මතකය (Flash)"),
      "Cache memory මඟින් CPU කාර්යක්ෂමතාව ඉහළ නංවයි."
    )
    addQ(
      "පරිගණක දෘඩාංග සහ ගෘහ නිර්මාණ ශිල්පය",
      "පරිගණකය ක්‍රියාත්මක වන විට වැඩසටහන් ධාවනයට අවශ්‍ය දත්ත තාවකාලිකව රඳවා ගන්නා නශ්‍ය මතකය කුමක්ද?",
      "RAM",
      listOf("ROM", "HDD", "SSD"),
      "RAM විදුලිය විසන්ධි වූ විට දත්ත මැකී යන Volatile මතකයකි."
    )
    addQ(
      "පරිගණක දෘඩාංග සහ ගෘහ නිර්මාණ ශිල්පය",
      "පරිගණකය පණගැන්වීමට අවශ්‍ය මූලික උපදෙස් (BIOS) ස්ථිරව ගබඩා කර ඇති අනශ්‍ය මතකය කුමක්ද?",
      "ROM",
      listOf("RAM", "Cache", "Register"),
      "ROM නිෂ්පාදකයා විසින් ස්ථිරව දත්ත ලියන ලද Non-volatile මතකයකි."
    )
    addQ(
      "ද්විතීයික ආචයනය",
      "චලනය වන යාන්ත්‍රික කොටස් රහිතව ෆ්ලෑෂ් මතක තාක්ෂණයෙන් ක්‍රියාකරන අධිවේගී ගබඩා මාධ්‍යය කුමක්ද?",
      "SSD",
      listOf("HDD", "Floppy Disk", "Magnetic Tape"),
      "SSD HDD වලට වඩා බෙහෙවින් වේගවත්ය."
    )
    addQ(
      "පරිගණක දෘඩාංග සහ ගෘහ නිර්මාණ ශිල්පය",
      "කාබන් පිටපත් ලබාගැනීම සඳහා තට්ටු කර මුද්‍රණය කිරීමේ (Impact) තාක්ෂණය භාවිත කරන මුද්‍රණ යන්ත්‍රය කුමක්ද?",
      "ඩොට් මැට්‍රික්ස් මුද්‍රණ යන්ත්‍රය",
      listOf("ලේසර් මුද්‍රණ යන්ත්‍රය", "තීන්ත විදින මුද්‍රණ යන්ත්‍රය", "තාප මුද්‍රණ යන්ත්‍රය"),
      "Dot-matrix යනු කාබන් පිටපත් ගැනීමට සුදුසු Impact මුද්‍රණ යන්ත්‍රයකි."
    )
    addQ(
      "පරිගණක දෘඩාංග සහ ගෘහ නිර්මාණ ශිල්පය",
      "පරිගණකයෙන් එකවර ශ්‍රව්‍ය සහ දෘශ්‍ය (Audio & Video) සංඥා දෙකම ඩිජිටල් ලෙස සම්ප්‍රේෂණය කරන වරාය කුමක්ද?",
      "HDMI වරාය",
      listOf("VGA වරාය", "PS/2 වරාය", "Parallel වරාය"),
      "HDMI මඟින් උසස් තත්ත්වයේ රූප සහ ශබ්ද එකම කේබලයකින් ගෙනයයි."
    )
    addQ(
      "දත්ත සහ තොරතුරු",
      "පරිගණකයක අක්ෂර සහ ඉලක්කම් නිරූපණය කරන සිංහල, දෙමළ ඇතුළු සියලු භාෂා සඳහා සම්මත කේතකරණ ක්‍රමය කුමක්ද?",
      "යුනිකෝඩ් (Unicode)",
      listOf("ASCII කේතය", "BCD කේතය", "EBCDIC කේතය"),
      "Unicode ලෝකයේ සියලු භාෂාවල අක්ෂර නිරූපණය සඳහා භාවිත වේ."
    )
    addQ(
      "දත්ත සහ තොරතුරු",
      "මුල් සම්මත ASCII කේතකරණ ක්‍රමයේදී එක් අක්ෂරයක් නිරූපණය කිරීමට භාවිත කරන බිටු ගණන කීයද?",
      "බිටු 7 කි",
      listOf("බිටු 4 කි", "බිටු 16 කි", "බිටු 32 කි"),
      "සම්මත ASCII කේතය බිටු 7 කින් අක්ෂර 128 ක් නිරූපණය කරයි."
    )
    addQ(
      "දත්ත සහ තොරතුරු",
      "බිටු 4 ක එකතුවකින් සමන්විත දත්ත ප්‍රමාණය හඳුන්වන නාමය කුමක්ද?",
      "නිබලය (Nibble)",
      listOf("බයිටය (Byte)", "බිටුව (Bit)", "වර්ඩ් (Word)"),
      "බිටු 4 ක් නිබලයක් වන අතර බිටු 8 ක් බයිටයකි."
    )
    addQ(
      "දත්ත සමුදාය කළමනාකරණය (DBMS)",
      "දත්ත සමුදායක වගුවක සෑම වාර්තාවක්ම (Record) අනන්‍යව හඳුනාගැනීමට තෝරාගන්නා හිස් විය නොහැකි ප්‍රධාන යතුර කුමක්ද?",
      "ප්‍රාථමික යතුර (Primary Key)",
      listOf("විදේශ යතුර (Foreign Key)", "සංයුක්ත යතුර (Composite Key)", "විකල්ප යතුර (Candidate Key)"),
      "Primary Key අගයන් පුනරාවර්තනය විය නොහැකි අතර Null විය නොහැක."
    )
    addQ(
      "දත්ත සමුදාය කළමනාකරණය (DBMS)",
      "වගු දෙකක් අතර සම්බන්ධතාවයක් ගොඩනැගීමට එක් වගුවක ප්‍රාථමික යතුර අනෙක් වගුවේ ක්ෂේත්‍රයක් ලෙස යෙදීම කුමක්ද?",
      "විදේශ යතුර (Foreign Key)",
      listOf("ප්‍රාථමික යතුර (Primary Key)", "විකල්ප යතුර (Candidate Key)", "සුපිරි යතුර (Super Key)"),
      "Foreign Key මඟින් දත්තවල යොමු අඛණ්ඩතාව ආරක්ෂා කරයි."
    )
    addQ(
      "දත්ත සමුදාය කළමනාකරණය (DBMS)",
      "සම්බන්ධක දත්ත සමුදායක වගුවකින් දත්ත විමසා ලබාගැනීමට භාවිත කරන SQL විධානය කුමක්ද?",
      "SELECT",
      listOf("INSERT", "UPDATE", "DELETE"),
      "SELECT මඟින් වගුවකින් දත්ත තෝරා ප්‍රදර්ශනය කරයි."
    )
    addQ(
      "දත්ත සමුදාය කළමනාකරණය (DBMS)",
      "දත්ත සමුදායක වගුවක පවතින වාර්තාවක අගයන් වෙනස් කිරීමට යොදන SQL විධානය කුමක්ද?",
      "UPDATE",
      listOf("SELECT", "INSERT", "DELETE"),
      "UPDATE මඟින් දැනට පවතින දත්ත යාවත්කාලීන කරයි."
    )
    addQ(
      "දත්ත සමුදාය කළමනාකරණය (DBMS)",
      "දත්ත සමුදායක වගුවකට නව වාර්තාවක් ඇතුළත් කිරීමට යොදන SQL විධානය කුමක්ද?",
      "INSERT INTO",
      listOf("SELECT FROM", "UPDATE SET", "DELETE FROM"),
      "INSERT INTO මඟින් වගුවකට නව පේළියක් ඇතුළත් කරයි."
    )
    addQ(
      "දත්ත සමුදාය කළමනාකරණය (DBMS)",
      "එකම දත්තය විවිධ ස්ථානවල අනවශ්‍ය ලෙස නැවත නැවත ගබඩා වීම හඳුන්වන්නේ කුමන නමින්ද?",
      "දත්ත අතිරික්තතාව",
      listOf("දත්ත අඛණ්ඩතාව", "දත්ත ස්වාධීනත්වය", "දත්ත ගුප්තකේතනය"),
      "Data Redundancy නිසා ගබඩා ඉඩ නාස්ති වන අතර අසංගතතා ඇතිවේ."
    )
    addQ(
      "පරිගණක ජාලකරණය",
      "ජාලයක සියලුම පරිගණක කේන්ද්‍රීය ස්විචයකට වෙන වෙනම කේබල් මඟින් සම්බන්ධ වන ජාල ස්ථලකය කුමක්ද?",
      "තාරකා ස්ථලකය (Star)",
      listOf("බාස් ස්ථලකය (Bus)", "මුදු ස්ථලකය (Ring)", "දැල ස්ථලකය (Mesh)"),
      "Star Topology වල එක් කේබලයක් බිඳවැටුණද මුළු ජාලයට බලපෑමක් නැත."
    )
    addQ(
      "පරිගණක ජාලකරණය",
      "තනි ප්‍රධාන කේබලයකට සියලුම පරිගණක සම්බන්ධ වන අතර දෙකෙළවර ටර්මිනේටර් යොදන ජාල ස්ථලකය කුමක්ද?",
      "බාස් ස්ථලකය (Bus)",
      listOf("තාරකා ස්ථලකය (Star)", "මුදු ස්ථලකය (Ring)", "දැල ස්ථලකය (Mesh)"),
      "Bus Topology හි ප්‍රධාන කේබලය කැඩුණහොත් මුළු ජාලයම අක්‍රිය වේ."
    )
    addQ(
      "පරිගණක ජාලකරණය",
      "කම්බි යුගල 4ක් එකිනෙක ඇඹරීමෙන් විද්‍යුත් චුම්බක බාධා අවම කරමින් RJ-45 සම්බන්ධකය යොදන ජාල කේබලය කුමක්ද?",
      "UTP කේබල්",
      listOf("සමක්ෂක කේබල්", "ප්‍රකාශ තන්තු", "HDMI කේබල්"),
      "UTP කේබල් පාසල් පරිගණක විද්‍යාගාර වල බහුලවම භාවිත වේ."
    )
    addQ(
      "පරිගණක ජාලකරණය",
      "ආලෝක ස්පන්දන මඟින් පූර්ණ අභ්‍යන්තර පරාවර්තනය උපයෝගී කරගෙන අධිවේගයෙන් දත්ත යවන මාධ්‍යය කුමක්ද?",
      "ප්‍රකාශ තන්තු (Fiber Optic)",
      listOf("ඇඹරුණු යුගල (UTP)", "සමක්ෂක කේබල් (Coaxial)", "අධෝරක්ත කිරණ (Infrared)"),
      "Fiber Optic කේබල් විද්‍යුත් චුම්බක බාධා වලින් මුළුමනින්ම තොරය."
    )
    addQ(
      "පරිගණක ජාලකරණය",
      "විවිධ ජාල එකිනෙක සම්බන්ධ කරමින් IP ලිපිනය පදනම් කරගෙන දත්ත පැකට්ටු නිවැරදි මාර්ගයෙන් යොමු කරන උපකරණය කුමක්ද?",
      "රවුටරය (Router)",
      listOf("හබ් එක (Hub)", "පුනරාවර්තකය (Repeater)", "මෝඩමය (Modem)"),
      "Router ජාල අතර හොඳම මාර්ගය තීරණය කරයි."
    )
    addQ(
      "පරිගණක ජාලකරණය",
      "දත්ත පැකට්ටුවේ ඇති MAC ලිපිනය හඳුනාගෙන අදාළ නිශ්චිත පරිගණකයට පමණක් දත්ත යවන බුද්ධිමත් ජාල උපාංගය කුමක්ද?",
      "ස්විචය (Switch)",
      listOf("හබ් එක (Hub)", "පුනරාවර්තකය (Repeater)", "මෝඩමය (Modem)"),
      "Switch අනවශ්‍ය ජාල තදබදය වළක්වයි."
    )
    addQ(
      "පරිගණක ජාලකරණය",
      "පරිගණකයේ ඩිජිටල් සංඥා ඇනලොග් සංඥා බවටත්, ඇනලොග් සංඥා ඩිජිටල් සංඥා බවටත් පරිවර්තනය කරන උපාංගය කුමක්ද?",
      "මෝඩමය (Modem)",
      listOf("ස්විචය (Switch)", "හබ් එක (Hub)", "රවුටරය (Router)"),
      "Modem යනු Modulator/Demodulator යන්නෙහි කෙටි නාමයයි."
    )
    addQ(
      "පරිගණක ජාලකරණය",
      "අන්තර්ජාලයට සම්බන්ධ සෑම උපාංගයකටම හිමිවන තාර්කික සංඛ්‍යාත්මක ලිපිනය කුමක්ද?",
      "IP ලිපිනය",
      listOf("MAC ලිපිනය", "URL ලිපිනය", "ඊමේල් ලිපිනය"),
      "IPv4 (බිටු 32) සහ IPv6 (බිටු 128) මඟින් උපාංග හඳුනාගනී."
    )
    addQ(
      "පරිගණක ජාලකරණය",
      "ජාල අතුරුමුහුණත් පතට (NIC) නිෂ්පාදකයා විසින් ස්ථිරව ලබාදෙන බිටු 48 ක භෞතික දෘඩාංග ලිපිනය කුමක්ද?",
      "MAC ලිපිනය",
      listOf("IP ලිපිනය", "DNS ලිපිනය", "වෙබ් ලිපිනය"),
      "MAC ලිපිනය ෂඩ්දශම සංඛ්‍යා යුගල 6 කින් සමන්විත වේ."
    )
    addQ(
      "පරිගණක ජාලකරණය",
      "මිනිසුන්ට පහසු වෙබ් ලිපින පරිගණකවලට තේරෙන IP ලිපින බවට පරිවර්තනය කරන සේවාව කුමක්ද?",
      "DNS",
      listOf("HTTP", "FTP", "SMTP"),
      "DNS අන්තර්ජාලයේ දුරකථන නාමාවලිය බඳුය."
    )
    addQ(
      "පරිගණක ජාලකරණය",
      "විද්‍යුත් තැපැල් (Email) සේවාදායකයන් වෙත යැවීම සඳහා භාවිත කරන සන්නිවේදන ප්‍රොටෝකෝලය කුමක්ද?",
      "SMTP",
      listOf("HTTP", "FTP", "POP3"),
      "SMTP (Simple Mail Transfer Protocol) ඊමේල් යැවීමට යොදයි."
    )
    addQ(
      "පරිගණක ජාලකරණය",
      "ඊමේල් යැවීමේදී අනෙකුත් ලබන්නන්ට නොපෙනෙන ලෙස රහසිගතව පිටපතක් යැවීමට යොදන ක්ෂේත්‍රය කුමක්ද?",
      "BCC",
      listOf("CC", "To", "Subject"),
      "BCC (Blind Carbon Copy) ලබන්නන්ගේ ලිපින රහසිගතව තබයි."
    )
    addQ(
      "තාර්කික ද්වාර",
      "ආදාන සියල්ල 1 වන විට පමණක් ප්‍රතිදානය 1 වන මූලික තාර්කික ද්වාරය කුමක්ද?",
      "AND ද්වාරය",
      listOf("OR ද්වාරය", "NOT ද්වාරය", "XOR ද්වාරය"),
      "AND මෙහෙයුමේදී සියලු ආදාන 1 විය යුතුය."
    )
    addQ(
      "තාර්කික ද්වාර",
      "අවම වශයෙන් එක් ආදානයක් හෝ 1 වන විට ප්‍රතිදානය 1 වන මූලික තාර්කික ද්වාරය කුමක්ද?",
      "OR ද්වාරය",
      listOf("AND ද්වාරය", "NOT ද්වාරය", "NOR ද්වාරය"),
      "OR මෙහෙයුමේදී ඕනෑම ආදානයක් 1 නම් ප්‍රතිදානය 1 වේ."
    )
    addQ(
      "තාර්කික ද්වාර",
      "ලබාදෙන ආදාන අගය ප්‍රතිලෝම කර ප්‍රතිදානය සපයන තනි ආදානයක් සහිත ද්වාරය කුමක්ද?",
      "NOT ද්වාරය",
      listOf("AND ද්වාරය", "OR ද්වාරය", "NAND ද්වාරය"),
      "NOT ද්වාරය 0 නම් 1 ද, 1 නම් 0 ද ලබාදෙයි."
    )
    addQ(
      "තාර්කික ද්වාර",
      "AND ද්වාරයක ප්‍රතිදානය NOT කළ විට ලැබෙන ඕනෑම පරිපථයක් සෑදිය හැකි විශ්ව ද්වාරය කුමක්ද?",
      "NAND ද්වාරය",
      listOf("NOR ද්වාරය", "XOR ද්වාරය", "XNOR ද්වාරය"),
      "NAND යනු NOT-AND විශ්ව ද්වාරයකි."
    )
    addQ(
      "තාර්කික ද්වාර",
      "OR ද්වාරයක ප්‍රතිදානය NOT කළ විට සැකසෙන විශ්ව ද්වාරය කුමක්ද?",
      "NOR ද්වාරය",
      listOf("NAND ද්වාරය", "XOR ද්වාරය", "NOT ද්වාරය"),
      "NOR යනු NOT-OR විශ්ව ද්වාරයකි."
    )
    addQ(
      "තාර්කික ද්වාර",
      "ආදාන දෙක එකිනෙකට වෙනස් වන විට පමණක් ප්‍රතිදානය 1 වන තාර්කික ද්වාරය කුමක්ද?",
      "XOR ද්වාරය",
      listOf("XNOR ද්වාරය", "AND ද්වාරය", "OR ද්වාරය"),
      "XOR (Exclusive OR) ද්විමය එකතු කිරීම් පරිපථ වලට යොදයි."
    )
    addQ(
      "වෙබ් නිර්මාණය සහ HTML",
      "HTML හි ප්‍රධානතම සහ විශාලතම ශීර්ෂය දැක්වීමට භාවිත කරන ටැගය කුමක්ද?",
      "<h1>",
      listOf("<h6>", "<header>", "<title>"),
      "<h1> විශාලතම ශීර්ෂය වන අතර <h6> කුඩාම ශීර්ෂය වේ."
    )
    addQ(
      "වෙබ් නිර්මාණය සහ HTML",
      "HTML ලේඛනයක නව ඡේදයක් ලිවීමට භාවිත කරන ආරම්භක ටැගය කුමක්ද?",
      "<p>",
      listOf("<br>", "<hr>", "<div>"),
      "<p> ටැගය මඟින් නව ඡේදයක් අරඹයි."
    )
    addQ(
      "වෙබ් නිර්මාණය සහ HTML",
      "HTML හි පේළියක් පහළට දැමීමට යොදන අවසන් ටැගයක් නොමැති හිස් ටැගය කුමක්ද?",
      "<br>",
      listOf("<hr>", "<p>", "<b>"),
      "<br> ටැගය Line Break සඳහා යොදයි."
    )
    addQ(
      "වෙබ් නිර්මාණය සහ HTML",
      "HTML හි ගණිතමය හෝ විද්‍යාත්මක සූත්‍රවල බලයක් ඉහළින් (Superscript) දැක්වීමට යොදන ටැගය කුමක්ද?",
      "sup ටැගය",
      listOf("sub ටැගය", "small ටැගය", "strong ටැගය"),
      "උඩුලකුණු සඳහා sup ටැගය ද යටලකුණු සඳහා sub ටැගය ද යොදයි."
    )
    addQ(
      "වෙබ් නිර්මාණය සහ HTML",
      "HTML හි රසායනික සූත්‍රවල අංක පහළින් (Subscript) දැක්වීමට යොදන ටැගය කුමක්ද?",
      "sub ටැගය",
      listOf("sup ටැගය", "em ටැගය", "mark ටැගය"),
      "යටලකුණු සඳහා sub ටැගය යොදාගනී."
    )
    addQ(
      "වෙබ් නිර්මාණය සහ HTML",
      "වෙබ් පිටුවක වෙනත් පිටුවකට අධිසබැඳියක් (Hyperlink) දැක්වීමට යොදන ටැගය කුමක්ද?",
      "<a>",
      listOf("<link>", "<href>", "<url>"),
      "<a> (Anchor) ටැගයේ href ගුණාංගය මඟින් සබැඳි ලිපිනය දක්වයි."
    )
    addQ(
      "වෙබ් නිර්මාණය සහ HTML",
      "වෙබ් පිටුවකට පින්තූරයක් ඇතුළත් කිරීමට යොදන ටැගය කුමක්ද?",
      "<img>",
      listOf("<image>", "<pic>", "<src>"),
      "<img> ටැගයේ src සහ alt ගුණාංග භාවිත වේ."
    )
    addQ(
      "වෙබ් නිර්මාණය සහ HTML",
      "HTML වගුවක තිරස් පේළියක් (Table Row) නිර්මාණය කිරීමට භාවිත කරන ටැගය කුමක්ද?",
      "<tr>",
      listOf("<td>", "<th>", "<table>"),
      "<tr> මඟින් වගු පේළියක් ද, <td> මඟින් දත්ත කොටුවක් ද සාදයි."
    )
    addQ(
      "වෙබ් නිර්මාණය සහ HTML",
      "HTML වගුවක තිරස් අතට තීරු කිහිපයක් ඒකාබද්ධ කිරීමට යොදන ගුණාංගය කුමක්ද?",
      "colspan",
      listOf("rowspan", "border", "cellpadding"),
      "colspan තිරස්ව තීරු එකතු කරන අතර rowspan සිරස්ව පේළි එකතු කරයි."
    )
    addQ(
      "පැතුරුම්පත් (Spreadsheets)",
      "පැතුරුම්පත් මෘදුකාංගයක ඕනෑම සූත්‍රයක් ආරම්භ කළ යුතු අනිවාර්ය සංකේතය කුමක්ද?",
      "සමාන ලකුණ (=)",
      listOf("ධන ලකුණ (+)", "තරු ලකුණ (*)", "ඩොලර් ලකුණ ($)"),
      "සූත්‍රයක් ගණනය කිරීමට '=' ලකුණ ඇතුළත් කළ යුතුය."
    )
    addQ(
      "පැතුරුම්පත් (Spreadsheets)",
      "Excel හි සෛල පරාසයක සංඛ්‍යාවල එකතුව සෙවීමට යොදන නිවැරදි ශ්‍රිතය කුමක්ද?",
      "=SUM(A1:A10)",
      listOf("=ADD(A1:A10)", "=TOTAL(A1:A10)", "=COUNT(A1:A10)"),
      "SUM ශ්‍රිතය පරාසයක සංඛ්‍යා එකතු කරයි."
    )
    addQ(
      "පැතුරුම්පත් (Spreadsheets)",
      "Excel හි සංඛ්‍යා පරාසයක සාමාන්‍යය සෙවීමට යොදන නිවැරදි ශ්‍රිතය කුමක්ද?",
      "=AVERAGE(B1:B10)",
      listOf("=MEAN(B1:B10)", "=AVG(B1:B10)", "=SUM(B1:B10)"),
      "AVERAGE ශ්‍රිතය මඟින් සාමාන්‍යය ගණනය කරයි."
    )
    addQ(
      "පද්ධති සංවර්ධන ජීවන චක්‍රය (SDLC)",
      "පැරණි පද්ධතිය සහ නව පද්ධතිය දෙකම එකවර කලක් ක්‍රියාත්මක කර ස්ථාවර වූ පසු පැරණි පද්ධතිය නවත්වන ක්‍රමය කුමක්ද?",
      "සමාන්තර ක්‍රියාත්මක කිරීම",
      listOf("සෘජු ක්‍රියාත්මක කිරීම", "නියමු ක්‍රියාත්මක කිරීම", "අදියරගත ක්‍රියාත්මක කිරීම"),
      "Parallel deployment ආරක්ෂිතම නමුත් පිරිවැය අධිකම පිහිටුවීමේ ක්‍රමයයි."
    )
    addQ(
      "පද්ධති සංවර්ධන ජීවන චක්‍රය (SDLC)",
      "පැරණි පද්ධතිය එක්වරම සම්පූර්ණයෙන්ම නවතා නව පද්ධතිය ක්ෂණිකව භාවිතයට ගැනීමේ ක්‍රමය කුමක්ද?",
      "සෘජු ක්‍රියාත්මක කිරීම",
      listOf("සමාන්තර ක්‍රියාත්මක කිරීම", "නියමු ක්‍රියාත්මක කිරීම", "අදියරගත ක්‍රියාත්මක කිරීම"),
      "Direct deployment වේගවත් නමුත් අසාර්ථක වීමේ අවදානම ඉහළය."
    )
    addQ(
      "පද්ධති සංවර්ධන ජීවන චක්‍රය (SDLC)",
      "මෘදුකාංගයේ එක් එක් තනි මොඩියුලය වෙන වෙනම පරීක්ෂා කිරීමේ පරීක්ෂණ අවස්ථාව කුමක්ද?",
      "ඒකක පරීක්ෂාව (Unit)",
      listOf("ඒකාබද්ධතා පරීක්ෂාව (Integration)", "පද්ධති පරීක්ෂාව (System)", "පිළිගැනීමේ පරීක්ෂාව (UAT)"),
      "Unit testing මඟින් කේතයේ තනි කොටස් වල දෝෂ කල්තියා සොයාගනී."
    )
    addQ(
      "පද්ධති සංවර්ධන ජීවන චක්‍රය (SDLC)",
      "පද්ධති සංවර්ධන ජීවන චක්‍රයේ දීර්ඝතම කාලයක් ගතවන සහ වැඩිම පිරිවැයක් දරන අවසාන අදියර කුමක්ද?",
      "පද්ධති නඩත්තුව",
      listOf("ශක්‍යතා අධ්‍යයනය", "අවශ්‍යතා විශ්ලේෂණය", "පද්ධති සැලසුම්කරණය"),
      "පද්ධතිය ස්ථාපනය කළ පසු දෝෂ නිවැරදි කිරීම සහ යාවත්කාලීන කිරීම නඩත්තු අදියරේ සිදුවේ."
    )
    addQ(
      "තොරතුරු ආරක්ෂාව සහ සදාචාරය",
      "විශ්වාසනීය ආයතනයක් ලෙස පෙනී සිටිමින් ව්‍යාජ ඊමේල් මඟින් මුරපද හා බැංකු තොරතුරු සොරකම් කිරීම කුමක්ද?",
      "තතුබෑම (Phishing)",
      listOf("ස්පෑම් (Spam)", "හැක් කිරීම (Hacking)", "වයිරස ප්‍රහාර (Viruses)"),
      "Phishing මඟින් රැවටිලි සහගත ලෙස සංවේදී දත්ත උදුරා ගනී."
    )
    addQ(
      "තොරතුරු ආරක්ෂාව සහ සදාචාරය",
      "අනවසරයෙන් ජාලයක් හරහා පරිගණකයකට ඇතුළුවීම වළක්වන ආරක්ෂක තාප්පය කුමක්ද?",
      "ෆයර්වෝල් (Firewall)",
      listOf("ප්‍රතිවයිරස (Antivirus)", "රවුටරය (Router)", "මෝඩමය (Modem)"),
      "Firewall මඟින් අනවශ්‍ය ජාල ගමනාගමනය නිරීක්ෂණය කර වළක්වයි."
    )
    addQ(
      "තොරතුරු ආරක්ෂාව සහ සදාචාරය",
      "පරිශීලකයාගේ ගොනු සංකේතනය කර අගුළු දමා, ඒවා මුදාහැරීමට කප්පම් මුදල් ඉල්ලන අනිෂ්ට මෘදුකාංගය කුමක්ද?",
      "රැන්සම්වෙයාර් (Ransomware)",
      listOf("ස්පයිවෙයාර් (Spyware)", "ඇඩ්වෙයාර් (Adware)", "කීලොගර් (Keylogger)"),
      "Ransomware ප්‍රහාර වලින් බේරීමට දත්ත උපස්ථ (Backup) තබාගැනීම වැදගත් වේ."
    )
    addQ(
      "තොරතුරු ආරක්ෂාව සහ සදාචාරය",
      "ධාරක ගොනුවක ආධාරයක් නොමැතිව පරිගණක ජාල ඔස්සේ ස්වයංක්‍රීයව ගුණනය වෙමින් පැතිරෙන අනිෂ්ට මෘදුකාංගය කුමක්ද?",
      "පරිගණක පණුවා (Worm)",
      listOf("ට්‍රෝජන් අශ්වයා (Trojan)", "කීලොගර් (Keylogger)", "ස්පයිවෙයාර් (Spyware)"),
      "Worms ජාල කලාප පළල අවහිර කරමින් වේගයෙන් පැතිරෙයි."
    )
    addQ(
      "තොරතුරු ආරක්ෂාව සහ සදාචාරය",
      "ප්‍රයෝජනවත් සාමාන්‍ය මෘදුකාංගයක් ලෙස වෙස්වලාගෙන පරිගණකයට ඇතුළු වී පසුපස දොරටුවක් සාදන අනිෂ්ට මෘදුකාංගය කුමක්ද?",
      "ට්‍රෝජන් අශ්වයා (Trojan)",
      listOf("පරිගණක පණුවා (Worm)", "පරිගණක වයිරස (Virus)", "ඇඩ්වෙයාර් (Adware)"),
      "Trojan Horse ස්වයංක්‍රීයව ගුණනය නොවන නමුත් හැකර්වරුන්ට ප්‍රවේශය ලබාදෙයි."
    )
    addQ(
      "තොරතුරු ආරක්ෂාව සහ සදාචාරය",
      "පරිගණක දත්ත අහඹු ලෙස විනාශ වීමෙන් ආරක්ෂා වීමට වෙනත් මාධ්‍යයක පිටපතක් තබා ගැනීම කුමක්ද?",
      "උපස්ථ පිටපත් තැබීම (Backup)",
      listOf("ආකෘතිකරණය (Formatting)", "මකා දැමීම (Deleting)", "සම්පීඩනය (Compression)"),
      "Backup මඟින් දත්ත අහිමි වූ විට නැවත ලබාගත හැක."
    )
    addQ(
      "නූතන තොරතුරු තාක්ෂණ ප්‍රවණතා",
      "දෛනික භෞතික උපකරණවලට සංවේදක සහ අන්තර්ජාල සබඳතා සවිකර දත්ත හුවමාරු කරගැනීමේ තාක්ෂණය කුමක්ද?",
      "IoT",
      listOf("VPN", "FTP", "DNS"),
      "Internet of Things (IoT) ස්මාර්ට් නිවාස හා ස්මාර්ට් කෘෂිකර්මයේදී භාවිත වේ."
    )
    addQ(
      "නූතන තොරතුරු තාක්ෂණ ප්‍රවණතා",
      "අන්තර්ජාලය ඔස්සේ අවසාන පරිශීලකයාට සෘජුවම මෘදුකාංග සේවාවක් ලෙස ලබාදෙන වලාකුළු ආකෘතිය කුමක්ද?",
      "SaaS",
      listOf("IaaS", "PaaS", "DaaS"),
      "Software as a Service (SaaS) සඳහා Google Docs සහ Microsoft 365 උදාහරණ වේ."
    )

    return list
  }

  /**
   * Generates MCQs from SubjectMaster categories where distractors are strictly selected
   * from the SAME category, completely eliminating cross-topic mismatches (e.g. HTML tags on programming questions)
   * and filtering out meta exam-tip points or unbalanced paragraph options.
   */
  private fun buildWithinCategoryIctPool(categories: List<SubjectMasterCategory>): List<QSpec> {
    val result = ArrayList<QSpec>(categories.size * 40)

    for (cat in categories) {
      if (cat.id.startsWith("padded_cat_")) continue
      val validPoints = cat.points.filter { pt ->
        val t = pt.title
        val d = pt.detail
        !t.contains("ප්‍රධාන කරුණ ") &&
          !t.contains("වැදගත් කරුණ ") &&
          !t.contains("විභාග උපදෙස") &&
          !t.contains("විභාග ඇඳීම් උපදෙස") &&
          !t.contains("රන් රීතිය") &&
          !d.contains("O/L විභාග") &&
          !d.contains("ලකුණු හිමිවේ") &&
          !d.contains("ලකුණු නොලැබී") &&
          !d.contains("\n")
      }
      val n = validPoints.size
      if (n < 4) continue

      for (i in 0 until n) {
        val pt = validPoints[i]
        val rawTitle = pt.title
          .replace(Regex("^(අදියර|පුනරාවර්තන ව්‍යුහය|සම්බන්ධතා වර්ග|සබඳතා වර්ග|මාර්ගගත සම්ප්‍රේෂණ මාධ්‍ය|බූලීය අනන්‍යතා|ප්‍රධාන යෙදුම් ප්‍රොටෝකෝල|වලාකුළු සේවා ආකෘති)\\s*[0-9]*\\s*:\\s*"), "")
          .trim()
        val cleanTitle = cleanIctOption(rawTitle)
        val cleanDetail = cleanIctText(pt.detail)
        if (cleanTitle.length < 2 || cleanDetail.length < 15) continue
        // Avoid stem leaking the exact answer title
        if (cleanDetail.contains(cleanTitle, ignoreCase = true) && cleanTitle.length > 4) continue

        // Find 3 distinct distractors from the SAME category with balanced lengths
        val candidateDists = validPoints.indices
          .filter { it != i }
          .map { idx -> validPoints[idx] }
          .map { dPt ->
            val dt = cleanIctOption(
              dPt.title
                .replace(Regex("^(අදියර|පුනරාවර්තන ව්‍යුහය|සම්බන්ධතා වර්ග|සබඳතා වර්ග|මාර්ගගත සම්ප්‍රේෂණ මාධ්‍ය|බූලීය අනන්‍යතා|ප්‍රධාන යෙදුම් ප්‍රොටෝකෝල|වලාකුළු සේවා ආකෘති)\\s*[0-9]*\\s*:\\s*"), "")
                .trim()
            )
            dt to cleanIctText(dPt.detail)
          }

        // Angle 1: Concept identification from description
        val titleCands = candidateDists
          .map { it.first }
          .filter { it.isNotBlank() && it != cleanTitle }
          .distinct()
          .sortedBy { abs(it.length - cleanTitle.length) }
          .take(3)

        if (titleCands.size == 3 && isBalanced(cleanTitle, titleCands)) {
          val stem1 = "\"$cleanDetail\" යනුවෙන් හඳුන්වනු ලබන්නේ කුමක්ද?"
          result.add(
            QSpec(
              topic = cat.titleSinhala,
              questionText = stem1,
              correct = cleanTitle,
              distractors = titleCands,
              explanation = "$cleanTitle — $cleanDetail"
            )
          )
        }

        // Angle 2: Definition query (only if concise & balanced across all 4 options)
        if (cleanDetail.length <= 125) {
          val detailCands = candidateDists
            .map { it.second }
            .filter { it.isNotBlank() && it != cleanDetail && it.length <= 135 }
            .distinct()
            .sortedBy { abs(it.length - cleanDetail.length) }
            .take(3)

          if (detailCands.size == 3 && isBalanced(cleanDetail, detailCands)) {
            val stem2 = "තොරතුරු තාක්ෂණයේ '$cleanTitle' පිළිබඳ නිවැරදි ප්‍රකාශය කුමක්ද?"
            result.add(
              QSpec(
                topic = cat.titleSinhala,
                questionText = stem2,
                correct = cleanDetail,
                distractors = detailCands,
                explanation = "$cleanTitle — $cleanDetail"
              )
            )
          }
        }
      }
    }

    return result
  }

  /**
   * Builds ShortAnswer ICT MCQs ensuring distractors are selected from the SAME topic,
   * compatible answer type (numeric vs text), and balanced length.
   */
  private fun buildWithinTopicShortAnswersIct(): List<QSpec> {
    val allItems = ArrayList<ShortAnswerQuestion>(400)
    for (g in listOf("10", "11")) {
      for (setNum in 1..20) {
        allItems.addAll(ShortAnswerMasterRepository.getQuestions(g, "ICT", setNum))
      }
    }
    if (allItems.size < 4) return emptyList()

    val byTopic = allItems.groupBy { it.topic }
    val result = ArrayList<QSpec>(allItems.size)

    for ((_, items) in byTopic) {
      val candidates = items.mapNotNull { item ->
        val rawQ = cleanIctText(item.question.trim())
        // Skip binary yes/no or true/false comparison questions that do not fit 4-option MCQs
        if (rawQ.contains("නැතහොත්") || rawQ.contains("සත්‍යද අසත්‍යද") || rawQ.contains("විය යුතුද")) {
          return@mapNotNull null
        }
        val rawAns = item.sampleIdealAnswer.trim().ifBlank { item.keyPoints.joinToString(", ") }
        val ans = cleanIctOption(rawAns)
          .removeSuffix(" වේ.")
          .removeSuffix(" වේ")
          .trim()
        if (rawQ.length < 10 || ans.length < 2 || ans.length > 75 || ans.contains("\n")) {
          null
        } else {
          Triple(item, rawQ, ans)
        }
      }.distinctBy { it.second.lowercase() }

      val n = candidates.size
      if (n < 4) continue

      for (idx in candidates.indices) {
        val (item, qText, ans) = candidates[idx]
        val ansIsNumeric = ans.all { it.isDigit() || it in " ,.-+()₂₈₁₀₁₆" }
        val qIsHtml = qText.contains("HTML", ignoreCase = true) || qText.contains("ටැග")

        val distractors = candidates.indices
          .filter { it != idx }
          .map { candidates[it].third }
          .filter { cand ->
            cand != ans &&
              cand.isNotBlank() &&
              (cand.all { ch -> ch.isDigit() || ch in " ,.-+()₂₈₁₀₁₆" } == ansIsNumeric) &&
              (qIsHtml || (!cand.contains("<") && !cand.contains(">")))
          }
          .distinct()
          .sortedBy { abs(it.length - ans.length) }
          .take(3)

        if (distractors.size == 3 && isBalanced(ans, distractors)) {
          result.add(
            QSpec(
              topic = item.topic,
              questionText = qText,
              correct = ans,
              distractors = distractors,
              explanation = "${item.topic} — ${cleanIctText(item.officialMarkingScheme)}".trim()
            )
          )
        }
      }
    }
    return result
  }

  private fun buildParametricIctBuckets(): List<List<QSpec>> {
    val decToBin = ArrayList<QSpec>(140)
    for (d in 12..151) {
      val bin = Integer.toBinaryString(d)
      val extras = listOf(
        Integer.toBinaryString(d + 1),
        Integer.toBinaryString(d - 1),
        Integer.toBinaryString(d xor 1),
        Integer.toBinaryString(d + 2),
        Integer.toBinaryString(d + 4)
      ).filter { it != bin }.distinct().take(3)
      decToBin.add(
        QSpec(
          topic = "සංඛ්‍යා පද්ධති - ද්විමය",
          questionText = "දශම සංඛ්‍යාවක් වන ${d}₁₀ හි නිවැරදි ද්විමය (Binary) නිරූපණය කුමක්ද?",
          correct = "($bin)₂",
          distractors = extras.map { "($it)₂" },
          explanation = "$d සංඛ්‍යාව අඛණ්ඩව 2න් බෙදා ශේෂ පහළ සිට ඉහළට ලියූ විට ($bin)₂ ලැබේ."
        )
      )
    }

    val binToDec = ArrayList<QSpec>(90)
    for (d in 152..241) {
      val bin = Integer.toBinaryString(d)
      binToDec.add(
        QSpec(
          topic = "සංඛ්‍යා පද්ධති - දශම පරිවර්තනය",
          questionText = "ද්විමය සංඛ්‍යාවක් වන ($bin)₂ හි තුල්‍ය දශම (Decimal) අගය කොපමණද?",
          correct = "${d}₁₀",
          distractors = listOf("${d + 2}₁₀", "${d - 2}₁₀", "${d + 4}₁₀"),
          explanation = "($bin)₂ හි ස්ථානීය අගයන් එකතු කළ විට ${d}₁₀ ලැබේ."
        )
      )
    }

    val hexOctBin = ArrayList<QSpec>(240)
    for (d in 25..84) {
      val hex = Integer.toHexString(d).uppercase()
      val h1 = Integer.toHexString(d + 1).uppercase()
      val h2 = Integer.toHexString(d - 1).uppercase()
      val h3 = Integer.toHexString(d + 3).uppercase()
      hexOctBin.add(
        QSpec(
          topic = "සංඛ්‍යා පද්ධති - ෂඩ්දශමය",
          questionText = "දශම සංඛ්‍යාවක් වන ${d}₁₀ ෂඩ්දශමය (Hexadecimal) සංඛ්‍යාවක් ලෙස දැක්වූ විට කුමක්ද?",
          correct = "(${hex})₁₆",
          distractors = listOf("(${h1})₁₆", "(${h2})₁₆", "(${h3})₁₆"),
          explanation = "$d අගය 16න් බෙදා ශේෂ ගත් විට (${hex})₁₆ ලැබේ."
        )
      )
    }
    for (d in 70..129) {
      val oct = Integer.toOctalString(d)
      val o1 = Integer.toOctalString(d + 1)
      val o2 = Integer.toOctalString(d - 1)
      val o3 = Integer.toOctalString(d + 2)
      hexOctBin.add(
        QSpec(
          topic = "සංඛ්‍යා පද්ධති - අෂ්ටමය",
          questionText = "දශම සංඛ්‍යාවක් වන ${d}₁₀ අෂ්ටමය (Octal) පද්ධතියෙන් දැක්වූ විට ලැබෙන්නේ කුමක්ද?",
          correct = "(${oct})₈",
          distractors = listOf("(${o1})₈", "(${o2})₈", "(${o3})₈"),
          explanation = "$d අගය 8න් බෙදා ශේෂ ගත් විට (${oct})₈ ලැබේ."
        )
      )
    }
    for (d in 18..77) {
      val bin8 = Integer.toBinaryString(d).padStart(8, '0')
      val hex = Integer.toHexString(d).uppercase().padStart(2, '0')
      val h1 = Integer.toHexString(d + 1).uppercase().padStart(2, '0')
      val h2 = Integer.toHexString(d xor 2).uppercase().padStart(2, '0')
      val h3 = Integer.toHexString(d + 4).uppercase().padStart(2, '0')
      val extras = listOf(h1, h2, h3, Integer.toHexString(d + 5).uppercase().padStart(2, '0'))
        .filter { it != hex }.distinct().take(3)
      hexOctBin.add(
        QSpec(
          topic = "සංඛ්‍යා පද්ධති - ද්විමය සිට ෂඩ්දශමය",
          questionText = "ද්විමය සංඛ්‍යාවක් වන ($bin8)₂ හි තුල්‍ය ෂඩ්දශමය (Hexadecimal) අගය කුමක්ද?",
          correct = "(${hex})₁₆",
          distractors = extras.map { "(${it})₁₆" },
          explanation = "බිටු 4 බැගින් කාණ්ඩ කළ විට (${hex})₁₆ ලැබේ."
        )
      )
    }
    for (d in 10..69) {
      val bin6 = Integer.toBinaryString(d).padStart(6, '0')
      val oct = Integer.toOctalString(d).padStart(2, '0')
      val extras = listOf(
        Integer.toOctalString(d + 1).padStart(2, '0'),
        Integer.toOctalString(d - 1).padStart(2, '0'),
        Integer.toOctalString(d xor 1).padStart(2, '0'),
        Integer.toOctalString(d + 3).padStart(2, '0')
      ).filter { it != oct }.distinct().take(3)
      hexOctBin.add(
        QSpec(
          topic = "සංඛ්‍යා පද්ධති - ද්විමය සිට අෂ්ටමය",
          questionText = "ද්විමය සංඛ්‍යාවක් වන ($bin6)₂ හි තුල්‍ය අෂ්ටමය (Octal) අගය කුමක්ද?",
          correct = "(${oct})₈",
          distractors = extras.map { "(${it})₈" },
          explanation = "බිටු 3 බැගින් කාණ්ඩ කළ විට (${oct})₈ ලැබේ."
        )
      )
    }

    val binaryArithAndStorage = ArrayList<QSpec>(180)
    for (i in 1..60) {
      val a = 5 + i
      val b = 3 + (i % 19)
      val sum = a + b
      val binA = Integer.toBinaryString(a)
      val binB = Integer.toBinaryString(b)
      val binSum = Integer.toBinaryString(sum)
      val extras = listOf(
        Integer.toBinaryString(sum + 1),
        Integer.toBinaryString(sum - 1),
        Integer.toBinaryString(sum + 2),
        Integer.toBinaryString(sum xor 2)
      ).filter { it != binSum }.distinct().take(3)
      binaryArithAndStorage.add(
        QSpec(
          topic = "ද්විමය ගණිත කර්ම",
          questionText = "($binA)₂ + ($binB)₂ ද්විමය එකතු කිරීමේ ප්‍රතිඵලය කුමක්ද?",
          correct = "($binSum)₂",
          distractors = extras.map { "($it)₂" },
          explanation = "$a + $b = $sum එනම් ($binSum)₂ වේ."
        )
      )
    }
    for (k in 1..40) {
      val kb = k * 2
      binaryArithAndStorage.add(
        QSpec(
          topic = "දත්ත ගබඩා ධාරිතාව",
          questionText = "පරිගණක ගොනුවක ප්‍රමාණය ${kb} KB නම්, එහි අඩංගු බයිට් (Bytes) ගණන කොපමණද?",
          correct = "${kb * 1024} Bytes",
          distractors = listOf("${kb * 1000} Bytes", "${kb * 512} Bytes", "${kb * 2048} Bytes"),
          explanation = "1 KB = 1024 Bytes බැවින් ${kb} × 1024 = ${kb * 1024} Bytes වේ."
        )
      )
    }
    for (m in 1..40) {
      val gb = m * 4
      binaryArithAndStorage.add(
        QSpec(
          topic = "දත්ත ගබඩා ධාරිතාව",
          questionText = "මතක ධාරිතාව ${gb} GB යනු මෙගාබයිට් (MB) කීයකට සමානද?",
          correct = "${gb * 1024} MB",
          distractors = listOf("${gb * 1000} MB", "${gb * 512} MB", "${gb * 2048} MB"),
          explanation = "1 GB = 1024 MB බැවින් ${gb} × 1024 = ${gb * 1024} MB වේ."
        )
      )
    }
    for (m in 1..40) {
      val mb = m * 3
      binaryArithAndStorage.add(
        QSpec(
          topic = "දත්ත ගබඩා ධාරිතාව",
          questionText = "මතක ධාරිතාව ${mb} MB යනු කිලෝබයිට් (KB) කීයකට සමානද?",
          correct = "${mb * 1024} KB",
          distractors = listOf("${mb * 1000} KB", "${mb * 512} KB", "${mb * 2048} KB"),
          explanation = "1 MB = 1024 KB බැවින් ${mb} × 1024 = ${mb * 1024} KB වේ."
        )
      )
    }

    val logicGates = ArrayList<QSpec>(90)
    for (i in 0..89) {
      val a = (i shr 2) and 1
      val b = (i shr 1) and 1
      val c = i and 1
      val mode = i % 9
      val (expr, res) = when (mode) {
        0 -> "(A AND B) OR C" to ((a and b) or c)
        1 -> "(A OR B) AND C" to ((a or b) and c)
        2 -> "NOT(A AND B) OR C" to (((a and b) xor 1) or c)
        3 -> "(A XOR B) AND C" to ((a xor b) and c)
        4 -> "NOT(A OR B) AND (NOT C)" to (((a or b) xor 1) and (c xor 1))
        5 -> "(NOT A) AND (B OR C)" to ((a xor 1) and (b or c))
        6 -> "A NAND (B OR C)" to ((a and (b or c)) xor 1)
        7 -> "(A NOR B) XOR C" to (((a or b) xor 1) xor c)
        else -> "(A AND C) OR (NOT B)" to ((a and c) or (b xor 1))
      }
      val wrongBit = if (res == 1) 0 else 1
      val ctxWords = listOf(
        "ඩිජිටල් පරිපථයක", "තර්ක ගේට්ටු පද්ධතියක", "මධ්‍යම සැකසුම් තර්ක ඒකකයේ", "සංවේදක පාලකයක",
        "ස්වයංක්‍රීය අගුලක", "රොබෝ තර්ක පුවරුවක", "තාර්කික ද්වාර සැලසුමක", "පරිගණක තර්ක පරිපථයක",
        "ආරක්ෂක සංඥා පරිපථයක"
      )
      val ctx = ctxWords[i % ctxWords.size]
      val vars = when ((i / 9) % 3) {
        0 -> Triple("A", "B", "C")
        1 -> Triple("X", "Y", "Z")
        else -> Triple("P", "Q", "R")
      }
      val customExpr = expr.replace("A", vars.first).replace("B", vars.second).replace("C", vars.third)
      logicGates.add(
        QSpec(
          topic = "තාර්කික ද්වාර",
          questionText = "$ctx ${vars.first} = $a, ${vars.second} = $b සහ ${vars.third} = $c ආදාන ලබා දුන් විට '$customExpr' ප්‍රකාශනයේ ප්‍රතිදානය කුමක්ද?",
          correct = if (res == 1) "1 (සත්‍ය)" else "0 (අසත්‍ය)",
          distractors = listOf(
            if (wrongBit == 1) "1 (සත්‍ය)" else "0 (අසත්‍ය)",
            "අනිර්ණිත අගය (Z)",
            "දෝෂ තත්ත්වය (Error)"
          ),
          explanation = "${vars.first}=$a, ${vars.second}=$b, ${vars.third}=$c ආදේශ කළ විට ප්‍රතිදානය $res වේ."
        )
      )
    }

    val excelAndCode = ArrayList<QSpec>(120)
    for (i in 1..120) {
      val x = 10 + i
      val y = 20 + i
      val z = 30 + i
      when (i % 4) {
        0 -> excelAndCode.add(
          QSpec(
            topic = "පැතුරුම්පත් (Spreadsheets)",
            questionText = "Excel හි A1=$x, A2=$y, A3=$z නම් =SUM(A1:A3) සූත්‍රය මගින් ලැබෙන අගය කීයද?",
            correct = "${x + y + z}",
            distractors = listOf("${(x + y + z) / 3}", "$z", "${x + y}"),
            explanation = "SUM(A1:A3) = $x + $y + $z = ${x + y + z}."
          )
        )
        1 -> excelAndCode.add(
          QSpec(
            topic = "පැතුරුම්පත් (Spreadsheets)",
            questionText = "Excel හි B1=$x, B2=$y, B3=$z නම් =AVERAGE(B1:B3) ශ්‍රිතයේ ප්‍රතිදානය කීයද?",
            correct = "${(x + y + z) / 3}",
            distractors = listOf("${x + y + z}", "$x", "$z"),
            explanation = "AVERAGE(B1:B3) = ($x + $y + $z) / 3 = ${(x + y + z) / 3}."
          )
        )
        2 -> excelAndCode.add(
          QSpec(
            topic = "පැතුරුම්පත් (Spreadsheets)",
            questionText = "Excel හි C1=$x, C2=${z + 15}, C3=$y නම් =MAX(C1:C3) - MIN(C1:C3) හි අගය කීයද?",
            correct = "${(z + 15) - x}",
            distractors = listOf("${z + 15}", "$x", "${y - x}"),
            explanation = "MAX = ${z + 15}, MIN = $x. වෙනස = ${(z + 15) - x}."
          )
        )
        else -> excelAndCode.add(
          QSpec(
            topic = "ක්‍රමලේඛනය (Python)",
            questionText = "Python කේතයේ a = $x; b = ${x + 5}; print(a * 2 + b) ක්‍රියාත්මක කළ විට තිරයේ දිස්වන ප්‍රතිදානය කුමක්ද?",
            correct = "${x * 2 + x + 5}",
            distractors = listOf("${x + x + 5}", "${x * 3}", "${x * 2}"),
            explanation = "($x × 2) + ${x + 5} = ${x * 2 + x + 5}."
          )
        )
      }
    }

    return listOf(decToBin, binToDec, hexOctBin, binaryArithAndStorage, logicGates, excelAndCode)
  }
}
