package com.example

/**
 * Generates 12 completely distinct, grade-, subject-, and lesson-exact Structured questions (q = 1..12)
 * including headings, scenarios/descriptions, 4 sub-questions (i)-(iv), model answers, and marking rubrics.
 */
object StructuredLessonQuestionBuilder {

  private fun topicAt(spec: LessonSpec, idx: Int): String =
    spec.focusTopics.getOrElse(idx % spec.focusTopics.size) { spec.title }

  private fun factAt(spec: LessonSpec, idx: Int): String =
    spec.keyFacts.getOrElse(idx % spec.keyFacts.size) { spec.title }

  private fun marksForStructured(subjectKey: String): IntArray =
    if (subjectKey == LessonSpecRegistry.KEY_MATH) intArrayOf(2, 3, 2, 3) else intArrayOf(3, 4, 4, 4)

  private fun rubric(marks: Int, firstPart: String, secondPart: String, isEnglish: Boolean = false): List<String> {
    if (isEnglish) {
      return when (marks) {
        2 -> listOf("$firstPart (1 mark)", "$secondPart (1 mark)")
        3 -> listOf("$firstPart (2 marks)", "$secondPart (1 mark)")
        else -> listOf("$firstPart (2 marks)", "$secondPart (2 marks)")
      }
    }
    return when (marks) {
      2 -> listOf("$firstPart (ලකුණු 1)", "$secondPart (ලකුණු 1)")
      3 -> listOf("$firstPart (ලකුණු 2)", "$secondPart (ලකුණු 1)")
      else -> listOf("$firstPart (ලකුණු 2)", "$secondPart (ලකුණු 2)")
    }
  }

