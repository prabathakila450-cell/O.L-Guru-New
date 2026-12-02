package com.example

import com.example.ExamQuestionHelper.QSpec

/**
 * Curated Agriculture Science (කෘෂි විද්‍යාව) Live Exam Hall Question Bank Coordinator.
 *
 * Combines 10 distinct G.C.E. O/L Agriculture Science syllabus domain banks
 * (each holding >= 180 strictly unique MCQs in natural pure Sinhala with balanced options):
 *  0. ශ්‍රී ලංකාවේ කෘෂිකර්මාන්තය හා කෘෂි දේශගුණික කලාප
 *  1. පාංශු විද්‍යාව, පාංශු ගුණ හා පස් සංරක්ෂණය
 *  2. බිම් සැකසීම, කෘෂි උපකරණ හා යන්ත්‍ර සූත්‍ර
 *  3. බීජ තාක්ෂණය, තවාන් කළමනාකරණය හා ශාක ප්‍රචාරණය
 *  4. ශාක පෝෂණය, කාබනික හා රසායනික පොහොර
 *  5. බෝග ජල සම්පාදනය, ජලාපවහනය හා වල් පැළෑටි පාලනය
 *  6. බෝග ආරක්ෂණය: පළිබෝධ, ශාක රෝග හා ඒකාබද්ධ පාලනය
 *  7. වී වගාව, අතිරේක ආහාර බෝග හා වැවිලි බෝග
 *  8. පශ්චාත් අස්වනු තාක්ෂණය, ආහාර සැකසීම හා ආරක්ෂිත වගාව
 *  9. සත්ත්ව පාලනය, මත්ස්‍ය වගාව හා කෘෂි ව්‍යාපාර කළමනාකරණය
 *
 * Within every 60-question paper (across all 30 papers per term, Terms 1..3, Grades 10 & 11):
 *  - Each paper covers all 10 Agriculture domains evenly (6 questions per domain) with zero
 *    consecutive identical topics.
 *  - Every question across all 30 papers in a term (1,800 questions) is strictly unique
 *    with zero synthetic templates or duplicate stems.
 */
internal object AgriLiveExamQuestionBank {

  private val domainTopics = listOf(
    "ශ්‍රී ලංකාවේ කෘෂිකර්මාන්තය හා කෘෂි දේශගුණික කලාප",
    "පාංශු විද්‍යාව, පාංශු ගුණ හා පස් සංරක්ෂණය",
    "බිම් සැකසීම, කෘෂි උපකරණ හා යන්ත්‍ර සූත්‍ර",
    "බීජ තාක්ෂණය, තවාන් කළමනාකරණය හා ශාක ප්‍රචාරණය",
    "ශාක පෝෂණය, කාබනික හා රසායනික පොහොර",
    "බෝග ජල සම්පාදනය, ජලාපවහනය හා වල් පැළෑටි පාලනය",
    "බෝග ආරක්ෂණය: පළිබෝධ, ශාක රෝග හා ඒකාබද්ධ පාලනය",
    "වී වගාව, අතිරේක ආහාර බෝග හා වැවිලි බෝග",
    "පශ්චාත් අස්වනු තාක්ෂණය, ආහාර සැකසීම හා ආරක්ෂිත වගාව",
    "සත්ත්ව පාලනය, මත්ස්‍ය වගාව හා කෘෂි ව්‍යාපාර කළමනාකරණය"
  )

