package com.example

import com.example.ExamQuestionHelper.QSpec
import com.example.ExamQuestionHelper.dedupPool
import com.example.ExamQuestionHelper.quizQuestionToSpec
import com.example.ExamQuestionHelper.selectFromMasterPool
import kotlin.math.abs

/**
 * 100% G.C.E. O/L Business & Accounting Studies (ව්‍යාපාර හා ගිණුම්කරණ අධ්‍යයනය)
 * Question Bank for Live Exam Hall.
 *
 * Design guarantees:
 * - Balanced ~50% Business Studies theory + ~50% Accounting (theory, double entry, calculations).
 * - Clean, natural Sinhala without parenthetical English account tags or English bracket glosses.
 * - Numerical / calculation questions always provide 4 directly relevant numerical options matching the key.
 * - ZERO unnatural length padding or artificial filler words on any option.
 * - >= 1,800 strictly unique questions interleaved round-robin so every 60-question paper is balanced.
 */
object CommerceMockPoolHelper {

  private val pool: List<QSpec> by lazy { buildMasterPool() }
  private val slotCache = java.util.concurrent.ConcurrentHashMap<Long, IntArray>()

  private fun balancedSlot(grade: String, term: Int, paperIdx: Int, qNum: Int): Int {
    val g = if (grade.contains("11")) 1 else 0
    val key = g * 10000L + term * 100L + paperIdx
    val slots = slotCache.computeIfAbsent(key) {
      val arr = IntArray(60) { it % 4 }
      val rng = java.util.Random(g * 3007L + term * 419L + paperIdx * 1009L)
      for (i in 59 downTo 1) {
        val j = rng.nextInt(i + 1)
        val tmp = arr[i]
        arr[i] = arr[j]
        arr[j] = tmp
      }
      arr
    }
    return slots[(qNum - 1).coerceIn(0, 59)]
  }

  fun getQuestion(grade: String, term: Int, paperIdx: Int, qNum: Int): MockExamQuestion {
    val base = selectFromMasterPool(pool, grade, term, paperIdx, qNum)
    val desiredSlot = balancedSlot(grade, term, paperIdx, qNum)
    val currentSlot = base.correctOption - 1
    if (currentSlot == desiredSlot || currentSlot !in 0..3) return base
    val swapped = base.options.toMutableList()
    val tmp = swapped[currentSlot]
    swapped[currentSlot] = swapped[desiredSlot]
    swapped[desiredSlot] = tmp
    return base.copy(options = swapped, correctOption = desiredSlot + 1)
  }

  // Removes parenthetical English translations/account tags like (Cash A/C), (Needs), (Wants), etc.
  private val englishParenRegex = Regex("\\s*\\([^)]*[A-Za-z][^)]*\\)")
  private val emptyParenRegex = Regex("\\(\\s*\\)")

  fun cleanCommerceText(raw: String): String {
    var s = raw.trim()
    s = s.replace(englishParenRegex, "")
    s = s.replace(emptyParenRegex, "")
    s = s.replace(Regex("\\s+"), " ").trim()
    return s
  }

  fun cleanCommerceOption(raw: String): String {
    var s = ExamQuestionHelper.normalizeOption(raw)
    s = cleanCommerceText(s)
    // Remove duplicate consecutive tokens
    val words = s.split(Regex("\\s+")).filter { it.isNotBlank() }
    val deduped = mutableListOf<String>()
    for (w in words) {
      if (deduped.isEmpty() || deduped.last() != w) {
        deduped.add(w)
      }
    }
    s = deduped.joinToString(" ").trim()
    // Strip inconsistent trailing " වේ." or " වේ"
    if (s.endsWith(" වේ.") || s.endsWith(" වේ")) {
      val stripped = s.removeSuffix(" වේ.").removeSuffix(" වේ").trim()
      if (stripped.length >= 2) s = stripped
    }
    return s.trimEnd(',').trim()
  }

  private fun isNaturallyBalanced(correct: String, distractors: List<String>): Boolean {
    val all = listOf(correct) + distractors
    if (all.size != 4 || all.any { it.isBlank() } || all.distinct().size != 4) return false
    val lengths = all.map { it.length }
    val minLen = lengths.minOrNull() ?: 1
    val maxLen = lengths.maxOrNull() ?: 1
    val ratio = maxLen.toDouble() / minLen.coerceAtLeast(1)
    if (maxLen >= 42 && ratio >= 2.2) return false
    return true
  }

  private fun fmt(amount: Int): String = "%,d".format(amount)

  private fun buildMasterPool(): List<QSpec> {
    val curatedBusiness = buildCuratedBusinessStudiesMcqs()
    val curatedAccounting = buildCuratedAccountingMcqs()
    val quizApplied = buildCleanedQuizAppliedCommerce()
    val (smBusiness, smAccounting) = buildWithinCategoryCommercePools()
    val bsCalcBuckets = buildParametricBusinessStudiesBuckets() // 7 BS numerical domains (~350 items)
    val accCalcBuckets = buildParametricAccountingBuckets() // 10 Acc calculation domains (~460 items)
    val doubleEntry = buildCleanDoubleEntryPool() // ~460 items

    // Interleave 1-to-1 Business Studies and Accounting chunks so every 60-question paper
    // delivers an authentic ~50% Business Studies + ~50% Accounting G.C.E. O/L exam experience.
    val deChunks = doubleEntry.chunked((doubleEntry.size / 4).coerceAtLeast(1))
    val smBsChunks = smBusiness.chunked((smBusiness.size / 4).coerceAtLeast(1))
    val smAccChunks = smAccounting.chunked((smAccounting.size / 3).coerceAtLeast(1))
    val bsCalcAll = bsCalcBuckets.flatten()
    val bsCalcChunks = bsCalcAll.chunked((bsCalcAll.size / 4).coerceAtLeast(1))
    val accCalcPart1 = accCalcBuckets.take(5).flatten()
    val accCalcPart2 = accCalcBuckets.drop(5).flatten()
    val accCalc1Chunks = accCalcPart1.chunked((accCalcPart1.size / 3).coerceAtLeast(1))
    val accCalc2Chunks = accCalcPart2.chunked((accCalcPart2.size / 3).coerceAtLeast(1))

    val bsApplied = quizApplied.filterIndexed { idx, _ -> idx / 10 in listOf(0, 1, 6, 7, 8, 9) }
    val accApplied = quizApplied.filterIndexed { idx, _ -> idx / 10 in listOf(2, 3, 4, 5) }

    val orderedBuckets = ArrayList<List<QSpec>>()
    orderedBuckets.add(curatedBusiness)
    orderedBuckets.add(curatedAccounting)
    orderedBuckets.add(bsApplied)
    orderedBuckets.add(accApplied)
    if (smBsChunks.isNotEmpty()) orderedBuckets.add(smBsChunks[0])
    if (accCalc1Chunks.isNotEmpty()) orderedBuckets.add(accCalc1Chunks[0])
    if (bsCalcChunks.isNotEmpty()) orderedBuckets.add(bsCalcChunks[0])
    if (deChunks.isNotEmpty()) orderedBuckets.add(deChunks[0])
    if (smBsChunks.size > 1) orderedBuckets.add(smBsChunks[1])
    if (smAccChunks.isNotEmpty()) orderedBuckets.add(smAccChunks[0])
    if (bsCalcChunks.size > 1) orderedBuckets.add(bsCalcChunks[1])
    if (accCalc2Chunks.isNotEmpty()) orderedBuckets.add(accCalc2Chunks[0])
    if (smBsChunks.size > 2) orderedBuckets.add(smBsChunks[2])
    if (deChunks.size > 1) orderedBuckets.add(deChunks[1])
    if (bsCalcChunks.size > 2) orderedBuckets.add(bsCalcChunks[2])
    if (accCalc1Chunks.size > 1) orderedBuckets.add(accCalc1Chunks[1])
    if (smBsChunks.size > 3) orderedBuckets.add(smBsChunks[3])
    if (smAccChunks.size > 1) orderedBuckets.add(smAccChunks[1])
    if (bsCalcChunks.size > 3) orderedBuckets.add(bsCalcChunks[3])
    if (deChunks.size > 2) orderedBuckets.add(deChunks[2])
    if (accCalc2Chunks.size > 1) orderedBuckets.add(accCalc2Chunks[1])
    if (smAccChunks.size > 2) orderedBuckets.add(smAccChunks[2])
    if (accCalc1Chunks.size > 2) orderedBuckets.add(accCalc1Chunks[2])
    if (deChunks.size > 3) orderedBuckets.add(deChunks[3])
    if (accCalc2Chunks.size > 2) orderedBuckets.add(accCalc2Chunks[2])

    val interleaved = ArrayList<QSpec>(2500)
    val maxLen = orderedBuckets.maxOfOrNull { it.size } ?: 0
    for (i in 0 until maxLen) {
      for (b in orderedBuckets) {
        if (i < b.size) interleaved.add(b[i])
      }
    }

    val sanitized = interleaved.mapNotNull { spec ->
      val cleanQ = cleanCommerceText(ExamQuestionHelper.cleanStem(spec.questionText))
      if (cleanQ.isBlank()) return@mapNotNull null
      val cleanCorrect = cleanCommerceOption(spec.correct)
      val cleanDs = spec.distractors
        .map { cleanCommerceOption(it) }
        .filter { it.isNotBlank() && it != cleanCorrect }
        .distinct()
        .take(3)
      if (!isNaturallyBalanced(cleanCorrect, cleanDs)) return@mapNotNull null
      spec.copy(
        questionText = cleanQ,
        correct = cleanCorrect,
        distractors = cleanDs,
        explanation = cleanCommerceText(spec.explanation)
      )
    }

    return dedupPool(sanitized)
  }

  private fun buildCleanedQuizAppliedCommerce(): List<QSpec> {
    val out = ArrayList<QSpec>(100)
    for (setIdx in 1..10) {
      for (qIdx in 1..10) {
        val qq = QuizBankApplied.getCommerceQuestion("10", setIdx, qIdx, qIdx, "ව්‍යාපාර හා ගිණුම්කරණය")
        val spec = quizQuestionToSpec("ව්‍යාපාර හා ගිණුම්කරණ අධ්‍යයනය", qq)
        val refined = when {
          spec.questionText.contains("භාණ්ඩ සහ සේවා අතර ප්‍රධාන වෙනස") -> spec.copy(
            correct = "භාණ්ඩ ස්පර්ශ කළ හැකි ද්‍රව්‍ය වන අතර සේවා අස්පර්ශනීය වේ",
            distractors = listOf(
              "භාණ්ඩ ගබඩා කළ නොහැකි අතර සේවා ගබඩා කළ හැකිය",
              "සේවා මුදලට මිලදී ගත හැකි අතර භාණ්ඩ නොමිලේ ලැබේ",
              "සේවා නිෂ්පාදනය කිරීමට නිෂ්පාදන සාධක අවශ්‍ය නොවේ"
            )
          )
          spec.questionText.contains("නිෂ්පාදන සාධක 4") -> spec.copy(
            correct = "භූමිය, ශ්‍රමය, ප්‍රාග්ධනය, ව්‍යවසායකත්වය",
            distractors = listOf(
              "භූමිය, මුදල්, වෙළඳපොළ, පාරිභෝගිකයන්",
              "ලාභය, ආදායම, වියදම, ප්‍රාග්ධනය",
              "අමුද්‍රව්‍ය, යන්ත්‍රසූත්‍ර, ප්‍රවාහනය, රක්ෂණය"
            )
          )
          spec.questionText.contains("ව්‍යාපාරයක සමාජීය වගකීම") -> spec.copy(
            correct = "පරිසරය හා සමාජයට යහපතක් වන අයුරින් ව්‍යාපාර කටයුතු කිරීම",
            distractors = listOf(
              "ව්‍යාපාරයේ කෙටිකාලීන ලාභය උපරිම කිරීමට පමණක් ක්‍රියා කිරීම",
              "රජයට ගෙවිය යුතු සෘජු බදු මුදල් අවම කර ගැනීමට ක්‍රියා කිරීම",
              "නිෂ්පාදන පිරිවැය අඩු කිරීමට සේවක සංඛ්‍යාව කප්පාදු කිරීම"
            )
          )
          spec.questionText.contains("තනි පුද්ගල ව්‍යාපාරයක පවතින ප්‍රධානතම අවාසිය") -> spec.copy(
            correct = "අසීමිත වගකීම",
            distractors = listOf("තීරණ ගැනීම ප්‍රමාද වීම", "ලාභය බෙදාගැනීමට සිදුවීම", "ලියාපදිංචි නීති සංකීර්ණ වීම")
          )
          spec.questionText.contains("පෞද්ගලික සීමාසහිත සමාගමක") -> spec.copy(
            correct = "අවම 1, උපරිම 50",
            distractors = listOf("අවම 2, උපරිම 20", "අවම 7, උපරිම 50", "අවම 2, සීමාවක් නැත")
          )
          spec.questionText.contains("මහජනතාවට කොටස් නිකුත් කර") -> spec.copy(
            correct = "පොදු සීමාසහිත සමාගම",
            distractors = listOf("පෞද්ගලික සීමාසහිත සමාගම", "තනි පුද්ගල ව්‍යාපාරය", "හවුල් ව්‍යාපාරය")
          )
          spec.questionText.contains("සමාගමක සැබෑ හිමිකරුවන්") -> spec.copy(
            correct = "සාමාන්‍ය කොටස්කරුවන්",
            distractors = listOf("අධ්‍යක්ෂ මණ්ඩලය", "සේවක මණ්ඩලය", "වෙළඳ ණයහිමියන්")
          )
          spec.questionText.contains("වත්කමක් වැඩිවන විට සහ වියදමක් සිදුවන විට") -> spec.copy(
            correct = "හර කළ යුතුය",
            distractors = listOf("බැර කළ යුතුය", "ප්‍රාග්ධනයට එකතු කළ යුතුය", "වගකීම් ලෙස සැලකිය යුතුය")
          )
          spec.questionText.contains("වගකීමක් හෝ ආදායමක් වැඩිවන විට") -> spec.copy(
            correct = "බැර කළ යුතුය",
            distractors = listOf("හර කළ යුතුය", "ගැනිලි ලෙස සැලකිය යුතුය", "වත්කමකින් අඩු කළ යුතුය")
          )
          spec.questionText.contains("හිමිකරු විසින් ව්‍යාපාරයට මුදලින් රු. 100,000") -> spec.copy(
            correct = "මුදල් ගිණුම හර, ප්‍රාග්ධන ගිණුම බැර",
            distractors = listOf(
              "ප්‍රාග්ධන ගිණුම හර, මුදල් ගිණුම බැර",
              "බැංකු ගිණුම හර, ප්‍රාග්ධන ගිණුම බැර",
              "මුදල් ගිණුම හර, බැංකු ණය ගිණුම බැර"
            )
          )
          spec.questionText.contains("රු. 20,000 ක භාණ්ඩ මුදලට විකුණූ විට") -> spec.copy(
            correct = "මුදල් ගිණුම හර, විකුණුම් ගිණුම බැර",
            distractors = listOf(
              "විකුණුම් ගිණුම හර, මුදල් ගිණුම බැර",
              "ගැනුම් ගිණුම හර, මුදල් ගිණුම බැර",
              "ණයගැති ගිණුම හර, විකුණුම් ගිණුම බැර"
            )
          )
          spec.questionText.contains("ශේෂ පිරික්සුම තුලනය වීමෙන් තහවුරු වන්නේ") -> spec.copy(
            correct = "හර සහ බැර සටහන් ගණිතමය වශයෙන් සමාන බව",
            distractors = listOf(
              "ගිණුම් පොත්වල කිසිදු මූලධර්ම දෝෂයක් නැති බව",
              "ව්‍යාපාරය ගිණුම් වර්ෂය තුළ ශුද්ධ ලාභයක් ලැබූ බව",
              "සියලු මූලික ලේඛන අතපසු නොවී සටහන් කර ඇති බව"
            )
          )
          spec.questionText.contains("ශේෂ පිරික්සුමේ හර තීරුවේ") -> spec.copy(
            correct = "වත්කම් සහ වියදම් ශේෂයන්",
            distractors = listOf("වගකීම් සහ ආදායම් ශේෂයන්", "ප්‍රාග්ධන සහ ණයහිමි ශේෂයන්", "ආදායම් සහ ලාභ ශේෂයන්")
          )
          spec.questionText.contains("ශේෂ පිරික්සුමේ බැර තීරුවේ") -> spec.copy(
            correct = "වගකීම්, හිමිකම සහ ආදායම් ශේෂයන්",
            distractors = listOf("වත්කම් සහ වියදම් ශේෂයන්", "ගැනිලි සහ වත්කම් ශේෂයන්", "මුදල් සහ ගැනුම් ශේෂයන්")
          )
          spec.questionText.contains("ව්‍යාපාරය විසින් ගෙවීම් සඳහා නිකුත් කළ මුත්") -> spec.copy(
            correct = "ඉදිරිපත් නොකළ චෙක්පත්",
            distractors = listOf("නොදැක්වූ තැන්පතු", "අගෞරව වූ චෙක්පත්", "හරස් කළ චෙක්පත්")
          )
          spec.questionText.contains("බැංකු පොලියට කුමක් කළ යුතුද") -> spec.copy(
            correct = "මුදල් පොතේ බැංකු තීරුවේ හර සටහන් කළ යුතුය",
            distractors = listOf(
              "මුදල් පොතේ බැංකු තීරුවේ බැර සටහන් කළ යුතුය",
              "මුදල් පොතේ මුදල් තීරුවේ හර සටහන් කළ යුතුය",
              "මුදල් පොතේ සටහන් නොකර බැංකු ප්‍රකාශනයෙන් අඩු කළ යුතුය"
            )
          )
          spec.questionText.contains("විකිණූ භාණ්ඩවල පිරිවැය") -> spec.copy(
            correct = "ආරම්භක තොගය + ශුද්ධ ගැනුම් - අවසාන තොගය",
            distractors = listOf(
              "ආරම්භක තොගය + අවසාන තොගය - ශුද්ධ ගැනුම්",
              "ශුද්ධ විකුණුම් - ආරම්භක තොගය + අවසාන තොගය",
              "ශුද්ධ ගැනුම් + අවසාන තොගය - ආරම්භක තොගය"
            )
          )
          spec.questionText.contains("ශේෂ පත්‍රයේ වත්කම් පෙළගැස්විය හැකි") -> spec.copy(
            correct = "ද්‍රවශීලතා අනුපිළිවෙළ සහ ස්ථාවරතා අනුපිළිවෙළ",
            distractors = listOf(
              "අකාරාදී අනුපිළිවෙළ සහ දින අනුපිළිවෙළ",
              "වටිනාකම වැඩිවන පිළිවෙළ සහ පිරිවැය අනුපිළිවෙළ",
              "ගැනුම් දින පිළිවෙළ සහ විකුණුම් පිළිවෙළ"
            )
          )
          spec.questionText.contains("චෙක්පතක මුහුණතේ සමාන්තර රේඛා දෙකක් ඇඳීම") -> spec.copy(
            correct = "මුදල් කවුන්ටරයෙන් ලබාගත නොහැකිව බැංකු ගිණුමකට පමණක් බැර වීම",
            distractors = listOf(
              "ඕනෑම පුද්ගලයෙකුට කවුන්ටරයෙන් ක්ෂණිකව මුදල් ලබාගත හැකි වීම",
              "චෙක්පතේ වලංගු කාලසීමාව මාස හයේ සිට වසරක් දක්වා දීර්ඝ වීම",
              "ගිණුමේ ප්‍රමාණවත් මුදල් නොමැති වුවද බැංකුව මඟින් මුදල් ගෙවීම"
            )
          )
          spec.questionText.contains("අලෙවිකරණ මිශ්‍රයේ") || spec.questionText.contains("අලෙවිකරණ මිශ්‍රමයේ") -> spec.copy(
            questionText = "අලෙවිකරණ මිශ්‍රයේ මූලික සංරචක හතර කුමක්ද?",
            correct = "නිෂ්පාදිතය, මිල, ස්ථානය, ප්‍රවර්ධනය",
            distractors = listOf(
              "පුද්ගලයන්, ක්‍රියාවලිය, සැලසුම්, පාලනය",
              "භූමිය, ශ්‍රමය, ප්‍රාග්ධනය, ව්‍යවසායකත්වය",
              "වත්කම්, වගකීම්, ආදායම්, වියදම්"
            )
          )
          spec.questionText.contains("ජාත්‍යන්තර වෙළඳාමේදී මුදල් ගෙවීම") || spec.questionText.contains("විදේශ වෙළඳාමේදී මුදල් ගෙවීම") -> spec.copy(
            correct = "ණයවර ලිපිය",
            distractors = listOf("විකුණුම් ඉන්වොයිසිය", "මුදල් කුවිතාන්සිය", "හර සටහන")
          )
          spec.questionText.contains("ජාත්‍යන්තර වෙළඳාම නියාමනය කරන") -> spec.copy(
            correct = "ලෝක වෙළඳ සංවිධානය",
            distractors = listOf("ජාත්‍යන්තර මූල්‍ය අරමුදල", "ලෝක බැංකුව", "ආසියානු සංවර්ධන බැංකුව")
          )
          spec.questionText.contains("ක්ෂණිකව මුදල් හුවමාරු කරන") -> spec.copy(
            correct = "LankaPay CEFT පද්ධතිය",
            distractors = listOf("සාමාන්‍ය චෙක්පත් නිෂ්කාශනය", "තැපැල් මුදල් ඇණවුම් ක්‍රමය", "ලිඛිත ගෙවීම් වවුචර ක්‍රමය")
          )
          else -> spec
        }
        out.add(refined)
      }
    }
    return out
  }