  fun buildTitleAndScenario(spec: LessonSpec, qIndex: Int): Pair<String, String> {
    val q = qIndex.coerceIn(1, 12)
    val t0 = topicAt(spec, 0)
    val t1 = topicAt(spec, 1)
    val t2 = topicAt(spec, 2)
    val t3 = topicAt(spec, 3)
    val f0 = factAt(spec, 0)
    val f1 = factAt(spec, 1)
    val g = spec.grade

    if (spec.subjectKey == LessonSpecRegistry.KEY_ENGLISH) {
      return when (q) {
        1 -> "${spec.title}: Core Principles of $t0" to "Grade $g English (Unit ${spec.setNumber} — ${spec.title}): Exploring $t0, foundational rules ($f0), and sentence usage."
        2 -> "${spec.title}: Grammar Rules for $t1" to "Grade $g English (Unit ${spec.setNumber}): Applying key rules of ${spec.title}, focusing on $t1 and $f1."
        3 -> "${spec.title}: Worked Transformation on $t2" to "Grade $g English (Unit ${spec.setNumber}): Step-by-step analysis and transformation based on $t2."
        4 -> "${spec.title}: Contrasting Usage ($t0 vs $t1)" to "Grade $g English (Unit ${spec.setNumber}): Distinguishing forms and meanings within ${spec.title}."
        5 -> "${spec.title}: Practical Communication in $t3" to "Grade $g English (Unit ${spec.setNumber}): Using $t3 effectively in authentic O/L contexts."
        6 -> "${spec.title}: Error Correction & Editing ($t1)" to "Grade $g English (Unit ${spec.setNumber}): Spotting and fixing common errors related to $t1."
        7 -> "${spec.title}: Contextual Components & Structures" to "Grade $g English (Unit ${spec.setNumber}): Identifying key language features across ${spec.title}."
        8 -> "${spec.title}: Sentence Mechanics & Accuracy" to "Grade $g English (Unit ${spec.setNumber}): Mastering structural accuracy and form in $t2."
        9 -> "${spec.title}: Applied Paragraph Task ($t3)" to "Grade $g English (Unit ${spec.setNumber}): Organizing ideas with coherence for $t3."
        10 -> "${spec.title}: Real-Life & Exam Application" to "Grade $g English (Unit ${spec.setNumber}): Connecting ${spec.title} to everyday and O/L exam tasks."
        11 -> "${spec.title}: Integrated Skills Synthesis" to "Grade $g English (Unit ${spec.setNumber}): Combining grammar, vocabulary, and expression in ${spec.title}."
        else -> "${spec.title}: Complete Grade $g Structured Check" to "Grade $g English (Unit ${spec.setNumber}): Comprehensive structured review of ${spec.title}."
      }
    }

    val subjectLabel = when (spec.subjectKey) {
      LessonSpecRegistry.KEY_SCIENCE -> "විද්‍යාව"
      LessonSpecRegistry.KEY_MATH -> "ගණිතය"
      LessonSpecRegistry.KEY_HISTORY -> "ඉතිහාසය"
      LessonSpecRegistry.KEY_ICT -> "ICT"
      LessonSpecRegistry.KEY_BUDDHISM -> "බුද්ධ ධර්මය"
      LessonSpecRegistry.KEY_SINHALA -> "සිංහල"
      LessonSpecRegistry.KEY_GEOGRAPHY -> "භූගෝල විද්‍යාව"
      LessonSpecRegistry.KEY_CIVICS -> "පුරවැසි අධ්‍යාපනය"
      else -> "ව්‍යාපාර හා ගිණුම්කරණය"
    }

    return when (q) {
      1 -> "${spec.title}: මූලික සංකල්ප සහ $t0" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}: ${spec.title}) — '$t0' හා සම්බන්ධ මූලික අර්ථ දැක්වීම් සහ ප්‍රධාන ලක්ෂණ ($f0) විමර්ශනය කිරීම."
      2 -> "${spec.title}: $t1 හි මූලධර්ම හා ක්‍රියාවලිය" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' ඒකකයේ '$t1' ක්‍රියාත්මක වන රීති සහ ප්‍රධාන කරුණු ($f1) විශ්ලේෂණය කිරීම."
      3 -> "${spec.title}: $t2 ආශ්‍රිත ප්‍රායෝගික ගැටලුව" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' පාඩමේ '$t2' යටතේ එන නිදර්ශන ගැටලුව පියවරෙන් පියවර විසඳීම."
      4 -> "${spec.title}: සංසන්දනාත්මක අධ්‍යයනය ($t0 හා $t1)" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' තුළ එන ප්‍රධාන ප්‍රභේද සහ සංකල්ප අතර වෙනස්කම් පැහැදිලි කිරීම."
      5 -> "${spec.title}: $t3 හි ප්‍රායෝගික යෙදවුම" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' පාඩමේ '$t3' එදිනෙදා ජීවිතයේදී හා විභාගයේදී යොදාගන්නා ආකාරය."
      6 -> "${spec.title}: පොදු දෝෂ නිවැරදි කිරීම ($t1)" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' පාඩමේදී සිසුන් අතින් සිදුවන ගැටලු සහ ඒවා නිවැරදි කරගන්නා ක්‍රම."
      7 -> "${spec.title}: ප්‍රධාන අංග හා වර්ගීකරණය ($t2)" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' ඒකකයේ සියලු ප්‍රධාන අංගයන් වර්ගීකරණය කර අර්ථ දැක්වීම."
      8 -> "${spec.title}: සම්මත නීති හා ක්‍රමවේදය ($t0)" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' හි නියමයන් සහ පියවර අනුපිළිවෙළින් විස්තර කිරීම."
      9 -> "${spec.title}: දත්ත සහ නිදර්ශන විශ්ලේෂණය ($t3)" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' පාඩමට අදාළ ප්‍රායෝගික නිදර්ශනයක් ඇසුරෙන් පිළිතුරු සැපයීම."
      10 -> "${spec.title}: සමාජීය හා ආර්ථික බලපෑම ($t2)" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' ඉගෙනීමෙන් ලැබෙන ප්‍රායෝගික වැදගත්කම හා බලපෑම් විමසීම."
      11 -> "${spec.title}: බහු-සංකල්ප සංයුක්ත ගැටලුව" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '$t0', '$t1' සහ '$t2' යන අනුමාතෘකා එකට සම්බන්ධ කරමින් පිළිතුරු ගොනු කිරීම."
      else -> "${spec.title}: $g ශ්‍රේණිය සම්පූර්ණ ව්‍යුහගත පුහුණුව" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' පාඩමේ සමස්ත අන්තර්ගතය ආවරණය වන O/L ව්‍යුහගත ප්‍රශ්නාවලිය."
    }
  }

  fun buildSubQuestions(spec: LessonSpec, qIndex: Int): List<StructuredSubQuestion> {
    val q = qIndex.coerceIn(1, 12)
    val m = marksForStructured(spec.subjectKey)
    if (spec.subjectKey == LessonSpecRegistry.KEY_ENGLISH) {
      return buildEnglishStructured(spec, q, m)
    }

    val t0 = topicAt(spec, 0)
    val t1 = topicAt(spec, 1)
    val t2 = topicAt(spec, 2)
    val t3 = topicAt(spec, 3)
    val f0 = factAt(spec, 0)
    val f1 = factAt(spec, 1)
    val f2 = factAt(spec, 2)
    val f3 = factAt(spec, 3)
    val g = spec.grade

    return when (q) {
      1 -> listOf(
        StructuredSubQuestion(
          "(i)",
          "$g ශ්‍රේණිය '${spec.title}' පාඩමට අනුව '$t0' යන්න නිවැරදිව අර්ථ දක්වන්න.",
          m[0],
          spec.overview,
          rubric(m[0], "$t0 පිළිබඳ නිවැරදි අර්ථ දැක්වීම", "'${spec.title}' මූලික සංකල්පය සඳහන් කිරීම")
        ),
        StructuredSubQuestion(
          "(ii)",
          "'${spec.title}' පාඩමේ ප්‍රධාන අංග ලෙස හඳුනාගන්නා '$f0' සහ '$f1' කෙටියෙන් පැහැදිලි කරන්න.",
          m[1],
          "1. $f0.\n2. $f1.",
          rubric(m[1], "$f0 පැහැදිලි කිරීම", "$f1 පැහැදිලි කිරීම")
        ),
        StructuredSubQuestion(
          "(iii)",
          "'$t0' හිදී අනුගමනය කරන ප්‍රධාන මූලධර්මය හෝ ක්‍රියාවලිය දක්වන්න.",
          m[2],
          spec.ruleOrProcess,
          rubric(m[2], "ප්‍රධාන මූලධර්මය නිවැරදිව දැක්වීම", "කරුණු පැහැදිලිව ගලපා ලිවීම")
        ),
        StructuredSubQuestion(
          "(iv)",
          "'${spec.title}' ආශ්‍රිත ප්‍රායෝගික යෙදවුමක් ලියන්න.",
          m[3],
          spec.application,
          rubric(m[3], "නිවැරදි ප්‍රායෝගික යෙදවුම", "පාඩමට අදාළ වැදගත්කම දැක්වීම")
        )
      )

      2 -> listOf(
        StructuredSubQuestion(
          "(i)",
          "'${spec.title}' ඒකකයේ '$t1' යටතේ එන ප්‍රධාන මූලධර්මය හෝ රීතිය ලියන්න.",
          m[0],
          spec.ruleOrProcess,
          rubric(m[0], "රීතිය / මූලධර්මය නිවැරදිව ලිවීම", "$t1 හි මූලික අංගය නම් කිරීම")
        ),
        StructuredSubQuestion(
          "(ii)",
          "මෙම පාඩමේ වැදගත් වන '$f2' සහ '$f3' පිළිබඳව කරුණු දක්වන්න.",
          m[1],
          "1. $f2.\n2. $f3.",
          rubric(m[1], "$f2 නිවැරදිව දැක්වීම", "$f3 නිවැරදිව දැක්වීම")
        ),
        StructuredSubQuestion(
          "(iii)",
          "'${spec.title}' සම්බන්ධව පහත සඳහන් ප්‍රභේද හෝ සංකල්ප දෙක සංසන්දනය කරන්න.",
          m[2],
          spec.comparison,
          rubric(m[2], "සංකල්ප දෙකෙහි ප්‍රධාන වෙනස", "පැහැදිලි සංසන්දනය")
        ),
        StructuredSubQuestion(
          "(iv)",
          "'$t1' අධ්‍යයනයේදී බහුලව සිදුවන දෝෂයක් හෝ ගැටලුවක් සහ එය මඟහරවා ගන්නා ආකාරය ලියන්න.",
          m[3],
          spec.pitfallAndFix,
          rubric(m[3], "ගැටලුව / දෝෂය හඳුනාගැනීම", "නිවැරදි විසඳුම දැක්වීම")
        )
      )

      3 -> listOf(
        StructuredSubQuestion(
          "(i)",
          "'${spec.title}' පාඩමේ '$t2' ආශ්‍රිතව මූලික පසුබිම කෙටියෙන් හඳුන්වා දෙන්න.",
          m[0],
          spec.overview,
          rubric(m[0], "නිවැරදි හැඳින්වීම", "$t2 හි මූලික පදනම")
        ),
        StructuredSubQuestion(
          "(ii)",
          "'${spec.title}' පිළිබඳ පහත නිදර්ශන ගැටලුව හෝ උදාහරණය පියවරෙන් පියවර විසඳා පෙන්වන්න.",
          m[1],
          spec.workedExample,
          rubric(m[1], "නිවැරදි පියවර හෝ ක්‍රමවේදය", "නිවැරදි අවසන් පිළිතුර / නිදර්ශනය")
        ),
        StructuredSubQuestion(
          "(iii)",
          "ඉහත පියවර සඳහා භාවිත කළ ප්‍රධාන නියමය හෝ න්‍යාය ලියන්න.",
          m[2],
          spec.ruleOrProcess,
          rubric(m[2], "අදාළ නියමය / සූත්‍රය", "තාර්කික පැහැදිලි කිරීම")
        ),
        StructuredSubQuestion(
          "(iv)",
          "මෙම ක්‍රියාවලියේදී නිරවද්‍යතාවය රැකගැනීමට සැලකිලිමත් විය යුතු කරුණක් ලියන්න.",
          m[3],
          spec.pitfallAndFix,
          rubric(m[3], "නිරවද්‍යතා කරුණ හඳුනාගැනීම", "නිවැරදි පාලන පියවර")
        )
      )

      4 -> listOf(
        StructuredSubQuestion(
          "(i)",
          "'${spec.title}' ($g ශ්‍රේණිය) ඒකකයේ ප්‍රධාන සංකල්ප දෙක වෙන් කර හඳුන්වන්න.",
          m[0],
          spec.comparison,
          rubric(m[0], "පළමු සංකල්පය හඳුනාගැනීම", "දෙවන සංකල්පය වෙන්කර දැක්වීම")
        ),
        StructuredSubQuestion(
          "(ii)",
          "මෙම පාඩමේ අඩංගු '$f0' සහ '$f2' යන කරුණු පැහැදිලි කරන්න.",
          m[1],
          "1. $f0.\n2. $f2.",
          rubric(m[1], "$f0 විස්තර කිරීම", "$f2 විස්තර කිරීම")
        ),
        StructuredSubQuestion(
          "(iii)",
          "'$t0' සහ '$t1' යන කොටස් ප්‍රායෝගිකව යොදාගන්නා ආකාරය දක්වන්න.",
          m[2],
          spec.application,
          rubric(m[2], "ප්‍රායෝගික භාවිතය", "පාඩමට අදාළ උදාහරණය")
        ),
        StructuredSubQuestion(
          "(iv)",
          "මෙම සංසන්දනය තහවුරු කිරීම සඳහා පාඩමෙන් නිදසුනක් ඉදිරිපත් කරන්න.",
          m[3],
          spec.workedExample,
          rubric(m[3], "නිවැරදි නිදසුන දැක්වීම", "තර්කානුකූලව පැහැදිලි කිරීම")
        )
      )

      5 -> listOf(
        StructuredSubQuestion(
          "(i)",
          "'${spec.title}' ඒකකයේ '$t3' යනු කුමක්දැයි පැහැදිලි කරන්න.",
          m[0],
          "${spec.overview} (විශේෂ අවධානය: $t3)",
          rubric(m[0], "$t3 හඳුන්වා දීම", "මූලික අර්ථය දැක්වීම")
        ),
        StructuredSubQuestion(
          "(ii)",
          "'$t3' සැබෑ ලෝකයේ හෝ එදිනෙදා කටයුතුවලදී යොදාගන්නා ආකාරය විස්තර කරන්න.",
          m[1],
          spec.application,
          rubric(m[1], "ප්‍රායෝගික අවස්ථාව නම් කිරීම", "කාර්යභාරය පැහැදිලි කිරීම")
        ),
        StructuredSubQuestion(
          "(iii)",
          "'${spec.title}' පාඩමේ එන '$f1' සහ '$f3' හි වැදගත්කම දක්වන්න.",
          m[2],
          "1. $f1.\n2. $f3.",
          rubric(m[2], "$f1 වැදගත්කම", "$f3 වැදගත්කම")
        ),
        StructuredSubQuestion(
          "(iv)",
          "මෙම යෙදවුමේදී ඇතිවන අභියෝගයක් හා ඊට විසඳුමක් ලියන්න.",
          m[3],
          spec.pitfallAndFix,
          rubric(m[3], "අභියෝගය හඳුනාගැනීම", "ප්‍රායෝගික විසඳුම")
        )
      )

      6 -> listOf(
        StructuredSubQuestion(
          "(i)",
          "'${spec.title}' ($g ශ්‍රේණිය) හි '$t1' අධ්‍යයනයේදී මතු වන ප්‍රධාන ගැටලුව හෝ දෝෂය කුමක්ද?",
          m[0],
          spec.pitfallAndFix,
          rubric(m[0], "පොදු දෝෂය / ගැටලුව ලිවීම", "එය නිවැරදි කරන ආකාරය")
        ),
        StructuredSubQuestion(
          "(ii)",
          "එම ගැටලුව නිවැරදි කරගැනීම සඳහා අනුගමනය කළ යුතු නිවැරදි නීතිය හෝ ක්‍රමවේදය ලියන්න.",
          m[1],
          spec.ruleOrProcess,
          rubric(m[1], "නිවැරදි නීතිය / ක්‍රමවේදය", "පියවර අනුපිළිවෙළ")
        ),
        StructuredSubQuestion(
          "(iii)",
          "නිවැරදි ක්‍රමය යොදාගනිමින් පාඩමට අදාළ උදාහරණය පැහැදිලි කරන්න.",
          m[2],
          spec.workedExample,
          rubric(m[2], "උදාහරණය නිවැරදිව විසඳීම", "පැහැදිලි පිළිතුර")
        ),
        StructuredSubQuestion(
          "(iv)",
          "'${spec.title}' තුළ සංකල්ප පටලවා නොගැනීමට පහත වෙනස දක්වන්න.",
          m[3],
          spec.comparison,
          rubric(m[3], "ප්‍රධාන වෙනස නිවැරදිව දැක්වීම", "උදාහරණ සහිතව පැහැදිලි කිරීම")
        )
      )

      7 -> listOf(
        StructuredSubQuestion(
          "(i)",
          "'${spec.title}' පාඩමේ මූලික සාරාංශය සහ '$t2' හි කාර්යභාරය ලියන්න.",
          m[0],
          spec.overview,
          rubric(m[0], "මූලික සාරාංශය", "$t2 හි අරමුණ")
        ),
        StructuredSubQuestion(
          "(ii)",
          "මෙම පාඩමේ ප්‍රධාන සංරචක 4 නම් කර එක් එක් කරුණ කෙටියෙන් දක්වන්න.",
          m[1],
          "1. $f0\n2. $f1\n3. $f2\n4. $f3",
          rubric(m[1], "සංරචක 4 නිවැරදිව නම් කිරීම", "කෙටි විස්තර ලිවීම")
        ),
        StructuredSubQuestion(
          "(iii)",
          "ඒවා අතර සම්බන්ධතාවය පෙන්වන මූලික නියමය හෝ ක්‍රියාදාමය ලියන්න.",
          m[2],
          spec.ruleOrProcess,
          rubric(m[2], "නියමය / ක්‍රියාදාමය ලිවීම", "සම්බන්ධතාව පෙන්වීම")
        ),
        StructuredSubQuestion(
          "(iv)",
          "මෙම වර්ගීකරණය ප්‍රායෝගික කටයුතුවලට වැදගත් වන අයුරු ලියන්න.",
          m[3],
          spec.application,
          rubric(m[3], "ප්‍රායෝගික වැදගත්කම", "උදාහරණයක් සඳහන් කිරීම")
        )
      )

      8 -> listOf(
        StructuredSubQuestion(
          "(i)",
          "'${spec.title}' ($g ශ්‍රේණිය) හි ප්‍රධාන නියමය හෝ ක්‍රියාදාමය සඳහන් කරන්න.",
          m[0],
          spec.ruleOrProcess,
          rubric(m[0], "මූලික නියමය / රීතිය", "ප්‍රධාන කොන්දේසිය")
        ),
        StructuredSubQuestion(
          "(ii)",
          "එම නියමය ප්‍රායෝගික නිදසුනක් මඟින් තහවුරු කර පෙන්වන්න.",
          m[1],
          spec.workedExample,
          rubric(m[1], "නිදසුන නිවැරදිව ඉදිරිපත් කිරීම", "නියමය හා ගැලපීම")
        ),
        StructuredSubQuestion(
          "(iii)",
          "'$f0' සහ '$f2' මෙම නියමයට සම්බන්ධ වන ආකාරය ලියන්න.",
          m[2],
          "1. $f0.\n2. $f2.",
          rubric(m[2], "$f0 සම්බන්ධය", "$f2 සම්බන්ධය")
        ),
        StructuredSubQuestion(
          "(iv)",
          "මෙම නියමය වැරදි ලෙස යෙදීමෙන් සිදුවිය හැකි දෝෂය පැහැදිලි කරන්න.",
          m[3],
          spec.pitfallAndFix,
          rubric(m[3], "දෝෂය පැහැදිලි කිරීම", "වළක්වා ගැනීමේ ක්‍රමය")
        )
      )

      9 -> listOf(
        StructuredSubQuestion(
          "(i)",
          "'${spec.title}' පාඩමේ '$t3' යටතේ හඳුනාගන්නා ප්‍රධාන කරුණු දෙකක් ලියන්න.",
          m[0],
          "1. $f1\n2. $f3",
          rubric(m[0], "පළමු කරුණ ($f1)", "දෙවන කරුණ ($f3)")
        ),
        StructuredSubQuestion(
          "(ii)",
          "පහත දී ඇති පාඩමට අදාළ ගැටලුව / නිදසුන විශ්ලේෂණය කර පිළිතුරු ලියන්න.",
          m[1],
          spec.workedExample,
          rubric(m[1], "නිවැරදි විශ්ලේෂණ පියවර", "නිරවද්‍ය අවසන් ප්‍රතිඵලය")
        ),
        StructuredSubQuestion(
          "(iii)",
          "'${spec.title}' තුළ සිදුවන ප්‍රධාන සංසන්දනය හෝ වෙනස්කම් දක්වන්න.",
          m[2],
          spec.comparison,
          rubric(m[2], "ප්‍රධාන වෙනස්කම් දැක්වීම", "නිවැරදිව පෙළගැස්වීම")
        ),
        StructuredSubQuestion(
          "(iv)",
          "ලැබුණු ප්‍රතිඵලය සැබෑ ජීවිතයේදී භාවිත කළ හැකි ආකාරය ලියන්න.",
          m[3],
          spec.application,
          rubric(m[3], "ප්‍රායෝගික භාවිතය", "නිගමනය දැක්වීම")
        )
      )

      10 -> listOf(
        StructuredSubQuestion(
          "(i)",
          "'${spec.title}' ඒකකය ($g ශ්‍රේණිය) සමාජයට හෝ පරිසරයට වැදගත් වන ප්‍රධාන හේතුව ලියන්න.",
          m[0],
          spec.overview,
          rubric(m[0], "ප්‍රධාන අරමුණ / හේතුව", "පාඩමේ හරය දැක්වීම")
        ),
        StructuredSubQuestion(
          "(ii)",
          "'$t2' හි ප්‍රායෝගික බලපෑම සහ වැදගත්කම කරුණු සහිතව විස්තර කරන්න.",
          m[1],
          spec.application,
          rubric(m[1], "බලපෑම නිවැරදිව විස්තර කිරීම", "උදාහරණ සහිතව පැහැදිලි කිරීම")
        ),
        StructuredSubQuestion(
          "(iii)",
          "මෙම ක්ෂේත්‍රයේ මතුවන ප්‍රධාන ගැටලුවක් හා එය පාලනය කරන ආකාරය දක්වන්න.",
          m[2],
          spec.pitfallAndFix,
          rubric(m[2], "ගැටලුව හඳුනාගැනීම", "පාලන / විසඳුම් පියවර")
        ),
        StructuredSubQuestion(
          "(iv)",
          "මීට අදාළ ප්‍රධාන සාධක දෙක වන '$f0' සහ '$f1' ගැන කෙටියෙන් ලියන්න.",
          m[3],
          "1. $f0.\n2. $f1.",
          rubric(m[3], "$f0 පැහැදිලි කිරීම", "$f1 පැහැදිලි කිරීම")
        )
      )

      11 -> listOf(
        StructuredSubQuestion(
          "(i)",
          "'${spec.title}' හි '$t0' සහ '$t1' අතර සම්බන්ධතාවය කෙටියෙන් දක්වන්න.",
          m[0],
          "${spec.overview} ${spec.comparison}",
          rubric(m[0], "$t0 හා $t1 හඳුනාගැනීම", "සම්බන්ධතාවය දැක්වීම")
        ),
        StructuredSubQuestion(
          "(ii)",
          "'$t2' යටතේ එන ක්‍රියාපටිපාටිය හෝ මූලධර්මය සවිස්තරව ලියන්න.",
          m[1],
          spec.ruleOrProcess,
          rubric(m[1], "ක්‍රියාපටිපාටිය / මූලධර්මය", "අදාළ තාක්ෂණික කරුණු")
        ),
        StructuredSubQuestion(
          "(iii)",
          "පහත උදාහරණය / සාක්ෂිය ඇසුරෙන් එම සම්බන්ධතාවය පෙන්වා දෙන්න.",
          m[2],
          spec.workedExample,
          rubric(m[2], "උදාහරණය නිවැරදිව යෙදීම", "තර්කය තහවුරු කිරීම")
        ),
        StructuredSubQuestion(
          "(iv)",
          "මෙම පාඩමේ ප්‍රධාන කරුණු '$f2' සහ '$f3' ඇසුරෙන් අවසන් නිගමනය ලියන්න.",
          m[3],
          "1. $f2.\n2. $f3.\n${spec.application}",
          rubric(m[3], "$f2 හා $f3 සඳහන් කිරීම", "ප්‍රායෝගික නිගමනය")
        )
      )

      else -> listOf(
        StructuredSubQuestion(
          "(i)",
          "$g ශ්‍රේණිය '${spec.title}' පාඩමේ මූලික සංකල්පය සහ එහි ප්‍රධාන අංග 2ක් ලියන්න.",
          m[0],
          "${spec.overview}\n• $f0\n• $f1",
          rubric(m[0], "මූලික සංකල්පය නිවැරදිව ලිවීම", "ප්‍රධාන අංග 2 නම් කිරීම")
        ),
        StructuredSubQuestion(
          "(ii)",
          "මෙම ඒකකයේ ප්‍රධාන රීතිය හෝ ක්‍රියාවලිය සහ සංසන්දනය පැහැදිලි කරන්න.",
          m[1],
          "${spec.ruleOrProcess}\n${spec.comparison}",
          rubric(m[1], "රීතිය / ක්‍රියාවලිය ලිවීම", "සංසන්දනය නිවැරදිව දැක්වීම")
        ),
        StructuredSubQuestion(
          "(iii)",
          "'${spec.title}' ආශ්‍රිත විභාග මට්ටමේ නිදසුනක් විසඳා හෝ විග්‍රහ කර පෙන්වන්න.",
          m[2],
          spec.workedExample,
          rubric(m[2], "නිවැරදි පියවර අනුගමනය", "නිවැරදි පිළිතුර ලබාදීම")
        ),
        StructuredSubQuestion(
          "(iv)",
          "මෙම පාඩමේ ප්‍රායෝගික වැදගත්කම සහ දෝෂ වළක්වා ගැනීමේ ක්‍රමයක් ලියන්න.",
          m[3],
          "${spec.application}\n• ${spec.pitfallAndFix}",
          rubric(m[3], "ප්‍රායෝගික වැදගත්කම", "දෝෂ පාලන පියවර")
        )
      )
    }
  }

  private fun buildEnglishStructured(spec: LessonSpec, q: Int, m: IntArray): List<StructuredSubQuestion> {
    val t0 = topicAt(spec, 0)
    val t1 = topicAt(spec, 1)
    val t2 = topicAt(spec, 2)
    val t3 = topicAt(spec, 3)
    val f0 = factAt(spec, 0)
    val f1 = factAt(spec, 1)
    val f2 = factAt(spec, 2)
    val f3 = factAt(spec, 3)
    val g = spec.grade

    return when (q) {
      1 -> listOf(
        StructuredSubQuestion("(i)", "Briefly explain '$t0' as taught in Grade $g '${spec.title}'.", m[0], spec.overview, rubric(m[0], "Clear explanation of $t0", "Relevant Grade $g rule included", true)),
        StructuredSubQuestion("(ii)", "Explain two core elements from this unit: '$f0' and '$f1'.", m[1], "1. $f0.\n2. $f1.", rubric(m[1], "Accurate point for $f0", "Accurate point for $f1", true)),
        StructuredSubQuestion("(iii)", "State the essential grammar/writing rule governing '${spec.title}'.", m[2], spec.ruleOrProcess, rubric(m[2], "Correct rule stated", "Accurate structural focus", true)),
        StructuredSubQuestion("(iv)", "Give a practical context where '${spec.title}' is applied effectively.", m[3], spec.application, rubric(m[3], "Valid real-world context", "Clear link to ${spec.title}", true))
      )
      2 -> listOf(
        StructuredSubQuestion("(i)", "Identify the main principle for '$t1' in Grade $g '${spec.title}'.", m[0], spec.ruleOrProcess, rubric(m[0], "Principle of $t1 identified", "Grade $g accuracy in ${spec.title}", true)),
        StructuredSubQuestion("(ii)", "Write short notes with examples on '$f2' and '$f3'.", m[1], "1. $f2.\n2. $f3.", rubric(m[1], "Explanation of $f2", "Explanation of $f3", true)),
        StructuredSubQuestion("(iii)", "Compare the two contrasting features studied under '${spec.title}'.", m[2], spec.comparison, rubric(m[2], "Key difference in ${spec.title}", "Accurate contrast", true)),
        StructuredSubQuestion("(iv)", "Point out one common mistake students make in '$t1' and how to fix it.", m[3], spec.pitfallAndFix, rubric(m[3], "Mistake in $t1 identified", "Correct fix provided", true))
      )
      3 -> listOf(
        StructuredSubQuestion("(i)", "Summarize the purpose of '$t2' in Grade $g '${spec.title}'.", m[0], spec.overview, rubric(m[0], "Accurate purpose summary", "Clear focus on $t2", true)),
        StructuredSubQuestion("(ii)", "Complete and explain the following worked task on '${spec.title}'.", m[1], spec.workedExample, rubric(m[1], "Correct transformation in ${spec.title}", "Accurate mechanics", true)),
        StructuredSubQuestion("(iii)", "Which key rule supports the worked answer above in '${spec.title}'?", m[2], spec.ruleOrProcess, rubric(m[2], "Rule for $t2 cited", "Linked to worked example", true)),
        StructuredSubQuestion("(iv)", "What should you double-check before finalizing an answer in '$t2'?", m[3], spec.pitfallAndFix, rubric(m[3], "Checking strategy for $t2", "Error prevention explained", true))
      )
      4 -> listOf(
        StructuredSubQuestion("(i)", "Distinguish between the two main forms or functions in '${spec.title}'.", m[0], spec.comparison, rubric(m[0], "First form in ${spec.title} defined", "Second form contrasted", true)),
        StructuredSubQuestion("(ii)", "Illustrate how '$f0' and '$f2' operate within English sentences.", m[1], "1. $f0.\n2. $f2.", rubric(m[1], "Example/explanation of $f0", "Example/explanation of $f2", true)),
        StructuredSubQuestion("(iii)", "Demonstrate how '$t0' and '$t1' improve communication.", m[2], spec.application, rubric(m[2], "Communication benefit of $t0", "Practical usage of $t1", true)),
        StructuredSubQuestion("(iv)", "Provide an authentic Grade $g worked sample from '${spec.title}'.", m[3], spec.workedExample, rubric(m[3], "Sample for Grade $g '${spec.title}'", "Correct grammar & punctuation", true))
      )
      5 -> listOf(
        StructuredSubQuestion("(i)", "Define the role of '$t3' in '${spec.title}'.", m[0], "${spec.overview} (Focus: $t3)", rubric(m[0], "Clear definition of $t3", "Relevant link to ${spec.title}", true)),
        StructuredSubQuestion("(ii)", "Describe how '$t3' is used in authentic academic or everyday tasks.", m[1], spec.application, rubric(m[1], "Authentic use of $t3", "Detailed explanation", true)),
        StructuredSubQuestion("(iii)", "Highlight the importance of '$f1' and '$f3' in achieving accuracy.", m[2], "1. $f1.\n2. $f3.", rubric(m[2], "Role of $f1", "Role of $f3", true)),
        StructuredSubQuestion("(iv)", "Explain one typical difficulty with '$t3' and suggest a solution.", m[3], spec.pitfallAndFix, rubric(m[3], "Difficulty with $t3 stated", "Effective solution", true))
      )
      6 -> listOf(
        StructuredSubQuestion("(i)", "Identify a frequent error learners make in '$t1' under '${spec.title}'.", m[0], spec.pitfallAndFix, rubric(m[0], "Error in $t1 identified", "Correction noted", true)),
        StructuredSubQuestion("(ii)", "State the exact rule needed to edit and correct such errors in '${spec.title}'.", m[1], spec.ruleOrProcess, rubric(m[1], "Exact rule for ${spec.title}", "Logical explanation", true)),
        StructuredSubQuestion("(iii)", "Apply the correction rule to the worked example of '${spec.title}'.", m[2], spec.workedExample, rubric(m[2], "Edited version for ${spec.title}", "Proper justification", true)),
        StructuredSubQuestion("(iv)", "Contrast correct usage against the incorrect form within '${spec.title}'.", m[3], spec.comparison, rubric(m[3], "Contrast in ${spec.title}", "Accurate terminology", true))
      )
      7 -> listOf(
        StructuredSubQuestion("(i)", "Outline the main concept of '$t2' in '${spec.title}'.", m[0], spec.overview, rubric(m[0], "Concept of $t2 outlined", "Grade $g accuracy", true)),
        StructuredSubQuestion("(ii)", "List and briefly explain the four key components of '${spec.title}'.", m[1], "1. $f0\n2. $f1\n3. $f2\n4. $f3", rubric(m[1], "Components ($f0, $f1) listed", "Components ($f2, $f3) explained", true)),
        StructuredSubQuestion("(iii)", "Explain the structural rule connecting these components in '${spec.title}'.", m[2], spec.ruleOrProcess, rubric(m[2], "Rule for ${spec.title} explained", "Coherent wording", true)),
        StructuredSubQuestion("(iv)", "Why is mastering these components useful for O/L writing or reading?", m[3], spec.application, rubric(m[3], "O/L relevance of ${spec.title}", "Clear practical benefit", true))
      )
      8 -> listOf(
        StructuredSubQuestion("(i)", "State the key rule or structure for '$t0' in '${spec.title}'.", m[0], spec.ruleOrProcess, rubric(m[0], "Accurate rule for $t0", "Complete structure", true)),
        StructuredSubQuestion("(ii)", "Show how this rule works using a concrete example from '${spec.title}'.", m[1], spec.workedExample, rubric(m[1], "Valid example for ${spec.title}", "Correct application of rule", true)),
        StructuredSubQuestion("(iii)", "How do '$f0' and '$f2' relate to this rule?", m[2], "1. $f0.\n2. $f2.", rubric(m[2], "Link to $f0", "Link to $f2", true)),
        StructuredSubQuestion("(iv)", "State one caution to keep in mind when applying '$t0'.", m[3], spec.pitfallAndFix, rubric(m[3], "Caution for $t0 stated", "Practical fix", true))
      )
      9 -> listOf(
        StructuredSubQuestion("(i)", "Note two important features of '$t3' from '${spec.title}'.", m[0], "1. $f1\n2. $f3", rubric(m[0], "First feature ($f1)", "Second feature ($f3)", true)),
        StructuredSubQuestion("(ii)", "Analyze the following practical Grade $g example for '${spec.title}'.", m[1], spec.workedExample, rubric(m[1], "Analysis for Grade $g '${spec.title}'", "Accurate output", true)),
        StructuredSubQuestion("(iii)", "State the key distinction taught in '${spec.title}'.", m[2], spec.comparison, rubric(m[2], "Distinction in ${spec.title} stated", "Accurate wording", true)),
        StructuredSubQuestion("(iv)", "Give an everyday situation where '$t3' is essential.", m[3], spec.application, rubric(m[3], "Realistic use of $t3", "Clear justification", true))
      )
      10 -> listOf(
        StructuredSubQuestion("(i)", "Why is '${spec.title}' an important unit in Grade $g English?", m[0], spec.overview, rubric(m[0], "Relevance of Grade $g '${spec.title}'", "Clear summary", true)),
        StructuredSubQuestion("(ii)", "Explain the real-world communication value of '$t2'.", m[1], spec.application, rubric(m[1], "Communication value of $t2", "Concrete illustration", true)),
        StructuredSubQuestion("(iii)", "Identify a common challenge in '${spec.title}' and its remedy.", m[2], spec.pitfallAndFix, rubric(m[2], "Challenge in ${spec.title} identified", "Remedy explained", true)),
        StructuredSubQuestion("(iv)", "Briefly explain how '$f0' and '$f1' support accurate English.", m[3], "1. $f0.\n2. $f1.", rubric(m[3], "Support from $f0", "Support from $f1", true))
      )
      11 -> listOf(
        StructuredSubQuestion("(i)", "Explain how '$t0' and '$t1' work together in '${spec.title}'.", m[0], "${spec.overview} ${spec.comparison}", rubric(m[0], "$t0 & $t1 explained", "Clear connection", true)),
        StructuredSubQuestion("(ii)", "Detail the rule or sequence used in '$t2' under '${spec.title}'.", m[1], spec.ruleOrProcess, rubric(m[1], "Sequence for $t2 detailed", "Accurate language terms", true)),
        StructuredSubQuestion("(iii)", "Demonstrate this combined understanding through the '${spec.title}' example.", m[2], spec.workedExample, rubric(m[2], "Demonstration for ${spec.title}", "Accurate English mechanics", true)),
        StructuredSubQuestion("(iv)", "Summarize how '$f2', '$f3', and practical application fit together.", m[3], "1. $f2.\n2. $f3.\n${spec.application}", rubric(m[3], "Key points $f2 & $f3", "Practical synthesis", true))
      )
      else -> listOf(
        StructuredSubQuestion("(i)", "Summarize the core focus of Grade $g '${spec.title}' and list two key features.", m[0], "${spec.overview}\n• $f0\n• $f1", rubric(m[0], "Core summary of Grade $g '${spec.title}'", "Two features ($f0, $f1)", true)),
        StructuredSubQuestion("(ii)", "Explain the central rule and key contrast covered in '${spec.title}'.", m[1], "${spec.ruleOrProcess}\n${spec.comparison}", rubric(m[1], "Central rule for ${spec.title}", "Key contrast", true)),
        StructuredSubQuestion("(iii)", "Present and explain a complete Grade $g worked sample for '${spec.title}'.", m[2], spec.workedExample, rubric(m[2], "Sample for Grade $g '${spec.title}'", "Clear explanation", true)),
        StructuredSubQuestion("(iv)", "State the practical value of '${spec.title}' and one error to avoid.", m[3], "${spec.application}\n• ${spec.pitfallAndFix}", rubric(m[3], "Practical value of ${spec.title}", "Error avoidance tip", true))
      )
    }
  }
}