  private val domains: List<List<QSpec>> by lazy {
    val rawDomains = listOf(
      AgriLiveExamDomain01.questions(),
      AgriLiveExamDomain02.questions(),
      AgriLiveExamDomain03.questions(),
      AgriLiveExamDomain04.questions(),
      AgriLiveExamDomain05.questions(),
      AgriLiveExamDomain06.questions(),
      AgriLiveExamDomain07.questions(),
      AgriLiveExamDomain08.questions(),
      AgriLiveExamDomain09.questions(),
      AgriLiveExamDomain10.questions()
    )

    val globalSeen = HashSet<String>(2400)
    rawDomains.mapIndexed { domainIdx, domainList ->
      val canonicalTopic = domainTopics[domainIdx]
      val cleaned = ArrayList<QSpec>(domainList.size)
      for (spec in domainList) {
        val cleanStem = ExamQuestionHelper.cleanStem(spec.questionText)
        val cleanCorrect = ExamQuestionHelper.normalizeOption(spec.correct)
        val distinctDistractors = spec.distractors
          .map { ExamQuestionHelper.normalizeOption(it) }
          .filter { it.isNotBlank() && it != cleanCorrect }
          .distinct()

        if (cleanStem.isBlank() || cleanCorrect.isBlank() || distinctDistractors.size < 3) {
          continue
        }
        val key = cleanStem.lowercase()
        if (globalSeen.add(key)) {
          cleaned.add(
            spec.copy(
              topic = canonicalTopic,
              questionText = cleanStem,
              correct = cleanCorrect,
              distractors = distinctDistractors.take(3)
            )
          )
        }
      }
      cleaned
    }
  }

  private val strideCandidates = intArrayOf(11, 13, 17, 19, 23, 29, 31, 37, 41, 43)

  private fun gcd(a: Int, b: Int): Int {
    var x = kotlin.math.abs(a)
    var y = kotlin.math.abs(b)
    while (y != 0) {
      val t = x % y
      x = y
      y = t
    }
    return if (x == 0) 1 else x
  }

  private fun coprimeStride(n: Int, selector: Int): Int {
    if (n <= 1) return 1
    var stride = strideCandidates[selector % strideCandidates.size]
    while (gcd(stride, n) != 1 || stride % n == 0) {
      stride++
    }
    return stride
  }

  internal fun domainSizes(): List<Int> = domains.map { it.size }

  internal fun domainTopic(idx: Int): String = domainTopics[idx.coerceIn(0, domainTopics.lastIndex)]

  fun getQuestion(grade: String, term: Int, paperIdx: Int, qNum: Int): MockExamQuestion {
    val gIdx = if (grade.contains("10")) 0 else 1
    val tIdx = term.coerceIn(1, 3) - 1
    val pIdx = paperIdx.coerceIn(1, 30) - 1
    val qIdx = qNum.coerceIn(1, 60) - 1

    // Visits 0..59 bijectively as qIdx runs 0..59 for any fixed (gIdx, tIdx, pIdx).
    val slot = (qIdx + pIdx * 7 + tIdx * 3 + gIdx * 5) % 60
    val domainIdx = slot % 10
    val subSlot = slot / 10 // 0..5
    val inTermDomainSlot = pIdx * 6 + subSlot // 0..179 strictly unique per (paper, qNum)

    val bucket = domains[domainIdx]
    val n = bucket.size
    val stride = coprimeStride(n, gIdx * 3 + tIdx + domainIdx)
    val offset = ((gIdx * 3 + tIdx) * 37 + domainIdx * 19) % n
    val idx = (offset + inTermDomainSlot * stride) % n

    val spec = bucket[idx]
    val cleanCorrect = ExamQuestionHelper.normalizeOption(spec.correct)
    val cleanDistractors = spec.distractors.map { ExamQuestionHelper.normalizeOption(it) }

    // Uniformly distributes exactly 15 questions into each of slots 0..3 for every 60-question paper
    val targetSlot = (qIdx * 11 + pIdx * 7 + tIdx * 3 + gIdx) % 4
    val rot = kotlin.math.abs(gIdx * 31 + tIdx * 17 + pIdx * 13 + qIdx * 5) % 3
    val rotatedD = listOf(
      cleanDistractors[rot % 3],
      cleanDistractors[(rot + 1) % 3],
      cleanDistractors[(rot + 2) % 3]
    )

    val options = ArrayList<String>(4)
    var dCursor = 0
    for (pos in 0..3) {
      if (pos == targetSlot) {
        options.add(cleanCorrect)
      } else {
        options.add(rotatedD[dCursor++])
      }
    }

    return MockExamQuestion(
      id = qNum,
      questionText = ExamQuestionHelper.cleanStem(spec.questionText),
      options = options,
      correctOption = targetSlot + 1,
      explanation = spec.explanation.ifBlank { "${spec.topic} ඒකකයට අදාළ නිවැරදි විෂය කරුණකි." },
      topicName = spec.topic.ifBlank { "කෘෂි විද්‍යාව" }
    )
  }
}