  /**
   * Generates clean double-entry MCQs across all 20 accounting themes of CommerceDoubleEntryRepository:
   * - Strips all parenthetical English account tags like (Cash A/C), (Capital A/C), (Creditor A/C)
   * - Uses pure Sinhala O/L format ("මුදල් ගිණුම හර, ප්‍රාග්ධන ගිණුම බැර")
   * - Builds transaction-specific plausible account distractors instead of random unrelated accounts.
   */
  private fun buildCleanDoubleEntryPool(): List<QSpec> {
    val result = ArrayList<QSpec>(700)

    fun cleanAccountName(raw: String): String {
      var s = cleanCommerceText(raw)
      s = s.replace(Regex("\\s*-\\s*(හර|බැර)$"), "")
      s = s.replace("(ණයහිමි)", "ණයහිමි")
      s = s.replace("(ණයගැති)", "ණයගැති")
      s = s.replace("(විවිධ ණයහිමි)", "විවිධ ණයහිමි")
      s = s.replace("(විවිධ ණයගැති)", "විවිධ ණයගැති")
      s = s.replace("(උපචිත)", "උපචිත")
      s = s.replace("(පෙරගෙවුම්)", "පෙරගෙවුම්")
      s = s.replace("(පෙරලැබුණු)", "පෙරලැබුණු")
      // Normalize slash alternatives to single crisp O/L Sinhala account name
      s = when {
        s.contains("ආරම්භක තොග ගිණුම") -> "වෙළඳ තොග ගිණුම"
        s.contains("ගැනුම් ආපසු ගිණුම") -> "ගැනුම් ආපසු ගිණුම"
        s.contains("විකුණුම් ආපසු ගිණුම") -> "විකුණුම් ආපසු ගිණුම"
        s.contains("ප්‍රචාරණ වියදම් ගිණුම") -> "ප්‍රචාරණ වියදම් ගිණුම"
        s.contains("විකුණුම් ගිණුම / ණයගැති ගිණුම") -> "ණයගැති ගිණුම"
        else -> s
      }
      return s.replace(Regex("\\s+"), " ").trim()
    }

    fun swapCashBank(acc: String): String = when {
      acc == "මුදල් ගිණුම" -> "බැංකු ගිණුම"
      acc == "බැංකු ගිණුම" -> "මුදල් ගිණුම"
      else -> acc
    }

    fun plausibleAltCredit(debit: String, credit: String, themeIdx: Int): String = when (themeIdx) {
      0 -> "ගැනිලි ගිණුම"
      1 -> if (credit == "මුදල් ගිණුම") "විකුණුම් ගිණුම" else if (credit == "බැංකු ගිණුම") "ප්‍රාග්ධන ගිණුම" else "මුදල් ගිණුම"
      2 -> if (credit == "මුදල් ගිණුම") "බැංකු ගිණුම" else "මුදල් ගිණුම"
      3 -> "ගැනුම් ගිණුම"
      4 -> "ගැනුම් ගිණුම"
      5 -> "මුදල් ගිණුම"
      6, 8 -> swapCashBank(credit)
      7 -> if (credit.contains("ආදායම")) "විකුණුම් ගිණුම" else "ප්‍රාග්ධන ගිණුම"
      9 -> "මුදල් ගිණුම"
      10 -> "ප්‍රාග්ධන ගිණුම"
      13 -> if (credit == "මුදල් ගිණුම") "විකුණුම් ගිණුම" else if (credit == "ගැනුම් ගිණුම") "විකුණුම් ගිණුම" else "මුදල් ගිණුම"
      14 -> if (credit.contains("ණය")) "ප්‍රාග්ධන ගිණුම" else "මුදල් ගිණුම"
      15 -> "මුදල් ගිණුම"
      16 -> if (credit.contains("නැවත අයවූ")) "විකුණුම් ගිණුම" else "මුදල් ගිණුම"
      17 -> "මුදල් ගිණුම"
      18 -> "මුදල් ගිණුම"
      else -> if (credit == "බැංකු ගිණුම") "මුදල් ගිණුම" else "බැංකු ගිණුම"
    }

    fun plausibleAltDebit(debit: String, credit: String, themeIdx: Int): String = when (themeIdx) {
      0 -> if (debit == "මුදල් ගිණුම") "බැංකු ගිණුම" else "මුදල් ගිණුම"
      1 -> if (debit == "බැංකු ගිණුම") "ප්‍රාග්ධන ගිණුම" else "විකුණුම් ගිණුම"
      2 -> "වෙළඳ තොග ගිණුම"
      3 -> swapCashBank(debit)
      4 -> "මුදල් ගිණුම"
      5 -> "විකුණුම් ගිණුම"
      6 -> "ගැනුම් ගිණුම"
      7 -> swapCashBank(debit)
      8, 9 -> "ගැනුම් ගිණුම"
      10 -> swapCashBank(debit)
      13 -> "වියදම් ගිණුම"
      14 -> if (debit == "බැංකු ගිණුම") "මුදල් ගිණුම" else "මුදල් ගිණුම"
      15 -> if (debit == "බැංකු ගිණුම") "ප්‍රාග්ධන ගිණුම" else "මුදල් ගිණුම"
      16 -> if (debit == "මුදල් ගිණුම") "බැංකු ගිණුම" else "මුදල් ගිණුම"
      17, 18 -> "බැංකු ගිණුම"
      else -> "මුදල් ගිණුම"
    }

    // Sample 34 unique batches evenly across all 20 accounting themes (~680 items)
    for (themeIdx in 0..19) {
      val startBatch = themeIdx * 10 + 1
      for (bOffset in 0..9) {
        val batch = CommerceDoubleEntryRepository.getBatch(startBatch + bOffset)
        val takeCount = if (bOffset < 2) 4 else 2 // ~24 per theme -> ~480 items
        for (item in batch.challenges.take(takeCount)) {
          val cleanTx = cleanCommerceText(item.transaction.replace(Regex("^\\d+\\.\\s*"), "").trim())
          if (cleanTx.length < 15) continue

          if (themeIdx == 11 || themeIdx == 12) {
            // Compound discount entry
            val dClean = cleanCommerceText(item.debitAccount).replace("(ණයහිමි)", "ණයහිමි").replace("(ණයගැති)", "ණයගැති").replace(" - ", " ").trim()
            val cClean = cleanCommerceText(item.creditAccount).replace("(ණයහිමි)", "ණයහිමි").replace("(ණයගැති)", "ණයගැති").replace(" - ", " ").trim()
            val correct = "$dClean, $cClean"
            val reversed = "${cClean.replace("බැර", "හර")}, ${dClean.replace("හර", "බැර")}"
            val wrongDiscountType = if (themeIdx == 11) {
              "$dClean, ${cClean.replace("ලැබුණු වට්ටම්", "දුන් වට්ටම්")}"
            } else {
              "${dClean.replace("දුන් වට්ටම්", "ලැබුණු වට්ටම්")}, $cClean"
            }
            val cashBankSwap = if (themeIdx == 11) {
              "$dClean, ${cClean.replace("බැංකු ගිණුම", "මුදල් ගිණුම")}"
            } else {
              "${dClean.replace("මුදල් ගිණුම", "බැංකු ගිණුම")}, $cClean"
            }
            val dists = listOf(reversed, wrongDiscountType, cashBankSwap).filter { it != correct }.distinct()
            if (dists.size == 3) {
              result.add(
                QSpec(
                  topic = "ද්විත්ව සටහන් මූලධර්මය",
                  questionText = "\"$cleanTx\" යන ගනුදෙනුව සඳහා නිවැරදි ද්විත්ව සටහන කුමක්ද?",
                  correct = correct,
                  distractors = dists,
                  explanation = cleanCommerceText(item.explanation)
                )
              )
            }
          } else {
            val debit = cleanAccountName(item.debitAccount)
            val credit = cleanAccountName(item.creditAccount)
            if (debit.isBlank() || credit.isBlank() || debit == credit) continue
            val correct = "$debit හර, $credit බැර"

            val candList = mutableListOf<String>()
            candList.add("$credit හර, $debit බැර") // Exact reversal
            val altC = plausibleAltCredit(debit, credit, themeIdx)
            if (altC != debit && altC != credit) candList.add("$debit හර, $altC බැර")
            val altD = plausibleAltDebit(debit, credit, themeIdx)
            if (altD != credit && altD != debit) candList.add("$altD හර, $credit බැර")
            // Backup domain-relevant fallback options if any collision occurred
            candList.add("$credit හර, $altD බැර")
            candList.add("$altC හර, $debit බැර")
            candList.add("$debit හර, ප්‍රාග්ධන ගිණුම බැර")
            candList.add("ගැනුම් ගිණුම හර, $credit බැර")

            val dists = candList.filter { it != correct }.distinct().take(3)
            if (dists.size == 3) {
              result.add(
                QSpec(
                  topic = "ද්විත්ව සටහන් මූලධර්මය",
                  questionText = "\"$cleanTx\" යන ගනුදෙනුව සඳහා නිවැරදි ද්විත්ව සටහන කුමක්ද?",
                  correct = correct,
                  distractors = dists,
                  explanation = cleanCommerceText(item.explanation)
                )
              )
            }
          }
        }
      }
    }
    return result
  }

  /**
   * Builds within-category MCQs from SubjectMasterCommerce20x20:
   * - Splits strictly into Business Studies (categories 1..12) and Accounting (categories 13..20).
   * - Strips parenthetical English tags and meta exam-tip points.
   * - Distractors are ONLY chosen from the same category with naturally comparable lengths.
   */
  private fun buildWithinCategoryCommercePools(): Pair<List<QSpec>, List<QSpec>> {
    val categories = SubjectMasterRepository.getCategoriesForSubject("ව්‍යාපාර හා ගිණුම්කරණ අධ්‍යයනය")
    val bsPool = ArrayList<QSpec>(320)
    val accPool = ArrayList<QSpec>(260)

    for (cat in categories) {
      if (cat.id.startsWith("padded_cat_")) continue
      val cleanCatTitle = cleanCommerceText(cat.titleSinhala)
      val targetList = if (cat.categoryNumber <= 12) bsPool else accPool

      val validPoints = cat.points.filter { pt ->
        val t = pt.title
        val d = pt.detail
        !t.contains("ප්‍රධාන කරුණ ") &&
          !t.contains("වැදගත් කරුණ ") &&
          !t.contains("විභාග උපදෙස") &&
          !d.contains("විභාගයේ") &&
          !d.contains("\n") &&
          !Regex("^1\\.\\s").containsMatchIn(d) &&
          !Regex("\\s2\\.\\s").containsMatchIn(d)
      }
      if (validPoints.size < 4) continue

      val cleanedPairs = validPoints.mapNotNull { pt ->
        var ct = cleanCommerceOption(pt.title)
          .replace(Regex("^(අදියර|කොටස්|වර්ග|ප්‍රධාන|මූලික)\\s*[0-9]*\\s*:\\s*"), "")
          .trim()
        // Avoid raw formula-only details in option text
        var cd = cleanCommerceText(pt.detail)
          .removePrefix("සූත්‍රය:")
          .trim()
        if (ct.length < 3 || cd.length < 18) return@mapNotNull null
        if (cd.contains(ct, ignoreCase = true) && ct.length > 5) {
          // Avoid stem leaking the exact answer
          return@mapNotNull null
        }
        ct to cd
      }
      if (cleanedPairs.size < 4) continue

      for (i in cleanedPairs.indices) {
        val (title, detail) = cleanedPairs[i]

        // Angle 1: Given clean description -> identify concept
        val titleDists = cleanedPairs.indices
          .filter { it != i }
          .map { cleanedPairs[it].first }
          .filter { it.isNotBlank() && it != title }
          .distinct()
          .sortedBy { abs(it.length - title.length) }
          .take(3)

        if (titleDists.size == 3 && isNaturallyBalanced(title, titleDists)) {
          targetList.add(
            QSpec(
              topic = cleanCatTitle,
              questionText = "\"$detail\" යනුවෙන් හැඳින්වෙන්නේ කුමක්ද?",
              correct = title,
              distractors = titleDists,
              explanation = "$title — $detail"
            )
          )
        }

        // Angle 2: Given concept -> identify concise definition (only if concise & naturally balanced)
        if (detail.length in 20..115) {
          val isFormulaDetail = detail.contains("/")
          val detailDists = cleanedPairs.indices
            .filter { it != i }
            .map { cleanedPairs[it].second }
            .filter {
              it.isNotBlank() &&
                it != detail &&
                it.length in 20..120 &&
                (it.contains("/") == isFormulaDetail)
            }
            .distinct()
            .sortedBy { abs(it.length - detail.length) }
            .take(3)

          if (detailDists.size == 3 && isNaturallyBalanced(detail, detailDists)) {
            targetList.add(
              QSpec(
                topic = cleanCatTitle,
                questionText = "'$title' යන්න නිවැරදිව විග්‍රහ කෙරෙන ප්‍රකාශය කුමක්ද?",
                correct = detail,
                distractors = detailDists,
                explanation = "$title — $detail"
              )
            )
          }
        }
      }
    }

    return bsPool to accPool
  }

  /**
   * 10 Parametric O/L Accounting & Business Calculation domains (~670 unique MCQs).
   * Every question guarantees 4 plausible, distinct numerical options matching the question & unit.
   */
  private fun buildParametricAccountingBuckets(): List<List<QSpec>> {
    // 1. Accounting Equation: Assets = Equity + Liabilities (75 items)
    val eqList = ArrayList<QSpec>(75)
    for (i in 1..75) {
      val cap = 150000 + i * 15000
      val liab = 40000 + (i % 15) * 10000
      val assets = cap + liab
      when (i % 3) {
        0 -> eqList.add(
          QSpec(
            topic = "ගිණුම්කරණ සමීකරණය",
            questionText = "ව්‍යාපාරයක හිමිකම රු. ${fmt(cap)} ක් සහ මුළු වගකීම් රු. ${fmt(liab)} ක් නම්, එහි මුළු වත්කම් වටිනාකම කීයද?",
            correct = "රු. ${fmt(assets)}",
            distractors = listOf("රු. ${fmt(cap - liab)}", "රු. ${fmt(assets + 25000)}", "රු. ${fmt(assets - 20000)}"),
            explanation = "වත්කම් = හිමිකම + වගකීම් = රු. ${fmt(cap)} + රු. ${fmt(liab)} = රු. ${fmt(assets)}"
          )
        )
        1 -> eqList.add(
          QSpec(
            topic = "ගිණුම්කරණ සමීකරණය",
            questionText = "ව්‍යාපාරයක මුළු වත්කම් රු. ${fmt(assets)} ක් සහ මුළු වගකීම් රු. ${fmt(liab)} ක් නම්, හිමිකම කොපමණද?",
            correct = "රු. ${fmt(cap)}",
            distractors = listOf("රු. ${fmt(assets + liab)}", "රු. ${fmt(cap - 15000)}", "රු. ${fmt(cap + 20000)}"),
            explanation = "හිමිකම = වත්කම් - වගකීම් = රු. ${fmt(assets)} - රු. ${fmt(liab)} = රු. ${fmt(cap)}"
          )
        )
        else -> eqList.add(
          QSpec(
            topic = "ගිණුම්කරණ සමීකරණය",
            questionText = "ව්‍යාපාරයක මුළු වත්කම් රු. ${fmt(assets)} ක් සහ හිමිකම රු. ${fmt(cap)} ක් නම්, බාහිර වගකීම් ප්‍රමාණය කීයද?",
            correct = "රු. ${fmt(liab)}",
            distractors = listOf("රු. ${fmt(liab + 15000)}", "රු. ${fmt(assets + cap)}", "රු. ${fmt(cap - liab)}"),
            explanation = "වගකීම් = වත්කම් - හිමිකම = රු. ${fmt(assets)} - රු. ${fmt(cap)} = රු. ${fmt(liab)}"
          )
        )
      }
    }

    // 2. Capital Equation & Closing Equity / Net Profit (60 items)
    val capList = ArrayList<QSpec>(60)
    for (i in 1..60) {
      val openCap = 200000 + i * 10000
      val profit = 45000 + (i % 10) * 5000
      val drawings = 12000 + (i % 8) * 3000
      val closeCap = openCap + profit - drawings
      if (i % 2 == 0) {
        capList.add(
          QSpec(
            topic = "හිමිකම ගණනය කිරීම",
            questionText = "ආරම්භක ප්‍රාග්ධනය රු. ${fmt(openCap)} ක්, වසරේ ශුද්ධ ලාභය රු. ${fmt(profit)} ක් සහ හිමිකරුගේ ගැනිලි රු. ${fmt(drawings)} ක් නම්, අවසාන හිමිකම කීයද?",
            correct = "රු. ${fmt(closeCap)}",
            distractors = listOf(
              "රු. ${fmt(openCap + profit + drawings)}",
              "රු. ${fmt(openCap + profit)}",
              "රු. ${fmt(openCap - profit + drawings)}"
            ),
            explanation = "අවසාන හිමිකම = ආරම්භක ප්‍රාග්ධනය + ශුද්ධ ලාභය - ගැනිලි = රු. ${fmt(closeCap)}"
          )
        )
      } else {
        capList.add(
          QSpec(
            topic = "ශුද්ධ ලාභය ගණනය",
            questionText = "ව්‍යාපාරයක ආරම්භක හිමිකම රු. ${fmt(openCap)} ක්, අවසාන හිමිකම රු. ${fmt(closeCap)} ක් සහ ගැනිලි රු. ${fmt(drawings)} ක් නම්, වසරේ ශුද්ධ ලාභය කීයද?",
            correct = "රු. ${fmt(profit)}",
            distractors = listOf(
              "රු. ${fmt(closeCap - openCap)}",
              "රු. ${fmt(profit - drawings)}",
              "රු. ${fmt(profit + drawings)}"
            ),
            explanation = "ශුද්ධ ලාභය = අවසාන හිමිකම + ගැනිලි - ආරම්භක හිමිකම = රු. ${fmt(profit)}"
          )
        )
      }
    }

    // 3. Cost of Sales & Gross Profit (80 items)
    val gpList = ArrayList<QSpec>(80)
    for (i in 1..80) {
      val openStock = 30000 + (i % 10) * 5000
      val purchases = 180000 + i * 8000
      val closeStock = 25000 + (i % 7) * 4000
      val cos = openStock + purchases - closeStock
      val sales = cos + 60000 + (i % 9) * 10000
      val gp = sales - cos
      if (i % 2 == 0) {
        gpList.add(
          QSpec(
            topic = "විකුණුම් පිරිවැය",
            questionText = "ආරම්භක තොගය රු. ${fmt(openStock)} ක්, ශුද්ධ ගැනුම් රු. ${fmt(purchases)} ක් සහ අවසාන තොගය රු. ${fmt(closeStock)} ක් නම්, විකිණූ භාණ්ඩවල පිරිවැය කීයද?",
            correct = "රු. ${fmt(cos)}",
            distractors = listOf(
              "රු. ${fmt(openStock + purchases + closeStock)}",
              "රු. ${fmt(purchases - closeStock)}",
              "රු. ${fmt(openStock + purchases)}"
            ),
            explanation = "විකුණුම් පිරිවැය = ආරම්භක තොගය + ශුද්ධ ගැනුම් - අවසාන තොගය = රු. ${fmt(cos)}"
          )
        )
      } else {
        gpList.add(
          QSpec(
            topic = "දළ ලාභය ගණනය",
            questionText = "ව්‍යාපාරයක ශුද්ධ විකුණුම් රු. ${fmt(sales)} ක් සහ විකිණූ භාණ්ඩවල පිරිවැය රු. ${fmt(cos)} ක් නම්, දළ ලාභය කීයද?",
            correct = "රු. ${fmt(gp)}",
            distractors = listOf(
              "රු. ${fmt(gp + 15000)}",
              "රු. ${fmt(gp - 12000)}",
              "රු. ${fmt(sales + cos)}"
            ),
            explanation = "දළ ලාභය = ශුද්ධ විකුණුම් - විකුණුම් පිරිවැය = රු. ${fmt(gp)}"
          )
        )
      }
    }

    // 4. Net Profit Calculation (60 items)
    val npList = ArrayList<QSpec>(60)
    for (i in 1..60) {
      val gp = 130000 + i * 6000
      val inc = 12000 + (i % 6) * 3000
      val exp = 45000 + (i % 8) * 4000
      val np = gp + inc - exp
      npList.add(
        QSpec(
          topic = "ශුද්ධ ලාභය ගණනය",
          questionText = "දළ ලාභය රු. ${fmt(gp)} ක්, වෙනත් ආදායම් රු. ${fmt(inc)} ක් සහ මෙහෙයුම් වියදම් රු. ${fmt(exp)} ක් නම්, ශුද්ධ ලාභය කොපමණද?",
          correct = "රු. ${fmt(np)}",
          distractors = listOf(
            "රු. ${fmt(gp - exp)}",
            "රු. ${fmt(gp + inc)}",
            "රු. ${fmt(gp - inc - exp)}"
          ),
          explanation = "ශුද්ධ ලාභය = දළ ලාභය + වෙනත් ආදායම් - මෙහෙයුම් වියදම් = රු. ${fmt(np)}"
        )
      )
    }

    // 5. Trade Discount & Cash Discount (70 items)
    val discList = ArrayList<QSpec>(70)
    for (i in 1..70) {
      val listPrice = 20000 + i * 3000
      val pct = if (i % 2 == 0) 10 else 5
      val disc = (listPrice * pct) / 100
      val net = listPrice - disc
      if (i % 3 == 0) {
        discList.add(
          QSpec(
            topic = "මූලික පොත් හා වට්ටම්",
            questionText = "ලැයිස්තු මිල රු. ${fmt(listPrice)} ක් වූ භාණ්ඩ සඳහා $pct% ක වෙළඳ වට්ටමක් ලබා දී ණයට විකුණූ විට විකුණුම් ජර්නලයේ සටහන් කළ යුතු මුදල කීයද?",
            correct = "රු. ${fmt(net)}",
            distractors = listOf("රු. ${fmt(listPrice)}", "රු. ${fmt(disc)}", "රු. ${fmt(listPrice + disc)}"),
            explanation = "වෙළඳ වට්ටම (රු. ${fmt(disc)}) අඩු කළ පසු ශුද්ධ මුදල රු. ${fmt(net)} විකුණුම් ජර්නලයේ සටහන් කෙරේ."
          )
        )
      } else {
        val invoice = 30000 + i * 2000
        val cashDisc = (invoice * 5) / 100
        val paid = invoice - cashDisc
        discList.add(
          QSpec(
            topic = "මුදල් වට්ටම් ගණනය",
            questionText = "ණයහිමියෙකුට ගෙවිය යුතු රු. ${fmt(invoice)} ක ණය මුදල 5% ක මුදල් වට්ටමක් යටතේ පියවූ විට ගෙවූ ශුද්ධ මුදල කීයද?",
            correct = "රු. ${fmt(paid)}",
            distractors = listOf("රු. ${fmt(invoice)}", "රු. ${fmt(cashDisc)}", "රු. ${fmt(invoice - cashDisc * 2)}"),
            explanation = "මුදල් වට්ටම = රු. ${fmt(cashDisc)}; ගෙවූ ශුද්ධ මුදල = රු. ${fmt(invoice)} - රු. ${fmt(cashDisc)} = රු. ${fmt(paid)}"
          )
        )
      }
    }

    // 6. Straight-Line Depreciation & Net Book Value (65 items)
    val depList = ArrayList<QSpec>(65)
    for (i in 1..65) {
      if (i % 2 == 0) {
        val years = 4 + (i % 5) // 4..8
        val annualDep = 15000 + i * 1000
        val scrap = 10000 + (i % 4) * 5000
        val cost = annualDep * years + scrap
        val nbv2 = cost - annualDep * 2
        if (i % 4 == 0) {
          depList.add(
            QSpec(
              topic = "ස්ථාවර වත්කම් ක්ෂයවීම",
              questionText = "පිරිවැය රු. ${fmt(cost)} ක්, සුන්බුන් අගය රු. ${fmt(scrap)} ක් සහ ඵලදායී ආයු කාලය වසර $years ක් වූ යන්ත්‍රයක සරල රේඛීය ක්‍රමයට වාර්ෂික ක්ෂයවීම කීයද?",
              correct = "රු. ${fmt(annualDep)}",
              distractors = listOf(
                "රු. ${fmt(cost / years)}",
                "රු. ${fmt(annualDep + 5000)}",
                "රු. ${fmt(annualDep - 3000)}"
              ),
              explanation = "වාර්ෂික ක්ෂය = (${fmt(cost)} - ${fmt(scrap)}) / $years = රු. ${fmt(annualDep)}"
            )
          )
        } else {
          depList.add(
            QSpec(
              topic = "ශුද්ධ පොත් අගය",
              questionText = "රු. ${fmt(cost)} කට මිලදී ගත් යන්ත්‍රයක් වසරකට රු. ${fmt(annualDep)} බැගින් ක්ෂය කරන්නේ නම්, වසර 2 කට පසු එහි ශුද්ධ පොත් අගය කීයද?",
              correct = "රු. ${fmt(nbv2)}",
              distractors = listOf(
                "රු. ${fmt(cost - annualDep)}",
                "රු. ${fmt(annualDep * 2)}",
                "රු. ${fmt(cost - annualDep * 3)}"
              ),
              explanation = "වසර 2 ක සමුච්චිත ක්ෂය = රු. ${fmt(annualDep * 2)}. ශුද්ධ පොත් අගය = රු. ${fmt(nbv2)}"
            )
          )
        }
      } else {
        val cost = 100000 + i * 10000
        val rate = if (i % 3 == 0) 10 else 20
        val dep = (cost * rate) / 100
        depList.add(
          QSpec(
            topic = "ස්ථාවර වත්කම් ක්ෂයවීම",
            questionText = "පිරිවැය රු. ${fmt(cost)} ක් වන මෝටර් රථයක් වාර්ෂිකව පිරිවැය මත $rate% කින් ක්ෂය කරන්නේ නම්, වාර්ෂික ක්ෂය වියදම කොපමණද?",
            correct = "රු. ${fmt(dep)}",
            distractors = listOf(
              "රු. ${fmt(cost - dep)}",
              "රු. ${fmt(dep / 2)}",
              "රු. ${fmt(dep + 10000)}"
            ),
            explanation = "වාර්ෂික ක්ෂය = රු. ${fmt(cost)} × $rate% = රු. ${fmt(dep)}"
          )
        )
      }
    }

    // 7. Accrued & Prepaid Adjustments (60 items)
    val adjList = ArrayList<QSpec>(60)
    for (i in 1..60) {
      val paid = 24000 + i * 2000
      val adj = 3000 + (i % 7) * 1000
      if (i % 2 == 0) {
        val totalExp = paid + adj
        adjList.add(
          QSpec(
            topic = "අවසාන ගිණුම් ගැළපුම්",
            questionText = "ගිණුම් වර්ෂය තුළ ගෙවූ විදුලි ගාස්තු රු. ${fmt(paid)} ක් වන අතර වසර අවසානයේ ගෙවීමට ඉතිරි විදුලි ගාස්තු රු. ${fmt(adj)} කි. ලාභාලාභ ප්‍රකාශනයේ දැක්විය යුතු විදුලි වියදම කීයද?",
            correct = "රු. ${fmt(totalExp)}",
            distractors = listOf("රු. ${fmt(paid)}", "රු. ${fmt(paid - adj)}", "රු. ${fmt(adj)}"),
            explanation = "වර්ෂයට අදාළ වියදම = ගෙවූ මුදල + ගෙවිය යුතු මුදල = රු. ${fmt(totalExp)}"
          )
        )
      } else {
        val totalExp = paid - adj
        adjList.add(
          QSpec(
            topic = "අවසාන ගිණුම් ගැළපුම්",
            questionText = "වර්ෂය තුළ ගෙවූ රක්ෂණ ගාස්තු රු. ${fmt(paid)} ක් අතරින් රු. ${fmt(adj)} ක් ඉදිරි වර්ෂය සඳහා කලින් ගෙවා ඇත. මෙම වර්ෂයේ ලාභාලාභ ප්‍රකාශනයට ගත යුතු වියදම කීයද?",
            correct = "රු. ${fmt(totalExp)}",
            distractors = listOf("රු. ${fmt(paid)}", "රු. ${fmt(paid + adj)}", "රු. ${fmt(adj)}"),
            explanation = "මෙම වර්ෂයේ වියදම = ගෙවූ මුදල - කලින් ගෙවූ මුදල = රු. ${fmt(totalExp)}"
          )
        )
      }
    }

    // 8. Working Capital & Financial Ratios (80 items)
    val ratioList = ArrayList<QSpec>(80)
    for (i in 1..80) {
      when (i % 4) {
        0 -> {
          val cl = 30000 + i * 2000
          val ca = cl * 2 + 10000 + (i % 5) * 5000
          val wc = ca - cl
          ratioList.add(
            QSpec(
              topic = "කාරක ප්‍රාග්ධනය",
              questionText = "ව්‍යාපාරයක මුළු ජංගම වත්කම් රු. ${fmt(ca)} ක් සහ මුළු ජංගම වගකීම් රු. ${fmt(cl)} ක් නම්, කාරක ප්‍රාග්ධනය කොපමණද?",
              correct = "රු. ${fmt(wc)}",
              distractors = listOf("රු. ${fmt(ca + cl)}", "රු. ${fmt(ca)}", "රු. ${fmt(wc - 10000)}"),
              explanation = "කාරක ප්‍රාග්ධනය = ජංගම වත්කම් - ජංගම වගකීම් = රු. ${fmt(wc)}"
            )
          )
        }
        1 -> {
          val cl = 20000 + i * 2500
          val ratioMult = 2 + (i % 3) // 2, 3, or 4
          val ca = cl * ratioMult
          val wrong1 = ratioMult + 1
          val wrong2 = if (ratioMult > 2) ratioMult - 1 else 5
          ratioList.add(
            QSpec(
              topic = "මූල්‍ය අනුපාත",
              questionText = "ජංගම වත්කම් රු. ${fmt(ca)} ක් සහ ජංගම වගකීම් රු. ${fmt(cl)} ක් වූ ව්‍යාපාරයක ජංගම අනුපාතය කීයද?",
              correct = "$ratioMult : 1",
              distractors = listOf("$wrong1 : 1", "$wrong2 : 1", "1 : $ratioMult"),
              explanation = "ජංගම අනුපාතය = ජංගම වත්කම් / ජංගම වගකීම් = ${fmt(ca)} / ${fmt(cl)} = $ratioMult : 1"
            )
          )
        }
        2 -> {
          val pct = listOf(20, 25, 30, 40)[i % 4]
          val sales = (100000 + i * 10000)
          val gp = (sales * pct) / 100
          val wrongs = listOf(15, 20, 25, 30, 35, 40, 50).filter { it != pct }.take(3)
          ratioList.add(
            QSpec(
              topic = "මූල්‍ය අනුපාත",
              questionText = "ව්‍යාපාරයක ශුද්ධ විකුණුම් රු. ${fmt(sales)} ක් සහ දළ ලාභය රු. ${fmt(gp)} ක් නම්, දළ ලාභ අනුපාතය කොපමණද?",
              correct = "$pct%",
              distractors = wrongs.map { "$it%" },
              explanation = "දළ ලාභ අනුපාතය = (දළ ලාභය / ශුද්ධ විකුණුම්) × 100 = $pct%"
            )
          )
        }
        else -> {
          val pct = listOf(10, 15, 20, 25)[i % 4]
          val sales = 200000 + i * 10000
          val np = (sales * pct) / 100
          val wrongs = listOf(5, 10, 12, 15, 20, 25, 30).filter { it != pct }.take(3)
          ratioList.add(
            QSpec(
              topic = "මූල්‍ය අනුපාත",
              questionText = "ශුද්ධ විකුණුම් රු. ${fmt(sales)} ක් වන ව්‍යාපාරයක ශුද්ධ ලාභය රු. ${fmt(np)} ක් නම්, ශුද්ධ ලාභ අනුපාතය කීයද?",
              correct = "$pct%",
              distractors = wrongs.map { "$it%" },
              explanation = "ශුද්ධ ලාභ අනුපාතය = (ශුද්ධ ලාභය / ශුද්ධ විකුණුම්) × 100 = $pct%"
            )
          )
        }
      }
    }

    // 9. Bank Reconciliation & Petty Cash Imprest (60 items)
    val bankPettyList = ArrayList<QSpec>(60)
    for (i in 1..60) {
      if (i % 2 == 0) {
        val cbBal = 40000 + i * 2000
        val unpres = 8000 + (i % 6) * 1500
        val uncred = 5000 + (i % 5) * 1000
        val bankBal = cbBal + unpres - uncred
        bankPettyList.add(
          QSpec(
            topic = "බැංකු සැසඳුම් ප්‍රකාශනය",
            questionText = "සංශෝධිත මුදල් පොතේ ශේෂය රු. ${fmt(cbBal)} කි. ඉදිරිපත් නොකළ චෙක්පත් රු. ${fmt(unpres)} ක් සහ බැංකුගත නොවූ තැන්පතු රු. ${fmt(uncred)} ක් නම්, බැංකු ප්‍රකාශනයේ ශේෂය කීයද?",
            correct = "රු. ${fmt(bankBal)}",
            distractors = listOf(
              "රු. ${fmt(cbBal - unpres + uncred)}",
              "රු. ${fmt(cbBal + unpres + uncred)}",
              "රු. ${fmt(cbBal - unpres - uncred)}"
            ),
            explanation = "බැංකු ප්‍රකාශන ශේෂය = ${fmt(cbBal)} + ${fmt(unpres)} - ${fmt(uncred)} = රු. ${fmt(bankBal)}"
          )
        )
      } else {
        val imprest = 10000 + (i % 5) * 2000
        val spent = 6500 + i * 100
        val rem = imprest - spent
        bankPettyList.add(
          QSpec(
            topic = "සුළු මුදල් පොත",
            questionText = "සුළු මුදල් අග්‍රිමය රු. ${fmt(imprest)} කි. මාසය තුළ සුළු වියදම් රු. ${fmt(spent)} ක් දැරූ පසු අතැති ශේෂය රු. ${fmt(rem)} ක් නම්, මාසය අවසානයේ ප්‍රතිපූරණය කළ යුතු මුදල කීයද?",
            correct = "රු. ${fmt(spent)}",
            distractors = listOf("රු. ${fmt(rem)}", "රු. ${fmt(imprest)}", "රු. ${fmt(imprest + rem)}"),
            explanation = "අග්‍රිම ක්‍රමයේදී ප්‍රතිපූරණය කරනු ලබන්නේ මාසය තුළ වියදම් කළ මුදල (රු. ${fmt(spent)}) පමණි."
          )
        )
      }
    }

    // 10. Payroll (EPF/ETF) & Partnership Profit Sharing (60 items)
    val payPartList = ArrayList<QSpec>(60)
    for (i in 1..60) {
      when (i % 3) {
        0 -> {
          val basic = 40000 + i * 2000
          val allow = 8000 + (i % 5) * 1000
          val epf8 = (basic * 8) / 100
          val net = basic + allow - epf8
          payPartList.add(
            QSpec(
              topic = "වැටුප් පත්‍රිකා සහ EPF/ETF",
              questionText = "සේවකයෙකුගේ මූලික වැටුප රු. ${fmt(basic)} ක් සහ දීමනා රු. ${fmt(allow)} ක් වේ. මූලික වැටුපෙන් 8% ක EPF දායකත්වය අඩු කළ පසු ඔහුගේ ශුද්ධ වැටුප කීයද?",
              correct = "රු. ${fmt(net)}",
              distractors = listOf(
                "රු. ${fmt(basic + allow)}",
                "රු. ${fmt(basic - epf8)}",
                "රු. ${fmt(basic + allow - ((basic + allow) * 8) / 100)}"
              ),
              explanation = "EPF (8%) = රු. ${fmt(epf8)}. ශුද්ධ වැටුප = ${fmt(basic)} + ${fmt(allow)} - ${fmt(epf8)} = රු. ${fmt(net)}"
            )
          )
        }
        1 -> {
          val basic = 30000 + i * 2000
          val employerTotal = (basic * 15) / 100 // 12% EPF + 3% ETF
          val epf12 = (basic * 12) / 100
          val etf3 = (basic * 3) / 100
          val epf8 = (basic * 8) / 100
          payPartList.add(
            QSpec(
              topic = "වැටුප් පත්‍රිකා සහ EPF/ETF",
              questionText = "සේවකයෙකුගේ මූලික වැටුප රු. ${fmt(basic)} ක් නම්, සේවායෝජකයා විසින් තම වියදමින් ගෙවිය යුතු මුළු EPF 12% හා ETF 3% දායකත්වය කීයද?",
              correct = "රු. ${fmt(employerTotal)}",
              distractors = listOf("රු. ${fmt(epf12)}", "රු. ${fmt(etf3)}", "රු. ${fmt(epf8 + etf3)}"),
              explanation = "සේවායෝජක දායකත්වය = 12% + 3% = 15% = රු. ${fmt(employerTotal)}"
            )
          )
        }
        else -> {
          val unitProfit = 10000 + i * 1000
          val totalProfit = unitProfit * 5 // ratio 3:2
          val shareA = unitProfit * 3
          val shareB = unitProfit * 2
          payPartList.add(
            QSpec(
              topic = "හවුල් ව්‍යාපාර ගිණුම්",
              questionText = "කමල් සහ නිමල් 3 : 2 අනුපාතයට ලාභ අලාභ බෙදාගන්නා හවුල් ව්‍යාපාරයක වාර්ෂික ලාභය රු. ${fmt(totalProfit)} ක් නම්, කමල්ට හිමිවන ලාභ කොටස කීයද?",
              correct = "රු. ${fmt(shareA)}",
              distractors = listOf(
                "රු. ${fmt(shareB)}",
                "රු. ${fmt(totalProfit / 2)}",
                "රු. ${fmt(unitProfit)}"
              ),
              explanation = "කමල්ගේ කොටස = ${fmt(totalProfit)} × (3 / 5) = රු. ${fmt(shareA)}"
            )
          )
        }
      }
    }

    return listOf(eqList, capList, gpList, npList, discList, depList, adjList, ratioList, bankPettyList, payPartList)
  }

  /**
   * 7 Parametric O/L Business Studies Calculation & Applied Scenario domains (350 unique MCQs).
   * Ensures every Business Studies calculation question has 4 plausible numerical options.
   */
  private fun buildParametricBusinessStudiesBuckets(): List<List<QSpec>> {
    // 1. Trade Pricing & Profit Markup (50 items)
    val pricingList = ArrayList<QSpec>(50)
    for (i in 1..50) {
      val cost = 2000 + i * 500
      val pct = listOf(10, 20, 25, 30, 40)[i % 5]
      val markup = (cost * pct) / 100
      val selling = cost + markup
      pricingList.add(
        QSpec(
          topic = "වෙළඳාම හා මිල නියම කිරීම",
          questionText = "රු. ${fmt(cost)} කට මිලදී ගත් වෙළඳ භාණ්ඩයක් පිරිවැය මත $pct% ක ලාභයක් තබා විකුණන්නේ නම්, එහි විකුණුම් මිල කීයද?",
          correct = "රු. ${fmt(selling)}",
          distractors = listOf(
            "රු. ${fmt(cost - markup)}",
            "රු. ${fmt(markup)}",
            "රු. ${fmt(selling + 500)}"
          ),
          explanation = "ලාභය = රු. ${fmt(cost)} × $pct% = රු. ${fmt(markup)}. විකුණුම් මිල = රු. ${fmt(selling)}"
        )
      )
    }

    // 2. Insurance Compensation & Average Clause (50 items)
    val insList = ArrayList<QSpec>(50)
    for (i in 1..50) {
      val actualVal = 400000 + i * 20000
      val insuredVal = actualVal / 2 // 50% under-insured
      val loss = 100000 + (i % 10) * 10000
      val comp = loss / 2
      insList.add(
        QSpec(
          topic = "රක්ෂණය",
          questionText = "වටිනාකම රු. ${fmt(actualVal)} ක් වූ ගොඩනැගිල්ලක් රු. ${fmt(insuredVal)} කට රක්ෂණය කර තිබියදී රු. ${fmt(loss)} ක ගිනි හානියක් සිදුවිය. සාමාන්‍ය රීතිය අනුව හිමිවන වන්දිය කීයද?",
          correct = "රු. ${fmt(comp)}",
          distractors = listOf(
            "රු. ${fmt(loss)}",
            "රු. ${fmt(insuredVal)}",
            "රු. ${fmt(comp + 15000)}"
          ),
          explanation = "සාමාන්‍ය රීතිය: වන්දිය = (රක්ෂිත අගය / නියම වටිනාකම) × අලාභය = රු. ${fmt(comp)}"
        )
      )
    }

    // 3. Banking Fixed Deposit / Savings Interest (50 items)
    val bankIntList = ArrayList<QSpec>(50)
    for (i in 1..50) {
      val deposit = 100000 + i * 10000
      val rate = listOf(8, 10, 12, 15)[i % 4]
      val interest = (deposit * rate) / 100
      bankIntList.add(
        QSpec(
          topic = "බැංකු සේවා",
          questionText = "වාර්ෂිකව $rate% ක සරල පොලී අනුපාතයක් යටතේ වාණිජ බැංකුවක ස්ථාවර තැන්පතුවක රු. ${fmt(deposit)} ක් වසර 1 ක් තැන්පත් කළ විට ලැබෙන පොලී ආදායම කීයද?",
          correct = "රු. ${fmt(interest)}",
          distractors = listOf(
            "රු. ${fmt(deposit + interest)}",
            "රු. ${fmt(interest / 2)}",
            "රු. ${fmt(interest + 2500)}"
          ),
          explanation = "වාර්ෂික පොලිය = රු. ${fmt(deposit)} × $rate% = රු. ${fmt(interest)}"
        )
      )
    }

    // 4. Foreign Trade Import Cost & Customs Duty (50 items)
    val importList = ArrayList<QSpec>(50)
    for (i in 1..50) {
      val usd = 1000 + i * 200
      val exRate = 300
      val lkrBase = usd * exRate
      val dutyPct = if (i % 2 == 0) 10 else 20
      val duty = (lkrBase * dutyPct) / 100
      val totalCost = lkrBase + duty
      importList.add(
        QSpec(
          topic = "විදේශ වෙළඳාම",
          questionText = "ඇමෙරිකානු ඩොලර් ${fmt(usd)} ක් වටිනා භාණ්ඩ තොගයක් ඩොලරය රු. 300 බැගින් ආනයනය කර ඒ මත $dutyPct% ක රේගු තීරුබදු ගෙවූ විට මුළු ආනයන පිරිවැය කීයද?",
          correct = "රු. ${fmt(totalCost)}",
          distractors = listOf(
            "රු. ${fmt(lkrBase)}",
            "රු. ${fmt(duty)}",
            "රු. ${fmt(lkrBase - duty)}"
          ),
          explanation = "රුපියල් වටිනාකම = රු. ${fmt(lkrBase)}; තීරුබදු = රු. ${fmt(duty)}; මුළු පිරිවැය = රු. ${fmt(totalCost)}"
        )
      )
    }

    // 5. Stock Exchange Dividend Income (50 items)
    val divList = ArrayList<QSpec>(50)
    for (i in 1..50) {
      val shares = 1000 + i * 200
      val dps = listOf(2, 3, 4, 5)[i % 4]
      val divIncome = shares * dps
      divList.add(
        QSpec(
          topic = "ආයෝජන හා කොටස් වෙළඳපොළ",
          questionText = "ආයෝජකයෙකු සතුව පොදු සමාගමක සාමාන්‍ය කොටස් ${fmt(shares)} ක් ඇති අතර සමාගම කොටසකට රු. $dps ක ලාභාංශයක් ප්‍රකාශයට පත් කළහොත් ඔහුට ලැබෙන මුළු ලාභාංශ ආදායම කීයද?",
          correct = "රු. ${fmt(divIncome)}",
          distractors = listOf(
            "රු. ${fmt(shares + dps)}",
            "රු. ${fmt(divIncome / 2)}",
            "රු. ${fmt(divIncome + 1000)}"
          ),
          explanation = "මුළු ලාභාංශය = කොටස් ගණන × කොටසකට ලාභාංශය = ${fmt(shares)} × $dps = රු. ${fmt(divIncome)}"
        )
      )
    }

    // 6. Marketing Sales Commission & Earnings (50 items)
    val commList = ArrayList<QSpec>(50)
    for (i in 1..50) {
      val basic = 25000 + i * 1000
      val sales = 100000 + i * 20000
      val commPct = if (i % 2 == 0) 5 else 4
      val comm = (sales * commPct) / 100
      val totalPay = basic + comm
      commList.add(
        QSpec(
          topic = "අලෙවිකරණ කළමනාකරණය",
          questionText = "විකුණුම් නියෝජිතයෙකුට මාසික මූලික වැටුප රු. ${fmt(basic)} ක් සහ මුළු විකුණුම්වලින් $commPct% ක කොමිස් මුදලක් හිමිවේ. මාසයේ විකුණුම් රු. ${fmt(sales)} ක් නම් ඔහුගේ මුළු ආදායම කීයද?",
          correct = "රු. ${fmt(totalPay)}",
          distractors = listOf(
            "රු. ${fmt(comm)}",
            "රු. ${fmt(basic)}",
            "රු. ${fmt(totalPay + 5000)}"
          ),
          explanation = "කොමිස් මුදල = රු. ${fmt(comm)}. මුළු ආදායම = රු. ${fmt(basic)} + රු. ${fmt(comm)} = රු. ${fmt(totalPay)}"
        )
      )
    }

    // 7. Partnership Interest on Advances (Section 24 — 5% Rule) & Capital Return (50 items)
    val partBsList = ArrayList<QSpec>(50)
    for (i in 1..50) {
      val loan = 100000 + i * 20000
      val int5 = (loan * 5) / 100
      partBsList.add(
        QSpec(
          topic = "ව්‍යාපාර හිමිකාරිත්වය",
          questionText = "ලිඛිත හවුල් ගිවිසුමක් නොමැති හවුල් ව්‍යාපාරයක හවුල්කරුවෙකු ප්‍රාග්ධනයට අමතරව රු. ${fmt(loan)} ක ණය මුදලක් ව්‍යාපාරයට ලබා දී ඇත්නම්, 1890 ආඥාපනත අනුව ඔහුට හිමිවන වාර්ෂික පොලිය කීයද?",
          correct = "රු. ${fmt(int5)}",
          distractors = listOf(
            "රු. ${fmt((loan * 10) / 100)}",
            "රු. ${fmt((loan * 8) / 100)}",
            "රු. ${fmt((loan * 12) / 100)}"
          ),
          explanation = "1890 හවුල් ව්‍යාපාර ආඥාපනතේ 24 වගන්තිය අනුව අතිරේක ණය සඳහා වාර්ෂිකව 5% ක පොලියක් හිමිවේ."
        )
      )
    }

    return listOf(pricingList, insList, bankIntList, importList, divList, commList, partBsList)
  }

  /**
   * High-precision, authentic G.C.E. O/L Business Studies theory MCQs (~65 items).
   */
  private fun buildCuratedBusinessStudiesMcqs(): List<QSpec> {
    val list = mutableListOf<QSpec>()
    fun add(topic: String, q: String, a: String, d: List<String>, exp: String) {
      list.add(QSpec(topic, q, a, d, exp))
    }

    add("මූලික ව්‍යාපාර සංකල්ප", "මිනිස් අවශ්‍යතාවල පොදු ලක්ෂණයක් වන්නේ කුමක්ද?", "සීමිත හා පැවැත්මට අත්‍යවශ්‍ය වීම", listOf("අසීමිත හා සංකීර්ණ වීම", "පුද්ගල ආදායම අනුව වෙනස් වීම", "මිලදී ගැනීමට මුදල් අවශ්‍යම වීම"), "මූලික අවශ්‍යතා සෑම මිනිසෙකුටම පොදු වන අතර සීමිත වේ.")
    add("මූලික ව්‍යාපාර සංකල්ප", "පිපාසය සංසිඳුවා ගැනීම සඳහා පලතුරු බීම පානය කිරීම කුමන සංකල්පයට අයත්ද?", "උවමනාවක්", listOf("මූලික අවශ්‍යතාවක්", "නිෂ්පාදන සාධකයක්", "අවස්ථිති පිරිවැයක්"), "පිපාසය අවශ්‍යතාවක් වන අතර පලතුරු බීම තෝරා ගැනීම උවමනාවකි.")
    add("මූලික ව්‍යාපාර සංකල්ප", "ව්‍යවසායකත්වය යන නිෂ්පාදන සාධකය වෙනුවෙන් හිමිවන ප්‍රතිලාභය කුමක්ද?", "ලාභය", listOf("වැටුප", "බදු කුලිය", "පොලිය"), "භූමියට කුලියද, ශ්‍රමයට වැටුපද, ප්‍රාග්ධනයට පොලියද, ව්‍යවසායකත්වයට ලාභයද ලැබේ.")
    add("මූලික ව්‍යාපාර සංකල්ප", "ප්‍රාග්ධනය නම් නිෂ්පාදන සාධකය සඳහා හිමිවන ප්‍රතිලාභය කුමක්ද?", "පොලිය", listOf("ලාභය", "කුලිය", "වැටුප"), "ප්‍රාග්ධනය යෙදවීම වෙනුවෙන් හිමිවන ප්‍රතිලාභය පොලිය වේ.")
    add("මූලික ව්‍යාපාර සංකල්ප", "ශ්‍රී ලංකාවේ ක්‍රියාත්මක වන ප්‍රධාන ආර්ථික පද්ධති ආකෘතිය කුමක්ද?", "මිශ්‍ර ආර්ථික පද්ධතිය", listOf("නිදහස් ධනවාදී පද්ධතිය", "මධ්‍යගත සමාජවාදී පද්ධතිය", "සාම්ප්‍රදායික හුවමාරු පද්ධතිය"), "රාජ්‍ය අංශය සහ පෞද්ගලික අංශය යන දෙකම ක්‍රියාත්මක වන බැවින් මිශ්‍ර ආර්ථිකයකි.")
    add("මූලික ව්‍යාපාර සංකල්ප", "කෘෂිකර්මය, ධීවර කර්මාන්තය හා පතල් කැණීම අයත් වන්නේ කුමන නිෂ්පාදන අංශයටද?", "ප්‍රාථමික අංශයට", listOf("ද්විතීයික අංශයට", "තෘතීයික අංශයට", "සේවා අංශයට"), "ස්වභාවධර්මයෙන් සෘජුවම සම්පත් ලබාගන්නා කර්මාන්ත ප්‍රාථමික අංශයට අයත් වේ.")
    add("මූලික ව්‍යාපාර සංකල්ප", "එක් විකල්පයක් තෝරා ගැනීමේදී කැප කිරීමට සිදුවන ඊළඟ හොඳම විකල්පයේ වටිනාකම කුමක්ද?", "අවස්ථිති පිරිවැය", listOf("සෘජු පිරිවැය", "මූල්‍ය පිරිවැය", "ආන්තික පිරිවැය"), "සම්පත් හිඟකම නිසා තේරීමක් කිරීමේදී අත්හරින ඊළඟ හොඳම විකල්පය අවස්ථිති පිරිවැයයි.")
    add("ව්‍යාපාර පරිසරය", "ව්‍යාපාරයක කළමනාකාරිත්වයට සෘජුවම පාලනය කළ හැකි පරිසරය කුමක්ද?", "අභ්‍යන්තර පරිසරය", listOf("සාර්ව පරිසරය", "ක්ෂුද්‍ර පරිසරය", "ගෝලීය පරිසරය"), "හිමිකරුවන්, සේවකයින් සහ සංවිධාන සංස්කෘතිය අභ්‍යන්තර පරිසරයට අයත් වේ.")
    add("ව්‍යාපාර පරිසරය", "පාරිභෝගිකයින්, සැපයුම්කරුවන් සහ තරඟකරුවන් අයත් වන පරිසර ස්ථරය කුමක්ද?", "ක්ෂුද්‍ර පරිසරය", listOf("අභ්‍යන්තර පරිසරය", "සාර්ව පරිසරය", "භූගෝලීය පරිසරය"), "ව්‍යාපාරයේ එදිනෙදා කටයුතුවලට සමීපව බලපාන බාහිර පාර්ශ්ව ක්ෂුද්‍ර පරිසරයයි.")
    add("ව්‍යාපාර පරිසරය", "රටක උද්ධමනය, පොලී අනුපාත හා විනිමය අනුපාත ව්‍යාපාරයේ කුමන බාහිර පරිසරයට අයත්ද?", "ආර්ථික පරිසරයට", listOf("දේශපාලන පරිසරයට", "තාක්ෂණික පරිසරයට", "සමාජ සංස්කෘතික පරිසරයට"), "මූල්‍ය හා ආර්ථික විචල්‍යයන් ආර්ථික පරිසරය යටතට ගැනේ.")
    add("ව්‍යාපාර පරිසරය", "SWOT විශ්ලේෂණයේදී ව්‍යාපාරයකට බාහිර පරිසරයෙන් උදාවන වාසිදායක තත්ත්වයන් හඳුන්වන්නේ කුමක්ද?", "අවස්ථා", listOf("ශක්තීන්", "දුර්වලතා", "තර්ජන"), "අභ්‍යන්තර පරිසරයෙන් ශක්තීන් හා දුර්වලතාද, බාහිර පරිසරයෙන් අවස්ථා හා තර්ජනද හඳුනාගනී.")
    add("ව්‍යාපාර පාර්ශ්වකරුවන්", "ව්‍යාපාරයේ රැකියා සුරක්ෂිතතාව හා සාධාරණ වැටුප් අපේක්ෂා කරන පාර්ශ්වකරුවා කවුද?", "සේවකයින්", listOf("ණයහිමියන්", "පාරිභෝගිකයින්", "තරඟකරුවන්"), "සේවකයින් සුදුසු සේවා කොන්දේසි, වැටුප් හා උසස්වීම් අපේක්ෂා කරයි.")
    add("ව්‍යාපාර පාර්ශ්වකරුවන්", "ව්‍යාපාරයෙන් නියමිත බදු මුදල් අයවීම සහ නීති රෙගුලාසි පිළිපැදීම අපේක්ෂා කරන්නේ කවුද?", "රජය", listOf("සැපයුම්කරුවන්", "බැංකු ආයතන", "කොටස්කරුවන්"), "රජය බදු ආදායම සහ ආර්ථික නීති අනුකූලතාව අපේක්ෂා කරයි.")
    add("ව්‍යාපාර හිමිකාරිත්වය", "හවුල් ව්‍යාපාර පාලනය කෙරෙන ශ්‍රී ලංකාවේ මූලික නීතිමය පනත කුමක්ද?", "1890 හවුල් ව්‍යාපාර ආඥාපනත", listOf("2007 අංක 07 සමාගම් පනත", "1972 සමුපකාර සමිති පනත", "1918 ව්‍යාපාර නාම ආඥාපනත"), "1890 හවුල් ව්‍යාපාර ආඥාපනත මඟින් හවුල් ව්‍යාපාර නියාමනය කෙරේ.")
    add("ව්‍යාපාර හිමිකාරිත්වය", "ලිඛිත හවුල් ගිවිසුමක් නොමැති විට හවුල්කරුවෙකු ව්‍යාපාරයට දුන් අතිරේක ණයකට හිමිවන වාර්ෂික පොලී අනුපාතය කීයද?", "5%", listOf("10%", "8%", "12%"), "1890 ආඥාපනතේ 24 වන වගන්තිය අනුව අත්තිකාරම් ණය සඳහා වාර්ෂිකව 5% ක පොලියක් හිමිවේ.")
    add("ව්‍යාපාර හිමිකාරිත්වය", "සාමාන්‍ය හවුල් ව්‍යාපාරයක සිටිය හැකි අවම සහ උපරිම හවුල්කරුවන් සංඛ්‍යාව කීයද?", "අවම 2, උපරිම 20", listOf("අවම 1, උපරිම 50", "අවම 7, උපරිම 20", "අවම 2, උපරිම 10"), "සාමාන්‍ය හවුල් ව්‍යාපාරයක අවම සාමාජිකයන් 2 ක් සහ උපරිම 20 ක් සිටිය හැක.")
    add("ව්‍යාපාර හිමිකාරිත්වය", "සමාගමක් එහි කොටස්කරුවන්ගෙන් වෙන්වූ ස්වාධීන පුද්ගලයෙකු ලෙස නීතියෙන් පිළිගැනීම කුමක්ද?", "නෛතික පුද්ගලභාවය", listOf("අසීමිත වගකීම", "ඒකාබද්ධ වගකීම", "පොදු නියෝජිතභාවය"), "සංස්ථාපිත සමාගමකට ස්වාධීන නෛතික පුද්ගලභාවය හිමිවේ.")
    add("ව්‍යාපාර හිමිකාරිත්වය", "සමුපකාර සමිතියක මහා සභා රැස්වීමේදී තීරණ ගැනීමේදී ක්‍රියාත්මක වන ඡන්ද බල රීතිය කුමක්ද?", "එක් සාමාජිකයෙකුට එක් ඡන්දයකි", listOf("කොටස් ප්‍රමාණය අනුව ඡන්ද හිමිවේ", "ප්‍රාග්ධන අනුපාතය අනුව ඡන්ද හිමිවේ", "අධ්‍යක්ෂ මණ්ඩලයට පමණක් ඡන්ද හිමිවේ"), "සමුපකාර ප්‍රජාතන්ත්‍රවාදී පාලනය යටතේ සෑම සාමාජිකයෙකුටම හිමිවන්නේ එක් ඡන්දයක් පමණි.")
    add("ව්‍යාපාර හිමිකාරිත්වය", "තනි පුද්ගල ව්‍යාපාරයක හිමිකරුගේ මුල් නම හැර වෙනත් වෙළඳ නාමයකින් ව්‍යාපාරය කරගෙන යන්නේ නම් එය ලියාපදිංචි කළ යුත්තේ කොතැනද?", "ප්‍රාදේශීය ලේකම් කාර්යාලයේ", listOf("සමාගම් රෙජිස්ට්‍රාර් කාර්යාලයේ", "ශ්‍රී ලංකා මහ බැංකුවේ", "පාරිභෝගික කටයුතු අධිකාරියේ"), "ව්‍යාපාර නාම ලියාපදිංචි කිරීම ප්‍රාදේශීය ලේකම් කාර්යාලයේදී සිදු කෙරේ.")
    add("රාජ්‍ය ව්‍යාපාර", "පාර්ලිමේන්තුවේ විශේෂ පනතක් මඟින් ස්ථාපිත කර ඇති රාජ්‍ය ව්‍යාපාර වර්ගය කුමක්ද?", "ව්‍යවස්ථාපිත සංස්ථා", listOf("රජයේ දෙපාර්තමේන්තු", "පෞද්ගලික සමාගම්", "සමුපකාර සමිති"), "ලංකා විදුලිබල මණ්ඩලය වැනි රාජ්‍ය සංස්ථා පාර්ලිමේන්තු පනතකින් පිහිටුවයි.")
    add("රාජ්‍ය ව්‍යාපාර", "රාජ්‍ය සංස්ථා හා රාජ්‍ය ව්‍යවසායන්හි මූල්‍ය විනය විමර්ශනය කරන පාර්ලිමේන්තු කමිටුව කුමක්ද?", "පොදු ව්‍යාපාර පිළිබඳ කාරක සභාව", listOf("පාරිභෝගික කටයුතු අධිකාරිය", "ශ්‍රී ලංකා ප්‍රමිති ආයතනය", "මහජන උපයෝගිතා කොමිසම"), "පොදු ව්‍යාපාර පිළිබඳ කාරක සභාව මඟින් රාජ්‍ය සංස්ථාවල මූල්‍ය පාලනය විමර්ශනය කෙරේ.")
    add("රාජ්‍ය ව්‍යාපාර", "රජයේ දෙපාර්තමේන්තු ව්‍යාපාරයක් සඳහා නිවැරදි උදාහරණයක් වන්නේ කුමක්ද?", "ශ්‍රී ලංකා දුම්රිය දෙපාර්තමේන්තුව", listOf("ලංකා විදුලිබල මණ්ඩලය", "ලංකා ඛනිජ තෙල් නීතිගත සංස්ථාව", "ශ්‍රී ලංකන් ගුවන් සමාගම"), "දුම්රිය සහ තැපැල් දෙපාර්තමේන්තු සෘජුවම අමාත්‍යාංශ යටතේ ක්‍රියාත්මක වේ.")
    add("ව්‍යාපාර ආචාරධර්ම", "පාරිභෝගිකයන්ට අවශ්‍ය තත්ත්ව ප්‍රමිතියෙන් යුතු දේශීය භාණ්ඩ සඳහා ප්‍රමිති සහතිකය නිකුත් කරන ආයතනය කුමක්ද?", "ශ්‍රී ලංකා ප්‍රමිති ආයතනය", listOf("පාරිභෝගික කටයුතු අධිකාරිය", "ශ්‍රී ලංකා මහ බැංකුව", "ශ්‍රී ලංකා රේගුව"), "ශ්‍රී ලංකා ප්‍රමිති ආයතනය මඟින් SLS තත්ත්ව සහතිකය පිරිනමයි.")
    add("ව්‍යාපාර ආචාරධර්ම", "ව්‍යාපාරයක් තම ලාභයෙන් කොටසක් සමාජයේ හා පරිසරයේ යහපැවැත්මට ස්වේච්ඡාවෙන් යෙදවීම කුමක්ද?", "ව්‍යාපාර සමාජ වගකීම", listOf("වෙළඳ ප්‍රවර්ධනය", "ප්‍රතිරක්ෂණය", "මිල පාලනය"), "සමාජ හා පාරිසරික සුබසෙත වෙනුවෙන් දායක වීම සමාජ වගකීමයි.")
    add("බැංකු පද්ධතිය", "ශ්‍රී ලංකා මහ බැංකුව පිහිටුවන ලද වර්ෂය සහ පනත කුමක්ද?", "1950 දී, 1949 මුදල් නීති පනත යටතේ", listOf("1971 දී, ජාතික ඉතිරිකිරීමේ පනත යටතේ", "1882 දී, විනිමය බිල්පත් පනත යටතේ", "2007 දී, සමාගම් පනත යටතේ"), "1949 අංක 58 දරන මුදල් නීති පනත අනුව 1950 අගෝස්තු 28 දින මහ බැංකුව ඇරඹිණි.")
    add("බැංකු පද්ධතිය", "තැන්පතු සහ පොලිය සඳහා සියයට සියයක්ම රජයේ ඇපකරය හිමි ශ්‍රී ලංකාවේ බැංකුව කුමක්ද?", "ජාතික ඉතිරිකිරීමේ බැංකුව", listOf("කොමර්ෂල් බැංකුව", "සම්පත් බැංකුව", "DFCC බැංකුව"), "ජාතික ඉතිරිකිරීමේ බැංකු පනත යටතේ රජයේ පූර්ණ ඇපකරය හිමිවේ.")
    add("බැංකු පද්ධතිය", "වාණිජ බැංකු විසින් ආර්ථිකයේ මුදල් සැපයුම ගුණනය කිරීමේ ක්‍රියාවලිය හඳුන්වන්නේ කුමක්ද?", "ණය මැවීම", listOf("මුදල් නෝට්ටු මුද්‍රණය", "ප්‍රතිරක්ෂණය", "විනිමය පාලනය"), "ප්‍රාථමික තැන්පතුවලින් සංචිත තබා ඉතිරිය නැවත ණය දීමෙන් වාණිජ බැංකු ණය මැවීම සිදු කරයි.")
    add("බැංකු සේවා", "චෙක්පතක් ලියා අත්සන් කරන ගිණුම් හිමියා හඳුන්වන නම කුමක්ද?", "අඳින්නා", listOf("ඇඳියා", "ආදායකයා", "අනුමත කරන්නා"), "චෙක්පත නිකුත් කරන්නා අඳින්නා, බැංකුව ඇඳියා සහ මුදල් ලබන්නා ආදායකයා වේ.")
    add("බැංකු සේවා", "චෙක්පතක් මුදල් කිරීම සඳහා බැංකුව විසින් මුදල් ගෙවිය යුතු පාර්ශ්වය හඳුන්වන්නේ කුමක්ද?", "ඇඳියා", listOf("අඳින්නා", "ආදායකයා", "ණයහිමියා"), "චෙක්පතේ ඇඳියා වන්නේ ගිණුම පවතින වාණිජ බැංකුවයි.")
    add("බැංකු සේවා", "සාමාන්‍යයෙන් චෙක්පතක් එහි ලියා ඇති දින සිට කොපමණ කාලයක් ඇතුළත ඉදිරිපත් නොකළහොත් කල් ඉකුත් වේද?", "මාස 6 ක්", listOf("මාස 3 ක්", "මාස 12 ක්", "දින 30 ක්"), "දින 6 මාසය ඉක්මවූ චෙක්පත් පරණ වූ චෙක්පත් ලෙස බැංකුවෙන් අගෞරව කෙරේ.")
    add("බැංකු සේවා", "සෑම මසකම නිශ්චිත දිනයකදී එකම මුදලක් ස්වයංක්‍රීයව වෙනත් ගිණුමකට ගෙවන ලෙස ගිණුම්කරු බැංකුවට දෙන උපදෙස කුමක්ද?", "ස්ථාවර නියෝගය", listOf("බැංකු අයිරාව", "සෘජු හර කිරීම", "බැංකු කෙටුම්පත"), "ණය වාරික හෝ කුලී වැනි නියත මුදල් නිතිපතා ගෙවීමට ස්ථාවර නියෝග ලබා දේ.")
    add("බැංකු සේවා", "විදුලි හෝ ජල බිල්පත් වැනි මාසිකව මුදල වෙනස් වන ගෙවීම් ස්වයංක්‍රීයව ගිණුමෙන් අය කරගැනීමට දෙන අවසරය කුමක්ද?", "සෘජු හර කිරීම", listOf("ස්ථාවර නියෝගය", "බැංකු කෙටුම්පත", "විවෘත චෙක්පත"), "මුදල වෙනස් වන බිල්පත් අදාළ ආයතනයට සෘජුවම අය කරගැනීම සෘජු හර කිරීමයි.")
    add("රක්ෂණය", "රක්ෂණ ඔප්පුවක් නිකුත් කර අවදානම භාරගන්නා රක්ෂණ සමාගම හඳුන්වන්නේ කවුරුන් ලෙසද?", "රක්ෂකයා", listOf("රක්ෂිතයා", "තැරැව්කරු", "ප්‍රතිලාභියා"), "රක්ෂකයා යනු රක්ෂණ ආවරණය සපයන ආයතනය වන අතර රක්ෂිතයා යනු ඔප්පු හිමියාය.")
    add("රක්ෂණය", "සිදුවූ හානිය වෙනුවෙන් වන්දි ගෙවූ පසු විනාශ වූ දේපළෙහි අයිතිය රක්ෂණ සමාගමට පැවරීමේ මූලධර්මය කුමක්ද?", "ප්‍රතිපූරණ මූලධර්මය", listOf("දායකත්ව මූලධර්මය", "ආසන්නතම හේතු මූලධර්මය", "රක්ෂණීය හිමිකම"), "වන්දි ලබාගත් පසු රක්ෂිතයා සුන්බුන් විකුණා අමතර ලාභයක් ලැබීම ප්‍රතිපූරණය මඟින් වළකයි.")
    add("රක්ෂණය", "එකම දේපළ රක්ෂණ සමාගම් දෙකක රක්ෂණය කර ඇති විට හානියකදී වන්දිය සමාගම් අතර බෙදා ගෙවීමේ මූලධර්මය කුමක්ද?", "දායකත්ව මූලධර්මය", listOf("ප්‍රතිපූරණ මූලධර්මය", "උපරිම සද්භාවය", "ප්‍රතිරක්ෂණය"), "ද්විත්ව රක්ෂණයේදී සමාගම් දෙකම සැබෑ අලාභය අනුපාතිකව බෙදා ගෙවයි.")
    add("රක්ෂණය", "දේපළක නියම වටිනාකමට වඩා අඩු අගයකට රක්ෂණය කර ඇති විට අර්ධ හානියකදී වන්දිය අඩුකර ගෙවීම කුමන නියමයද?", "සාමාන්‍ය රීතිය", listOf("ප්‍රතිපූරණ රීතිය", "දායකත්ව රීතිය", "ක්ෂතිපූරණ රීතිය"), "අප්‍රමාණික රක්ෂණයේදී සාමාන්‍ය රීතිය අනුව අනුපාතිකව වන්දි ගෙවනු ලැබේ.")
    add("සන්නිවේදනය", "සන්නිවේදන ක්‍රියාවලිය සම්පූර්ණ වී පණිවුඩය නිවැරදිව තේරුම් ගත් බව තහවුරු වන අංගය කුමක්ද?", "ප්‍රතිපෝෂණය", listOf("කේතනය", "නාලිකාව", "විකේතනය"), "ප්‍රතිග්‍රාහකයාගෙන් ලැබෙන ප්‍රතිපෝෂණය මඟින් සන්නිවේදනයේ සාර්ථකත්වය මනිනු ලැබේ.")
    add("සන්නිවේදනය", "අනාගත යොමුව සඳහා ස්ථිර සාක්ෂියක් ලෙස තබා ගැනීමට වඩාත්ම සුදුසු සන්නිවේදන ක්‍රමය කුමක්ද?", "ලිඛිත සන්නිවේදනය", listOf("වාචික සන්නිවේදනය", "අවාචික සන්නිවේදනය", "දුරකථන සංවාදය"), "ලිපි, චක්‍රලේඛ සහ විද්‍යුත් තැපෑල ස්ථිර ලිඛිත සාක්ෂි සපයයි.")
    add("සන්නිවේදනය", "ආයතනයක සේවකයින්ට පමණක් තොරතුරු හුවමාරු කර ගැනීමට සකස් කළ අභ්‍යන්තර පරිගණක ජාලය කුමක්ද?", "අභ්‍යන්තර ජාලය", listOf("පොදු අන්තර්ජාලය", "බාහිර සමාජ ජාලය", "විද්‍යුත් වාණිජ අඩවිය"), "ආයතනය තුළ සුරක්ෂිත තොරතුරු හුවමාරුවට අභ්‍යන්තර ජාලය භාවිත කෙරේ.")
    add("ප්‍රවාහනය හා සැපයුම්", "ව්‍යාපාරයක භාණ්ඩ ප්‍රවාහනය මඟින් නිර්මාණය කරනු ලබන ප්‍රධාන උපයෝගීතාව කුමක්ද?", "ස්ථානීය උපයෝගීතාව", listOf("කාලීන උපයෝගීතාව", "හිමිකාරිත්ව උපයෝගීතාව", "ස්වරූප උපයෝගීතාව"), "භාණ්ඩ අවශ්‍ය ස්ථානයට ගෙනයාමෙන් ස්ථානීය උපයෝගීතාවද, ගබඩා කිරීමෙන් කාලීන උපයෝගීතාවද බිහිවේ.")
    add("ප්‍රවාහනය හා සැපයුම්", "ගබඩාකරණය මඟින් නිෂ්පාදන හා පරිභෝජන කාල අතර පරතරය පියවා ඇති කරන උපයෝගීතාව කුමක්ද?", "කාලීන උපයෝගීතාව", listOf("ස්ථානීය උපයෝගීතාව", "ස්වරූප උපයෝගීතාව", "සේවා උපයෝගීතාව"), "අතිරික්ත කාලයේ නිපදවන භාණ්ඩ හිඟ කාලයේදී සැපයීමට ගබඩාකරණය ඉවහල් වේ.")
    add("ප්‍රවාහනය හා සැපයුම්", "ගෙයින් ගෙට සේවාව සෘජුවම සැපයිය හැකි ප්‍රවාහන මාධ්‍යය කුමක්ද?", "මාර්ග ප්‍රවාහනය", listOf("දුම්රිය ප්‍රවාහනය", "මුහුදු ප්‍රවාහනය", "ගුවන් ප්‍රවාහනය"), "ලොරි හා වෑන් රථ මඟින් සෘජුවම ගැනුම්කරුගේ දොරකඩටම භාණ්ඩ ගෙන යා හැක.")
    add("ප්‍රවාහනය හා සැපයුම්", "ආනයනික භාණ්ඩ රේගු තීරුබදු ගෙවන තෙක් ආරක්ෂිතව රඳවා තබාගන්නා ගබඩා විශේෂය කුමක්ද?", "තීරුබදු ගබඩා", listOf("පෞද්ගලික ගබඩා", "ශීතාගාර ගබඩා", "තොග සිල්ලර ගබඩා"), "රේගු පාලනය යටතේ තීරුබදු ගෙවන තෙක් ආනයන භාණ්ඩ තීරුබදු ගබඩාවල තැන්පත් කෙරේ.")
    add("විදේශ වෙළඳාම", "භාණ්ඩ නැවට භාරගත් බවට නැව් සමාගම විසින් නිකුත් කරන, භාණ්ඩවල අයිතිය තහවුරු කරන ලියවිල්ල කුමක්ද?", "නැව්ගත කිරීමේ බිල්පත", listOf("ණයවර ලිපිය", "වාණිජ ඉන්වොයිසිය", "විනිමය බිල්පත"), "නැව්ගත කිරීමේ බිල්පත වරායෙන් භාණ්ඩ නිදහස් කරගැනීමට අත්‍යවශ්‍ය අයිතිවාසිකම් ලේඛනයයි.")
    add("විදේශ වෙළඳාම", "රටක දෘශ්‍ය භාණ්ඩ අපනයන ආදායමට වඩා ආනයන වියදම වැඩිවීම නිසා ඇතිවන තත්ත්වය කුමක්ද?", "වෙළඳ හිඟය", listOf("වෙළඳ අතිරික්තය", "ගෙවුම් ශේෂ අතිරික්තය", "ප්‍රාග්ධන අතිරික්තය"), "ආනයන වියදම අපනයන ආදායම ඉක්මවූ විට අහිතකර වෙළඳ ශේෂයක් හෙවත් වෙළඳ හිඟයක් ඇතිවේ.")
    add("අලෙවිකරණය", "අලෙවිකරණ මිශ්‍රයේ ආදායම් උපයා දෙන එකම විචල්‍යය ලෙස සැලකෙන්නේ කුමක්ද?", "මිල", listOf("නිෂ්පාදිතය", "ස්ථානය", "ප්‍රවර්ධනය"), "නිෂ්පාදිතය, ස්ථානය සහ ප්‍රවර්ධනය සඳහා වියදම් දැරිය යුතු වුවද ආදායම ලැබෙන්නේ මිල මඟිනි.")
    add("අලෙවිකරණය", "භාණ්ඩයක් ආරක්ෂා කරමින් පාරිභෝගික ආකර්ෂණය දිනාගන්නා බැවින් 'නිහඬ විකුණුම්කරු' ලෙස හඳුන්වන්නේ කුමක්ද?", "ඇසුරුම්කරණය", listOf("මිල නියම කිරීම", "ප්‍රවාහනය", "වෙළඳපොළ ඛණ්ඩනය"), "සුපිරි වෙළඳසැල්වල ස්වයං සේවා රාක්කවලදී ඇසුරුම පාරිභෝගිකයා ආකර්ෂණය කරයි.")
    add("අලෙවිකරණය", "මුදල් ගෙවා ජනමාධ්‍ය හරහා සිදුකරන පෞද්ගලික නොවන ප්‍රවර්ධන උපක්‍රමය කුමක්ද?", "වෙළඳ දැන්වීම්", listOf("පෞද්ගලික විකිණීම", "මහජන සම්බන්ධතා", "විකුණුම් ප්‍රවර්ධනය"), "රූපවාහිනී, පුවත්පත් හා ගුවන්විදුලි වෙළඳ දැන්වීම් පෞද්ගලික නොවන සන්නිවේදන ක්‍රමයකි.")
    add("අලෙවිකරණය", "කෙටිකාලීනව විකුණුම් ක්ෂණිකව ඉහළ නැංවීමට ලබාදෙන මිල වට්ටම් හා නොමිලේ සාම්පල අයත් වන්නේ කුමකටද?", "විකුණුම් ප්‍රවර්ධනයට", listOf("මහජන සම්බන්ධතාවට", "පෞද්ගලික විකිණීමට", "සන්නාමකරණයට"), "පාරිභෝගිකයන් ක්ෂණිකව මිලදී ගැනීමට පොළඹවන කෙටිකාලීන දිරිගැන්වීම් විකුණුම් ප්‍රවර්ධනයයි.")
    add("අලෙවිකරණය", "විෂමජාතීය වෙළඳපොළක් සමාන ලක්ෂණ ඇති කුඩා කණ්ඩායම්වලට බෙදා වෙන් කිරීම හඳුන්වන්නේ කුමක්ද?", "වෙළඳපොළ ඛණ්ඩනය", listOf("සන්නාමකරණය", "වෙළඳපොළ පර්යේෂණය", "මිල විචලනය"), "වයස, ආදායම හෝ රුචිකත්වය අනුව වෙළඳපොළ බෙදීම වෙළඳපොළ ඛණ්ඩනයයි.")
    add("අලෙවිකරණය", "සේවා අලෙවිකරණ මිශ්‍රය සඳහා සාම්ප්‍රදායික 4Ps වලට අමතරව එක්වන සංරචක 3 මොනවාද?", "සේවකයින්, ක්‍රියාවලිය, භෞතික සාක්ෂි", listOf("භූමිය, ශ්‍රමය, ප්‍රාග්ධනය", "නිෂ්පාදිතය, මිල, ස්ථානය", "වැටුප්, කුලිය, පොලිය"), "සේවාවල විශේෂ ලක්ෂණ නිසා People, Process සහ Physical Evidence අමතරව එක් කෙරේ.")
    add("කළමනාකරණය", "අපේක්ෂිත ඉලක්ක කරා ළඟාවීමට අනාගත ක්‍රියාමාර්ග කල්තියා තීරණය කිරීමේ කළමනාකරණ කාර්යය කුමක්ද?", "සැලසුම්කරණය", listOf("සංවිධානකරණය", "මෙහෙයවීම", "පාලනය"), "සැලසුම්කරණය යනු අනාගත අරමුණු හා ඒවා ඉටුකර ගන්නා ක්‍රම කල්තියා තීරණය කිරීමයි.")
    add("කළමනාකරණය", "සැලසුම් කළ පරිදි කටයුතු සිදුවේදැයි මැන බලා අඩුපාඩු නිවැරදි කිරීමේ කළමනාකරණ කාර්යය කුමක්ද?", "පාලනය", listOf("සැලසුම්කරණය", "සංවිධානකරණය", "අභිප්‍රේරණය"), "පාලනය මඟින් සැබෑ කාර්යසාධනය සහ ප්‍රමිතීන් සසඳා නිවැරදි කිරීම් සිදු කෙරේ.")
    add("කළමනාකරණය", "ආයතනයේ කාර්යයන් බෙදා වෙන්කර අධිකාරී බලය සහ වගකීම් පැවරීමේ කළමනාකරණ කාර්යය කුමක්ද?", "සංවිධානකරණය", listOf("සැලසුම්කරණය", "පාලනය", "නායකත්වය"), "සංවිධාන ව්‍යුහය ගොඩනගා රාජකාරි පැවරීම සංවිධානකරණයයි.")
    add("ව්‍යවසායකත්වය", "ව්‍යවසායකයෙකු සතුවිය යුතු ප්‍රධානතම ගුණාංගයක් ලෙස සැලකෙන්නේ කුමක්ද?", "ගණනය කළ අවදානම් භාරගැනීමේ හැකියාව", listOf("අන් අයගේ නියෝග මත පමණක් ක්‍රියා කිරීම", "නවෝත්පාදන හා වෙනස්කම් ප්‍රතික්ෂේප කිරීම", "අසාර්ථක වීමට බියෙන් තීරණ නොගෙන සිටීම"), "ව්‍යවසායකයා නව අවස්ථා හඳුනාගෙන ගණනය කළ අවදානම් දරමින් නවෝත්පාදන සිදු කරයි.")
    add("පාරිභෝගික ආරක්ෂණය", "ශ්‍රී ලංකාවේ පාරිභෝගික අයිතිවාසිකම් සුරක්ෂිත කිරීම සහ අසාධාරණ වෙළඳ ක්‍රියා වැළැක්වීම සඳහා පිහිටුවා ඇති ප්‍රධාන ආයතනය කුමක්ද?", "පාරිභෝගික කටයුතු පිළිබඳ අධිකාරිය", listOf("ශ්‍රී ලංකා රේගු දෙපාර්තමේන්තුව", "මහ බැංකු මූල්‍ය මණ්ඩලය", "සමාගම් රෙජිස්ට්‍රාර් කාර්යාලය"), "2003 අංක 09 දරන පනතින් පාරිභෝගික කටයුතු පිළිබඳ අධිකාරිය පිහිටුවා ඇත.")
    add("පාරිභෝගික ආරක්ෂණය", "භාණ්ඩයක නිෂ්පාදන දිනය, කල් ඉකුත් වන දිනය හා අඩංගු ද්‍රව්‍ය පැහැදිලිව සඳහන් කිරීමෙන් තහවුරු වන පාරිභෝගික අයිතිය කුමක්ද?", "තොරතුරු දැනගැනීමේ අයිතිය", listOf("ආරක්ෂාව පිළිබඳ අයිතිය", "තෝරා ගැනීමේ අයිතිය", "සවන් දීමේ අයිතිය"), "ලේබල් මඟින් නිවැරදි තොරතුරු ලබා දීම තොරතුරු දැනගැනීමේ අයිතිය සුරකී.")
    add("ආයෝජන හා කොටස් වෙළඳපොළ", "ශ්‍රී ලංකාවේ ප්‍රාග්ධන වෙළඳපොළ හා කොළඹ කොටස් හුවමාරුව නියාමනය කරන රාජ්‍ය ආයතනය කුමක්ද?", "ශ්‍රී ලංකා සුරැකුම්පත් හා විනිමය කොමිෂන් සභාව", listOf("ශ්‍රී ලංකා ප්‍රමිති ආයතනය", "ශ්‍රී ලංකා ආයෝජන මණ්ඩලය", "රක්ෂණ නියාමන කොමිෂන් සභාව"), "SEC ආයතනය මඟින් කොටස් වෙළඳපොළ ගනුදෙනු නියාමනය හා ආයෝජක ආරක්ෂණය සිදු කෙරේ.")
    add("ආයෝජන හා කොටස් වෙළඳපොළ", "සමාගමක් මුල් වරට මහජනතාවට කොටස් නිකුත් කර ප්‍රාග්ධනය රැස්කර ගන්නා වෙළඳපොළ කුමක්ද?", "ප්‍රාථමික වෙළඳපොළ", listOf("ද්විතීයික වෙළඳපොළ", "මුදල් වෙළඳපොළ", "විදේශ විනිමය වෙළඳපොළ"), "මුල් නිකුතු ප්‍රාථමික වෙළඳපොළේද, දැනට නිකුත් කළ කොටස් නැවත විකිණීම ද්විතීයික වෙළඳපොළේද සිදුවේ.")
    add("ආයෝජන හා කොටස් වෙළඳපොළ", "සමාගමක් ලාභ ලබන විට ප්‍රථමයෙන්ම ස්ථිර ප්‍රතිශතයක ලාභාංශ ලබා ගැනීමේ හිමිකම ඇත්තේ කාටද?", "වරණීය කොටස්කරුවන්ට", listOf("සාමාන්‍ය කොටස්කරුවන්ට", "ණයකර හිමියන්ට", "වෙළඳ ණයහිමියන්ට"), "සාමාන්‍ය කොටස්කරුවන්ට ලාභාංශ ගෙවීමට පෙර වරණීය කොටස්කරුවන්ට නිශ්චිත ලාභාංශ හිමිවේ.")
    add("විද්‍යුත් වාණිජ්‍යය", "එක් ව්‍යාපාර ආයතනයක් තවත් ව්‍යාපාර ආයතනයක් සමඟ අන්තර්ජාලය හරහා සිදුකරන ගනුදෙනු ආකෘතිය කුමක්ද?", "ව්‍යාපාරයෙන් ව්‍යාපාරයට", listOf("ව්‍යාපාරයෙන් පාරිභෝගිකයාට", "පාරිභෝගිකයාගෙන් පාරිභෝගිකයාට", "රජයෙන් පුරවැසියාට"), "තොග සැපයුම්කරුවන් සහ නිෂ්පාදකයන් අතර මාර්ගගත ගනුදෙනු B2B ආකෘතියයි.")
    add("විද්‍යුත් වාණිජ්‍යය", "ව්‍යාපාරයකින් අවසන් පාරිභෝගිකයන් වෙත සෘජුවම මාර්ගගතව භාණ්ඩ හා සේවා අලෙවි කිරීමේ ක්‍රමය කුමක්ද?", "ව්‍යාපාරයෙන් පාරිභෝගිකයාට", listOf("ව්‍යාපාරයෙන් ව්‍යාපාරයට", "පාරිභෝගිකයාගෙන් ව්‍යාපාරයට", "ව්‍යාපාරයෙන් රජයට"), "මාර්ගගත සිල්ලර වෙළඳසැල් මඟින් පාරිභෝගිකයන්ට සෘජුවම අලෙවි කිරීම B2C වේ.")
    add("බැංකු සේවා", "චෙක්පතක මුහුණත හරහා සමාන්තර රේඛා දෙකක් ඇඳීමෙන් අදහස් කරන්නේ කුමක්ද?", "මුදල් ගිණුමක් හරහා පමණක් ගෙවීම", listOf("කවුන්ටරයෙන් අත්පිට මුදල් ලබාගැනීම", "චෙක්පත අවලංගු කර දැමීම", "චෙක්පතේ වලංගු කාලය දීර්ඝ කිරීම"), "රේඛනය කළ චෙක්පතක වටිනාකම ආදායකයාගේ බැංකු ගිණුමට පමණක් තැන්පත් කෙරේ.")
    add("බැංකු සේවා", "ගිණුමේ ඇති ශේෂයට වඩා වැඩි මුදලක් ආපසු ගැනීමට වාණිජ බැංකුවක් ජංගම ගිණුම් හිමියෙකුට දෙන පහසුකම කුමක්ද?", "බැංකු අයිරාව", listOf("ස්ථාවර තැන්පතුව", "උකස් ණය", "විනිමය කෙටුම්පත"), "ජංගම ගිණුම් හිමියන්ගේ කෙටිකාලීන මුදල් අවශ්‍යතා සඳහා බැංකු අයිරා පහසුකම ලබා දේ.")
    add("බැංකු සේවා", "බැංකුවක් විසින් වෙනත් පාර්ශ්වයකට මුදල් ගෙවීම තහවුරු කරමින් තමන් විසින්ම නිකුත් කරන ගෙවීම් ලේඛනය කුමක්ද?", "බැංකු කෙටුම්පත", listOf("විවෘත චෙක්පත", "ස්ථාවර නියෝගය", "ඉතුරුම් පාස්පොත"), "බැංකු කෙටුම්පත බැංකුවේම ඇපකරය සහිත බැවින් අරමුදල් නොමැතිව ප්‍රතික්ෂේප නොවේ.")
    add("ප්‍රවාහනය", "ගුවන් මඟින් භාණ්ඩ ප්‍රවාහනය කිරීමේදී ගුවන් සේවා සමාගම විසින් නිකුත් කරන ප්‍රවාහන ලේඛනය කුමක්ද?", "ගුවන් මාර්ග බිල්පත", listOf("නැව්ගත කිරීමේ බිල්පත", "දුම්රිය කුවිතාන්සිය", "වරාය නිෂ්කාශන පත්‍රය"), "ගුවන් ප්‍රවාහනයේදී ගුවන් මාර්ග බිල්පත භාණ්ඩ භාරගැනීමේ ලේඛනය ලෙස නිකුත් කෙරේ.")
    add("ප්‍රවාහනය", "බහාලුම් ප්‍රවාහනය මඟින් ආනයන හා අපනයන වෙළඳාමට ලැබෙන ප්‍රධානතම වාසිය කුමක්ද?", "භාණ්ඩ ආරක්ෂාව හා පැටවීමේ පහසුව", listOf("ගුවන් තැපැල් ගාස්තු සම්පූර්ණයෙන් ඉවත්වීම", "තීරුබදු සම්පූර්ණයෙන් අහෝසි වීම", "භාණ්ඩ නිෂ්පාදන පිරිවැය ශූන්‍ය වීම"), "බහාලුම්කරණය නිසා හානි, සොරකම් අඩු වී වරාය මෙහෙයුම් කඩිනම් වේ.")
    add("විදේශ වෙළඳාම", "අපනයනකරුට ගෙවීම් සුරක්ෂිතතාව තහවුරු කිරීම සඳහා ආනයනකරුගේ බැංකුව නිකුත් කරන ඇප ලියවිල්ල කුමක්ද?", "ණයවර ලිපිය", listOf("නැව්ගත කිරීමේ බිල්පත", "ආනයන බලපත්‍රය", "රක්ෂණ සහතිකය"), "ජාත්‍යන්තර වෙළඳාමේදී ගෙවීම පිළිබඳ විශ්වාසය තහවුරු කිරීමට ණයවර ලිපිය භාවිත වේ.")
    add("විදේශ වෙළඳාම", "භාණ්ඩ නිෂ්පාදනය කරන ලද රට නිල වශයෙන් තහවුරු කරමින් වාණිජ මණ්ඩලයක් නිකුත් කරන ලේඛනය කුමක්ද?", "ප්‍රභවස්ථාන සහතිකය", listOf("විනිමය බිල්පත", "ඇසුරුම් ලැයිස්තුව", "වාණිජ ඉන්වොයිසිය"), "වරණීය තීරුබදු සහන ලබාගැනීමට ප්‍රභවස්ථාන සහතිකය ඉදිරිපත් කළ යුතුය.")
    add("අලෙවිකරණය", "නිෂ්පාදනයේ සිට අවසන් පාරිභෝගිකයා දක්වා භාණ්ඩ ගලායාමේ සුමට ක්‍රියාවලිය සඳහා ස්ථාන විචල්‍යය යටතේ ගන්නා තීරණ මොනවාද?", "බෙදාහැරීමේ මාර්ග තීරණ", listOf("වට්ටම් ප්‍රතිපත්ති තීරණ", "ඇසුරුම් වර්ණ තීරණ", "ප්‍රචාරණ මාධ්‍ය තීරණ"), "තොග හා සිල්ලර වෙළඳුන් හරහා නිසි ස්ථානයට භාණ්ඩ ලබා දීම ස්ථාන විචල්‍යයයි.")
    add("අලෙවිකරණය", "භාණ්ඩයකට අනන්‍ය නාමයක්, සලකුණක් හෝ ලාංඡනයක් ලබා දී තරඟකරුවන්ගෙන් වෙන්කර දැක්වීම කුමක්ද?", "සන්නාමකරණය", listOf("ප්‍රමිතිකරණය", "වර්ගීකරණය", "මිල භේදකරණය"), "ශක්තිමත් සන්නාමයක් පාරිභෝගික පක්ෂපාතිත්වය සහ විශ්වාසය ගොඩනඟයි.")
    add("ව්‍යාපාර කළමනාකරණය", "සේවකයින් තුළ ස්වේච්ඡාවෙන් හා උද්‍යෝගයෙන් වැඩ කිරීමේ ආශාව ඇති කිරීමේ කළමනාකරණ ක්‍රියාවලිය කුමක්ද?", "අභිප්‍රේරණය", listOf("පාලනය", "විමධ්‍යගත කිරීම", "වාර්තාකරණය"), "මූල්‍ය හා මූල්‍ය නොවන දිරිගැන්වීම් මඟින් සේවක කාර්යසාධනය ඉහළ නැංවීම අභිප්‍රේරණයයි.")
    add("ව්‍යාපාර පරිසරය", "දේශීය ව්‍යාපාරිකයන් අතර නීති විරෝධී ඒකාධිකාරී ක්‍රියා වැළැක්වීම රජයේ කුමන ආර්ථික කාර්යභාරයට අයත්ද?", "තරඟකාරීත්වය නියාමනය කිරීම", listOf("මුදල් අච්චු ගැසීම", "යටිතල පහසුකම් ඉදිකිරීම", "සේවක බඳවා ගැනීම"), "සාධාරණ වෙළඳ තරඟයක් පවත්වා ගැනීම රජයේ නියාමන වගකීමකි.")
    add("රක්ෂණය", "රක්ෂණ ගිවිසුමකට එළඹෙන දෙපාර්ශ්වයම සියලු වැදගත් තොරතුරු සැඟවීමකින් තොරව හෙළි කළ යුතු බව කියවෙන මූලධර්මය කුමක්ද?", "උපරිම සද්භාවය", listOf("දායකත්ව මූලධර්මය", "ප්‍රතිපූරණ මූලධර්මය", "රක්ෂණීය හිමිකම"), "සත්‍ය තොරතුරු වසන් කළහොත් රක්ෂණ ඔප්පුව අවලංගු වීමට උපරිම සද්භාවය බලපායි.")
    add("රක්ෂණය", "රක්ෂණ සමාගමක් තමන් භාරගත් විශාල අවදානමකින් කොටසක් තවත් රක්ෂණ සමාගමක් වෙත පැවරීම හඳුන්වන්නේ කුමක්ද?", "ප්‍රතිරක්ෂණය", listOf("ද්විත්ව රක්ෂණය", "ප්‍රතිපූරණය", "සාමාන්‍ය රීතිය"), "අධික වටිනාකමකින් යුත් අවදානම් බෙදාගැනීමට රක්ෂකයා ප්‍රතිරක්ෂණය භාවිත කරයි.")
    add("සන්නිවේදනය", "ව්‍යාපාරයක පාරිභෝගිකයන්, සැපයුම්කරුවන් හා බැංකු වැනි බාහිර පාර්ශ්ව සමඟ සිදුකරන සන්නිවේදනය කුමක්ද?", "බාහිර සන්නිවේදනය", listOf("අභ්‍යන්තර සන්නිවේදනය", "තිරස් සන්නිවේදනය", "අවිධිමත් සන්නිවේදනය"), "ආයතන සීමාවෙන් පිටත පාර්ශ්ව සමඟ තොරතුරු හුවමාරුව බාහිර සන්නිවේදනයයි.")
    add("සන්නිවේදනය", "සේවකයෙකු විසින් තම අංශ ප්‍රධානියා වෙත යෝජනාවක් හෝ ප්‍රගති වාර්තාවක් ඉදිරිපත් කිරීම කුමන සන්නිවේදනයක්ද?", "උඩුගමන් සන්නිවේදනය", listOf("පහළගමන් සන්නිවේදනය", "තිරස් සන්නිවේදනය", "බාහිර සන්නිවේදනය"), "පහළ සිට ඉහළ කළමනාකරණය දෙසට ගලා යන තොරතුරු උඩුගමන් සන්නිවේදනයයි.")
    add("ව්‍යාපාර හිමිකාරිත්වය", "රාජ්‍ය හා පෞද්ගලික අංශ දෙකම එක්ව කොටස් ප්‍රාග්ධනය යොදවා පවත්වාගෙන යන ව්‍යාපාර ආකෘතිය කුමක්ද?", "රාජ්‍ය පෞද්ගලික හවුල් ව්‍යාපාර", listOf("තනි පුද්ගල ව්‍යාපාර", "සමුපකාර සමිති", "රජයේ දෙපාර්තමේන්තු"), "රාජ්‍ය සහ පෞද්ගලික හවුල්කාරිත්වය යටතේ මහා පරිමාණ යටිතල ව්‍යාපෘති ක්‍රියාත්මක වේ.")
    add("ව්‍යවසායකත්වය", "නව ව්‍යාපාරයක් ආරම්භ කිරීමට පෙර එහි ඉලක්ක, අලෙවිකරණ සහ මූල්‍ය පුරෝකථන ඇතුළත් ලේඛනය කුමක්ද?", "ව්‍යාපාර සැලැස්ම", listOf("සංගම් ප්‍රකාශය", "ශේෂ පිරික්සුම", "වාර්ෂික විගණන වාර්තාව"), "ව්‍යාපාර සැලැස්ම බැංකු ණය ලබාගැනීමට හා කළමනාකරණ මඟපෙන්වීමට අත්‍යවශ්‍ය වේ.")

    return list
  }

  /**
   * High-precision, authentic G.C.E. O/L Accounting theory MCQs (~65 items).
   */
  private fun buildCuratedAccountingMcqs(): List<QSpec> {
    val list = mutableListOf<QSpec>()
    fun add(topic: String, q: String, a: String, d: List<String>, exp: String) {
      list.add(QSpec(topic, q, a, d, exp))
    }

    add("ගිණුම්කරණ සංකල්ප", "ව්‍යාපාරය සහ එහි හිමිකරු ගිණුම්කරණයේදී එකිනෙකාගෙන් වෙන්වූ ඒකක දෙකක් ලෙස සැලකීමේ සංකල්පය කුමක්ද?", "ව්‍යාපාරික ආයතන සංකල්පය", listOf("මුදල් මිනුම් සංකල්පය", "ඓතිහාසික පිරිවැය සංකල්පය", "අඛණ්ඩ පැවැත්මේ සංකල්පය"), "හිමිකරුගේ පෞද්ගලික ගනුදෙනු ව්‍යාපාර ගිණුම්වලට මිශ්‍ර නොකිරීම මෙම සංකල්පයෙන් තහවුරු වේ.")
    add("ගිණුම්කරණ සංකල්ප", "මුදලින් ප්‍රකාශ කළ හැකි ගනුදෙනු පමණක් ගිණුම් පොත්වල සටහන් කිරීමේ සංකල්පය කුමක්ද?", "මුදල් මිනුම් සංකල්පය", listOf("ගැළපුම් සංකල්පය", "කාලච්ඡේද සංකල්පය", "ව්‍යාපාරික ආයතන සංකල්පය"), "සේවක දක්ෂතාව වැනි මුදලින් මැනිය නොහැකි කරුණු ගිණුම් පොත්වල සටහන් නොකෙරේ.")
    add("ගිණුම්කරණ සංකල්ප", "වත්කම් මිලදී ගත් අවස්ථාවේ ගෙවූ සැබෑ මිලට ගිණුම් පොත්වල සටහන් කිරීමේ සංකල්පය කුමක්ද?", "ඓතිහාසික පිරිවැය සංකල්පය", listOf("ප්‍රවේශම් සහගත සංකල්පය", "ගැළපුම් සංකල්පය", "අඛණ්ඩ පැවැත්මේ සංකල්පය"), "වර්තමාන වෙළඳපොළ මිල වෙනුවට මිලදී ගත් මූලික පිරිවැය පදනම් කරගනී.")
    add("ගිණුම්කරණ සංකල්ප", "අපේක්ෂිත පාඩු සඳහා කල්තියා ප්‍රතිපාදන වෙන්කළත් අපේක්ෂිත ලාභ කලින් ආදායම් ලෙස නොසැලකීමේ සංකල්පය කුමක්ද?", "ප්‍රවේශම් සහගත සංකල්පය", listOf("මුදල් මිනුම් සංකල්පය", "ව්‍යාපාරික ආයතන සංකල්පය", "ද්විත්ව සටහන් සංකල්පය"), "ප්‍රවේශම් සහගත සංකල්පය යටතේ වත්කම් හා ලාභය අධිතක්සේරු කිරීම වළක්වයි.")
    add("ගිණුම්කරණ සංකල්ප", "අවසන් තොගය තක්සේරු කළ යුත්තේ පිරිවැය හෝ ශුද්ධ උපලබ්ධි අගය යන දෙකෙන් කුමන අගයටද?", "පිරිවැය හෝ ශුද්ධ උපලබ්ධි අගයෙන් අඩු අගයට", listOf("වෙළඳපොළ විකුණුම් මිලට පමණක්", "පිරිවැය හෝ උපලබ්ධි අගයෙන් වැඩි අගයට", "ආරම්භක තොගයේ මුල් පිරිවැයට"), "LKAS 02 සහ ප්‍රවේශම් සහගත සංකල්පය අනුව අඩු අගය තෝරා ගනී.")
    add("ගිණුම්කරණ සංකල්ප", "යම් ගිණුම් කාලසීමාවක ආදායම්වලට එම ආදායම් ඉපැයීමට දැරූ වියදම් ගළපා ලාභය සෙවීම කුමන සංකල්පයද?", "ගැළපුම් සංකල්පය", listOf("මුදල් මිනුම් සංකල්පය", "ඓතිහාසික පිරිවැය සංකල්පය", "ඒකීයභාවයේ සංකල්පය"), "උපචිත සහ කල්තබා ගෙවූ ගැළපුම් සිදු කරන්නේ ගැළපුම් සංකල්පය අනුවය.")
    add("ගිණුම්කරණ සමීකරණය", "මුදලින් රු. 50,000 ක භාණ්ඩ තොගයක් මිලදී ගැනීමෙන් ගිණුම්කරණ සමීකරණයට සිදුවන බලපෑම කුමක්ද?", "එක් වත්කමක් වැඩිවී තවත් වත්කමක් අඩුවීම", listOf("වත්කම් වැඩිවී හිමිකම අඩුවීම", "වත්කම් වැඩිවී වගකීම් වැඩිවීම", "හිමිකම වැඩිවී වගකීම් අඩුවීම"), "තොග වත්කම වැඩි වී මුදල් වත්කම එම අගයෙන්ම අඩු වේ.")
    add("ගිණුම්කරණ සමීකරණය", "ණයට භාණ්ඩ තොගයක් මිලදී ගැනීම නිසා ගිණුම්කරණ සමීකරණයට සිදුවන බලපෑම කුමක්ද?", "වත්කම් සහ වගකීම් එක හා සමානව වැඩිවීම", listOf("වත්කම් වැඩිවී හිමිකම වැඩිවීම", "වත්කම් අඩුවී වගකීම් අඩුවීම", "එක් වත්කමක් වැඩිවී තවත් වත්කමක් අඩුවීම"), "තොග නම් වත්කමත්, ණයහිමි නම් වගකීමත් සමානව ඉහළ යයි.")
    add("ගිණුම්කරණ සමීකරණය", "වෙළඳ ණයහිමියෙකුට මුදලින් ගෙවීම නිසා ගිණුම්කරණ සමීකරණයට සිදුවන බලපෑම කුමක්ද?", "වත්කම් සහ වගකීම් එක හා සමානව අඩුවීම", listOf("වත්කම් වැඩිවී වගකීම් අඩුවීම", "වත්කම් අඩුවී හිමිකම අඩුවීම", "වගකීම් වැඩිවී හිමිකම අඩුවීම"), "මුදල් වත්කම අඩු වන අතර ණයහිමි වගකීමද අඩු වේ.")
    add("ගිණුම්කරණ සමීකරණය", "හිමිකරු විසින් පෞද්ගලික ප්‍රයෝජනයට ව්‍යාපාරයෙන් මුදල් ගැනීමෙන් ගිණුම්කරණ සමීකරණයට සිදුවන්නේ කුමක්ද?", "වත්කම් සහ හිමිකම එක හා සමානව අඩුවීම", listOf("වත්කම් වැඩිවී හිමිකම අඩුවීම", "වත්කම් අඩුවී වගකීම් වැඩිවීම", "වගකීම් අඩුවී හිමිකම වැඩිවීම"), "මුදල් වත්කම සහ අයිතිකරුගේ හිමිකම යන දෙකම අඩු වේ.")
    add("මූලික ලේඛන", "ණයට විකුණූ භාණ්ඩ පාරිභෝගිකයෙකු ආපසු එවූ විට ව්‍යාපාරය විසින් ඔහු වෙත යවන ප්‍රභව ලේඛනය කුමක්ද?", "ණය සටහන", listOf("හර සටහන", "විකුණුම් ඉන්වොයිසිය", "මුදල් කුවිතාන්සිය"), "ණයගැති ගිණුම බැර කළ බව දන්වා ණය සටහන නිකුත් කරයි.")
    add("මූලික ලේඛන", "ණයට ගත් භාණ්ඩ සැපයුම්කරු වෙත ආපසු යවන විට අප විසින් නිකුත් කරන ප්‍රභව ලේඛනය කුමක්ද?", "හර සටහන", listOf("ණය සටහන", "ගැනුම් ඉන්වොයිසිය", "ගෙවීමේ වවුචරය"), "ණයහිමියාගේ ගිණුම හර කළ බව දන්වා හර සටහන යවනු ලැබේ.")
    add("මූලික ලේඛන", "ව්‍යාපාරයෙන් මුදල් ගෙවීමක් අනුමත කර සටහන් කිරීමට භාවිත කරන අභ්‍යන්තර ප්‍රභව ලේඛනය කුමක්ද?", "ගෙවීමේ වවුචරය", listOf("මුදල් රිසිට්පත", "විකුණුම් ඉන්වොයිසිය", "ණය සටහන"), "සෑම මුදල් ගෙවීමක් සඳහාම අනුමත ගෙවීමේ වවුචරයක් පදනම් කරගනී.")
    add("මූල පොත්", "ව්‍යාපාරික භාවිතය සඳහා කාර්යාල පරිගණකයක් ණයට මිලදී ගැනීම මුලින්ම සටහන් කළ යුතු මූල පොත කුමක්ද?", "පොදු ජර්නලය", listOf("ගැනුම් ජර්නලය", "මුදල් පොත", "සුළු මුදල් පොත"), "නැවත විකිණීමේ අරමුණින් තොරව ස්ථාවර වත්කම් ණයට ගැනීම පොදු ජර්නලයේ සටහන් කෙරේ.")
    add("මූල පොත්", "නැවත විකිණීමේ අරමුණින් වෙළඳ භාණ්ඩ ණයට මිලදී ගැනීම සටහන් කරන මූල පොත කුමක්ද?", "ගැනුම් ජර්නලය", listOf("විකුණුම් ජර්නලය", "පොදු ජර්නලය", "මුදල් පොත"), "වෙළඳ තොග ණයට ගැනුම් පමණක් ගැනුම් ජර්නලයේ සටහන් වේ.")
    add("මූල පොත්", "මූල පොතක් මෙන්ම ප්‍රධාන ලෙජර් ගිණුමක් යන ද්විත්ව කාර්යයම ඉටු කරන ගිණුම් පොත කුමක්ද?", "මුදල් පොත", listOf("ගැනුම් ජර්නලය", "විකුණුම් ජර්නලය", "පොදු ජර්නලය"), "මුදල් පොත මුදල් ගනුදෙනු සටහන් කරන මූල පොත මෙන්ම මුදල් හා බැංකු ලෙජර් ගිණුම්ද වේ.")
    add("මුදල් පොත", "ත්‍රිත්ව තීරු මුදල් පොතේ ලැබීම් පැත්තේ සහ ගෙවීම් පැත්තේ පිළිවෙළින් අඩංගු වට්ටම් තීරු මොනවාද?", "දුන් වට්ටම් සහ ලත් වට්ටම්", listOf("ලත් වට්ටම් සහ දුන් වට්ටම්", "වෙළඳ වට්ටම් සහ මුදල් වට්ටම්", "මුදල් වට්ටම් සහ ප්‍රති වට්ටම්"), "මුදල් ලැබීමේදී දුන් වට්ටම් හර පැත්තේද, මුදල් ගෙවීමේදී ලත් වට්ටම් බැර පැත්තේද ලියයි.")
    add("මුදල් පොත", "අතැති මුදල් රු. 15,000 ක් බැංකු ගිණුමේ තැන්පත් කිරීම මුදල් පොතේ කුමන සටහනක් ලෙස හැඳින්වේද?", "ප්‍රති සටහනක්", listOf("ආරම්භක සටහනක්", "ගැළපුම් සටහනක්", "අවසාන සටහනක්"), "මුදල් පොතේ බැංකු තීරුව හර වී මුදල් තීරුව බැර වන බැවින් එය ප්‍රති සටහනකි.")
    add("මුදල් පොත", "මුදල් පොතේ වට්ටම් තීරුවල මාසික එකතුව සම්බන්ධයෙන් සිදුකරන නිවැරදි ක්‍රියාව කුමක්ද?", "ශේෂ නොකර අදාළ වට්ටම් ගිණුම්වලට පිටපත් කිරීම", listOf("මාසය අවසානයේ ශේෂ කර ඉදිරියට ගෙන යාම", "ලාභාලාභ ගිණුමට නොගෙන අත්හැර දැමීම", "බැංකු තීරුවේ ශේෂයට එකතු කිරීම"), "වට්ටම් තීරු ශේෂ නොකර එකතුව දුන් වට්ටම් හා ලත් වට්ටම් ගිණුම්වලට ගෙන යයි.")
    add("සුළු මුදල් පොත", "සුළු මුදල් අග්‍රිම ක්‍රමය යටතේ මාසය අවසානයේ සුළු මුදල් භාරකරුට ප්‍රතිපූරණය කරනු ලබන්නේ කුමන මුදලද?", "මාසය තුළ දැරූ මුළු සුළු වියදම් ප්‍රමාණය", listOf("සෑම මසකම මුල් අග්‍රිමය මෙන් දෙගුණයක්", "ඉතිරිව ඇති අතැති මුදල් ශේෂය පමණක්", "මාසයේ ප්‍රධාන විකුණුම් ආදායමෙන් කොටසක්"), "වියදම් කළ මුදලට සමාන මුදලක් ලබා දී අග්‍රිමය මුල් මට්ටමට පත් කෙරේ.")
    add("බැංකු සැසඳුම් ප්‍රකාශනය", "මුදල් පොතේ බැංකු තීරුවේ ශේෂය සහ බැංකු ප්‍රකාශනයේ ශේෂය අතර වෙනසක් ඇතිවීමට හේතුවක් නොවන්නේ කුමක්ද?", "සැපයුම්කරුවෙකුගෙන් ණයට භාණ්ඩ ගැනීම", listOf("ඉදිරිපත් නොකළ චෙක්පත් පැවතීම", "බැංකු ගාස්තු අය කර තිබීම", "ස්ථාවර නියෝග ගෙවීම් සිදුවීම"), "ණයට භාණ්ඩ ගැනීම බැංකු ගිණුමට සෘජුව බලපාන්නේ නැත.")
    add("බැංකු සැසඳුම් ප්‍රකාශනය", "මුදල් පොත සංශෝධනය කිරීමේදී මුදල් පොතේ බැංකු තීරුවේ හර පැත්තේ සටහන් කළ යුත්තේ කුමක්ද?", "බැංකුව විසින් ගිණුමට බැර කළ පොලිය", listOf("බැංකු ගාස්තු අය කිරීම", "අගෞරව වූ චෙක්පත්", "ස්ථාවර නියෝග ගෙවීම්"), "බැංකුවෙන් ලැබෙන පොලී හා සෘජු තැන්පතු බැංකු ශේෂය වැඩි කරන බැවින් මුදල් පොතේ හර කෙරේ.")
    add("බැංකු සැසඳුම් ප්‍රකාශනය", "තැන්පත් කළ චෙක්පතක් අගෞරව වී ආපසු ආ විට සංශෝධිත මුදල් පොතේ කළ යුත්තේ කුමක්ද?", "බැංකු තීරුවේ බැර පැත්තේ සටහන් කිරීම", listOf("බැංකු තීරුවේ හර පැත්තේ සටහන් කිරීම", "මුදල් තීරුවේ හර පැත්තේ සටහන් කිරීම", "බැංකු සැසඳුම් ප්‍රකාශනයෙන් පමණක් පෙන්වීම"), "අගෞරව වූ චෙක්පතක් නිසා බැංකු ශේෂය අඩු වන බැවින් මුදල් පොතේ බැර කෙරේ.")
    add("ශේෂ පිරික්සුම", "ශේෂ පිරික්සුමක් පිළියෙල කිරීමේදී සැමවිටම හර තීරුවේ ඇතුළත් වන ගිණුම් කාණ්ඩය කුමක්ද?", "වත්කම්, වියදම් සහ ගැනිලි ගිණුම්", listOf("වගකීම්, හිමිකම සහ ආදායම් ගිණුම්", "ලත් වට්ටම් සහ ලත් කුලී ගිණුම්", "බැංකු ණය සහ ණයහිමි ගිණුම්"), "වත්කම්, වියදම් හා හිමිකරුගේ ගැනිලි සැමවිටම හර ශේෂ පෙන්වයි.")
    add("ශේෂ පිරික්සුම", "මෝටර් රථයක් අලුත්වැඩියා කිරීමේ වියදම මෝටර් රථ ගිණුමට හර කිරීමෙන් සිදුවන්නේ කුමන දෝෂයද?", "මූලධර්ම දෝෂය", listOf("සම්පූර්ණ අතපසුවීමේ දෝෂය", "පරිපූරක දෝෂය", "ප්‍රතිවිරුද්ධ සටහන් දෝෂය"), "ආදායම් වියදමක් ප්‍රාග්ධන වත්කම් ගිණුමක ලිවීම මූලධර්ම දෝෂයකි.")
    add("ශේෂ පිරික්සුම", "සම්පූර්ණ අතපසුවීමේ දෝෂයක් නිසා ශේෂ පිරික්සුමට සිදුවන බලපෑම කුමක්ද?", "ශේෂ පිරික්සුම තුලනය වීමට බාධාවක් නොවේ", listOf("හර එකතුව බැර එකතුවට වඩා වැඩි වේ", "බැර එකතුව හර එකතුවට වඩා වැඩි වේ", "අත්හිටවූ ගිණුම හර ශේෂයක් පෙන්වයි"), "ගනුදෙනුවේ හර හා බැර යන දෙපැත්තම නොලියා අතපසු වී ඇති බැවින් ශේෂ පිරික්සුම සමතුලිත වේ.")
    add("ශේෂ පිරික්සුම", "එකම ගිණුමක සිදුවූ වරදක් තවත් ගිණුමක සිදුවූ සමාන වටිනාකමකින් යුත් වරදකින් කැපීයාම කුමක්ද?", "පරිපූරක දෝෂය", listOf("මූලධර්ම දෝෂය", "විකමිෂන් දෝෂය", "ප්‍රතිවිරුද්ධ සටහන් දෝෂය"), "ගණන් දෙකක සමාන වැරදි එකිනෙක මකාදමන විට පරිපූරක දෝෂයක් ඇතිවේ.")
    add("ශේෂ පිරික්සුම", "ශේෂ පිරික්සුම අසමතුලිත වූ විට වැරදි සොයන තුරු එම වෙනස තාවකාලිකව තබන ගිණුම කුමක්ද?", "අත්හිටවූ ගිණුම", listOf("පාලන ගිණුම", "ප්‍රාග්ධන ගිණුම", "ගැළපුම් ගිණුම"), "එක් පැත්තක පමණක් බලපාන දෝෂ නිවැරදි කරන තුරු වෙනස අත්හිටවූ ගිණුමේ තබයි.")
    add("අවසාන ගිණුම්", "වෙළඳ ව්‍යාපාරයක දළ ලාභය ගණනය කරනු ලබන මූල්‍ය ප්‍රකාශන කොටස කුමක්ද?", "වෙළඳ ගිණුම", listOf("ලාභාලාභ ගිණුම", "මූල්‍ය තත්ත්ව ප්‍රකාශනය", "මුදල් ප්‍රවාහ ප්‍රකාශනය"), "ශුද්ධ විකුණුම්වලින් විකුණුම් පිරිවැය අඩු කර වෙළඳ ගිණුමේ දළ ලාභය සොයයි.")
    add("අවසාන ගිණුම්", "නිශ්චිත දිනයකට ව්‍යාපාරයේ වත්කම්, වගකීම් සහ හිමිකම දැක්වෙන මූල්‍ය ප්‍රකාශනය කුමක්ද?", "මූල්‍ය තත්ත්ව ප්‍රකාශනය", listOf("ලාභ හෝ අලාභ ප්‍රකාශනය", "ශේෂ පිරික්සුම", "ලැබීම් හා ගෙවීම් ගිණුම"), "මූල්‍ය තත්ත්ව ප්‍රකාශනය යම් නිශ්චිත දිනයකට ව්‍යාපාරයේ මූල්‍ය තත්ත්වය පෙන්වයි.")
    add("අවසාන ගිණුම්", "ස්ථාවර වත්කම්වල භාවිතය හා කාලය ගතවීම නිසා සිදුවන ක්‍රමික අගය අඩුවීම ගිණුම්කරණයේදී හඳුන්වන්නේ කුමක්ද?", "ක්ෂයවීම", listOf("අවලංගු ණය", "වට්ටම්", "ප්‍රාග්ධනීකරණය"), "ස්ථාවර වත්කම් ක්ෂයවීම ලාභාලාභ ප්‍රකාශනයේ වියදමක් ලෙස සටහන් කෙරේ.")
    add("අවසාන ගිණුම්", "මූල්‍ය තත්ත්ව ප්‍රකාශනයේ ජංගම නොවන වත්කම්වලින් අඩුකර දක්වනු ලබන්නේ කුමක්ද?", "සමුච්චිත ක්ෂයවීම", listOf("වාර්ෂික ක්ෂයවීම පමණක්", "කලින් ගෙවූ වියදම්", "සැක සහිත ණය"), "මුල් පිරිවැයෙන් සමුච්චිත ක්ෂයවීම අඩුකර ශුද්ධ පොත් අගය පෙන්වයි.")
    add("අවසාන ගිණුම්", "වසර අවසානයේ ගෙවීමට ඉතිරිව ඇති වේතන මූල්‍ය තත්ත්ව ප්‍රකාශනයේ ඇතුළත් වන්නේ කුමන අංශය යටතේද?", "ජංගම වගකීම් යටතේ", listOf("ජංගම වත්කම් යටතේ", "ජංගම නොවන වගකීම් යටතේ", "හිමිකම යටතේ"), "වසරක් ඇතුළත ගෙවිය යුතු උපචිත වියදම් ජංගම වගකීමක් වේ.")
    add("අවසාන ගිණුම්", "ඉදිරි වර්ෂය වෙනුවෙන් කලින් ගෙවන ලද ගිනි රක්ෂණ වාරික මූල්‍ය තත්ත්ව ප්‍රකාශනයේ දැක්වෙන්නේ කෙසේද?", "ජංගම වත්කමක් ලෙස", listOf("ජංගම වගකීමක් ලෙස", "ජංගම නොවන වත්කමක් ලෙස", "හිමිකමට එකතු කිරීමක් ලෙස"), "කලින් ගෙවූ වියදම්වලින් අනාගත ප්‍රතිලාභ ලැබෙන බැවින් ජංගම වත්කමකි.")
    add("අවසාන ගිණුම්", "භෞතික පැවැත්මක් නොමැති නමුත් ව්‍යාපාරයට ආර්ථික වටිනාකමක් ඇති ජංගම නොවන වත්කමකට උදාහරණයක් කුමක්ද?", "කීර්තිනාමය", listOf("කාර්යාල ගොඩනැගිලි", "අවසන් තොගය", "බැංකු ශේෂය"), "කීර්තිනාමය, පේටන්ට් බලපත්‍ර සහ වෙළඳ ලකුණු අස්පර්ශනීය වත්කම් වේ.")
    add("අවසාන ගිණුම්", "වෙළඳ ලැබිය යුතු දෑ වලින් අයකරගත නොහැකි යැයි නිශ්චිතවම කපා හරින මුදල හඳුන්වන්නේ කුමක්ද?", "අවලංගු ණය", listOf("සැක සහිත ණය ප්‍රතිපාදන", "ලැබුණු වට්ටම්", "අත්තිකාරම් ගෙවීම්"), "බංකොලොත් ණයගැතියන්ගෙන් අය නොවන මුදල් අවලංගු ණය ලෙස කපා හරී.")
    add("ලාභ නොලබන සංවිධාන", "ක්‍රීඩා සමාජයක් වැනි ලාභ නොලබන සංවිධානයක ප්‍රාග්ධනය වෙනුවට භාවිත කරන පදය කුමක්ද?", "සමුච්චිත අරමුදල", listOf("කාරක ප්‍රාග්ධනය", "අත්හිටවූ අරමුදල", "වෙළඳ ලාභය"), "ලාභ නොලබන සංවිධානවල ආරම්භක වත්කම් හා වගකීම් වෙනස සමුච්චිත අරමුදල ලෙස හැඳින්වේ.")
    add("ලාභ නොලබන සංවිධාන", "ලාභ නොලබන සංවිධානයක ආදායම් වියදම් ගිණුමේ ආදායම වියදමට වඩා වැඩි වූ විට ලැබෙන ප්‍රතිඵලය කුමක්ද?", "අතිරික්තය", listOf("ශුද්ධ ලාභය", "හිඟය", "දළ ලාභය"), "ලාභ නොලබන ආයතනවල ආදායම වැඩිවීම අතිරික්තය ලෙසත් වියදම වැඩිවීම හිඟය ලෙසත් හඳුන්වයි.")
    add("ලාභ නොලබන සංවිධාන", "ක්‍රීඩා සමාජයක වසර තුළ මුදලින් සිදුවූ සියලු ලැබීම් හා ගෙවීම් සාරාංශ කෙරෙන ගිණුම කුමක්ද?", "ලැබීම් හා ගෙවීම් ගිණුම", listOf("ආදායම් හා වියදම් ගිණුම", "වෙළඳ ගිණුම", "නිෂ්පාදන ගිණුම"), "මුදල් පොතේ සාරාංශය ලැබීම් හා ගෙවීම් ගිණුම ලෙස පිළියෙල කෙරේ.")
    add("නිෂ්පාදන ගිණුම්", "නිෂ්පාදන ගිණුමක සෘජු ද්‍රව්‍ය, සෘජු ශ්‍රමය සහ වෙනත් සෘජු වියදම්වල එකතුව හඳුන්වන්නේ කුමක්ද?", "ප්‍රාථමික පිරිවැය", listOf("කර්මාන්තශාලා පොදුකාර්ය පිරිවැය", "සමස්ත නිෂ්පාදන පිරිවැය", "විකුණුම් පිරිවැය"), "නිෂ්පාදනයට සෘජුව හඳුනාගත හැකි පිරිවැය එකතුව ප්‍රාථමික පිරිවැයයි.")
    add("නිෂ්පාදන ගිණුම්", "කර්මාන්තශාලා ගොඩනැගිලි කුලිය සහ කර්මාන්තශාලා විදුලි ගාස්තු අයත් වන්නේ කුමන පිරිවැයටද?", "කර්මාන්තශාලා පොදුකාර්ය පිරිවැය", listOf("ප්‍රාථමික පිරිවැය", "පරිපාලන පොදුකාර්ය පිරිවැය", "බෙදාහැරීමේ පිරිවැය"), "නිෂ්පාදන ක්‍රියාවලියේ වක්‍ර කර්මාන්තශාලා වියදම් කර්මාන්තශාලා පොදුකාර්ය පිරිවැය වේ.")
    add("මූල්‍ය අනුපාත", "ජංගම වත්කම්වලින් අවසන් තොගය අඩු කර ජංගම වගකීම්වලින් බෙදීමෙන් ගණනය කරන අනුපාතය කුමක්ද?", "ක්ෂණික ද්‍රවශීලතා අනුපාතය", listOf("ජංගම අනුපාතය", "දළ ලාභ අනුපාතය", "තොග පිරිවැටුම් අනුපාතය"), "තොග ඉවත් කර කෙටිකාලීන ණය පියවීමේ ක්ෂණික හැකියාව ක්ෂණික අනුපාතයෙන් මැනේ.")
    add("මූල්‍ය අනුපාත", "ව්‍යාපාරයක කෙටිකාලීන ද්‍රවශීලතාවය සඳහා පිළිගත් සම්මත ජංගම අනුපාතය කුමක්ද?", "2 : 1", listOf("1 : 2", "5 : 1", "1 : 1"), "සෑම රුපියලක ජංගම වගකීමක් සඳහාම රුපියල් 2 ක ජංගම වත්කම් පැවතීම සම්මත මට්ටමයි.")
    add("වැටුප් පත්‍රිකා", "පෞද්ගලික අංශයේ සේවකයින් වෙනුවෙන් සේවායෝජකයා විසින් පමණක් මූලික වැටුපෙන් 3% ක් බැර කළ යුතු අරමුදල කුමක්ද?", "සේවා නියුක්තිකයන්ගේ භාර අරමුදල", listOf("සේවක අර්ථසාධක අරමුදල", "විශ්‍රාම වැටුප් අරමුදල", "රක්ෂණ භාර අරමුදල"), "සේවක වැටුපෙන් නොකපා සේවායෝජකයා පමණක් 3% ක් ගෙවන්නේ ETF සඳහාය.")
    add("වැටුප් පත්‍රිකා", "EPF හා ETF දායකත්ව ප්‍රතිශත ගණනය කිරීම සඳහා පදනම් කරගනු ලබන්නේ කුමන වැටුප් අගයද?", "මූලික වැටුප", listOf("දළ වැටුප", "ශුද්ධ වැටුප", "අතිකාල දීමනා එකතුව"), "නීතිමය දායකත්ව මුදල් ගණනය කරනු ලබන්නේ මූලික වැටුප මත පමණි.")

    return list
  }
}
