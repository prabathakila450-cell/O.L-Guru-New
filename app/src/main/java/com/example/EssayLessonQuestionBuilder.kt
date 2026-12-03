package com.example

/**
 * Generates 8 completely distinct, grade-, subject-, and lesson-exact Essay questions (q = 13..20)
 * including headings, scenarios/descriptions, 3 essay parts (A)-(C), model answers, and marking rubrics.
 */
object EssayLessonQuestionBuilder {

  private fun topicAt(spec: LessonSpec, idx: Int): String =
    spec.focusTopics.getOrElse(idx % spec.focusTopics.size) { spec.title }

  private fun factAt(spec: LessonSpec, idx: Int): String =
    spec.keyFacts.getOrElse(idx % spec.keyFacts.size) { spec.title }

  private fun marksForEssay(subjectKey: String): IntArray =
    when (subjectKey) {
      LessonSpecRegistry.KEY_MATH,
      LessonSpecRegistry.KEY_ICT,
      LessonSpecRegistry.KEY_ENGLISH -> intArrayOf(6, 5, 4) // sum = 15
      else -> intArrayOf(8, 7, 5) // sum = 20
    }

  private fun essayRubric(marks: Int, p1: String, p2: String, p3: String, isEnglish: Boolean = false): List<String> {
    if (isEnglish) {
      return when (marks) {
        4 -> listOf("$p1 (2 marks)", "$p2 (2 marks)")
        5 -> listOf("$p1 (2 marks)", "$p2 (2 marks)", "$p3 (1 mark)")
        6 -> listOf("$p1 (2 marks)", "$p2 (2 marks)", "$p3 (2 marks)")
        7 -> listOf("$p1 (3 marks)", "$p2 (2 marks)", "$p3 (2 marks)")
        else -> listOf("$p1 (3 marks)", "$p2 (3 marks)", "$p3 (2 marks)")
      }
    }
    return when (marks) {
      4 -> listOf("$p1 (ලකුණු 2)", "$p2 (ලකුණු 2)")
      5 -> listOf("$p1 (ලකුණු 2)", "$p2 (ලකුණු 2)", "$p3 (ලකුණු 1)")
      6 -> listOf("$p1 (ලකුණු 2)", "$p2 (ලකුණු 2)", "$p3 (ලකුණු 2)")
      7 -> listOf("$p1 (ලකුණු 3)", "$p2 (ලකුණු 2)", "$p3 (ලකුණු 2)")
      else -> listOf("$p1 (ලකුණු 3)", "$p2 (ලකුණු 3)", "$p3 (ලකුණු 2)")
    }
  }

  fun buildTitleAndScenario(spec: LessonSpec, qIndex: Int): Pair<String, String> {
    val essayNum = (qIndex - 12).coerceIn(1, 8)
    val t0 = topicAt(spec, 0)
    val t1 = topicAt(spec, 1)
    val t2 = topicAt(spec, 2)
    val t3 = topicAt(spec, 3)
    val g = spec.grade
    val total = marksForEssay(spec.subjectKey).sum()

    if (spec.subjectKey == LessonSpecRegistry.KEY_ENGLISH) {
      return when (essayNum) {
        1 -> "${spec.title} (Essay 1): Comprehensive Analysis of $t0" to
          "Grade $g English (Unit ${spec.setNumber}): Extended writing & grammar analysis on '${spec.title}' focusing on $t0 ($total marks)."
        2 -> "${spec.title} (Essay 2): Comparative Essay — $t0 vs $t1" to
          "Grade $g English (Unit ${spec.setNumber}): Detailed comparison of key structures and rules in '${spec.title}' ($total marks)."
        3 -> "${spec.title} (Essay 3): Guided Application & Worked Task ($t2)" to
          "Grade $g English (Unit ${spec.setNumber}): Extended application task grounded in $t2 and unit examples ($total marks)."
        4 -> "${spec.title} (Essay 4): Mechanics, Sequence & Format ($t1)" to
          "Grade $g English (Unit ${spec.setNumber}): Organizing rules, structure, and tone for '${spec.title}' ($total marks)."
        5 -> "${spec.title} (Essay 5): Error Diagnosis & Editing ($t3)" to
          "Grade $g English (Unit ${spec.setNumber}): Identifying typical pitfalls and applying accurate English fixes in '${spec.title}' ($total marks)."
        6 -> "${spec.title} (Essay 6): Contextual Usage & Expression ($t2)" to
          "Grade $g English (Unit ${spec.setNumber}): Extended expression and real-world communication task for $t2 ($total marks)."
        7 -> "${spec.title} (Essay 7): Evidence & Structural Verification" to
          "Grade $g English (Unit ${spec.setNumber}): Verifying unit concepts through worked examples and key elements ($total marks)."
        else -> "${spec.title} (Essay 8): Grade $g Master Essay Synthesis" to
          "Grade $g English (Unit ${spec.setNumber}): Full O/L Paper II style synthesis covering '${spec.title}' ($total marks)."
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

    return when (essayNum) {
      1 -> "${spec.title} (රචනා 1): $t0 පිළිබඳ විස්තෘත විග්‍රහය" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}: ${spec.title}) — '$t0' මූලික සිද්ධාන්ත සහ කරුණු සවිස්තරව විග්‍රහ කරන රචනා ප්‍රශ්නය (ලකුණු $total)."
      2 -> "${spec.title} (රචනා 2): සංසන්දනාත්මක විශ්ලේෂණය ($t0 සහ $t1)" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' පාඩමේ ප්‍රධාන ප්‍රභේද සහ සංකල්ප සංසන්දනය කරන රචනා ප්‍රශ්නය (ලකුණු $total)."
      3 -> "${spec.title} (රචනා 3): $t2 හා සම්බන්ධ ප්‍රායෝගික අධ්‍යයනය" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' හි '$t2' නිදර්ශන සහ ප්‍රායෝගික යෙදුම් ඇසුරෙන් රචනය (ලකුණු $total)."
      4 -> "${spec.title} (රචනා 4): $t1 හි ක්‍රියාදාමය සහ මූලධර්ම" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' හි මූලධර්ම, අනුපිළිවෙළ සහ ප්‍රධාන සංරචක විස්තර කිරීම (ලකුණු $total)."
      5 -> "${spec.title} (රචනා 5): ගැටලු, අභියෝග සහ විසඳුම් ($t3)" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' ඒකකයේ මතුවන දෝෂ හා අභියෝග ජයගන්නා ක්‍රම විමර්ශනය (ලකුණු $total)."
      6 -> "${spec.title} (රචනා 6): සමාජීය හා ප්‍රායෝගික වැදගත්කම ($t2)" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' ඉගෙනීමෙන් එදිනෙදා ජීවිතයට හා සමාජයට ලැබෙන ප්‍රතිලාභ (ලකුණු $total)."
      7 -> "${spec.title} (රචනා 7): සාක්ෂි, නිදසුන් හා තහවුරු කිරීම" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' පාඩමේ සම්මත නිදසුන් සහ කරුණු 4 ඇසුරෙන් තහවුරු කිරීම (ලකුණු $total)."
      else -> "${spec.title} (රචනා 8): $g ශ්‍රේණිය සමස්ත O/L රචනා පුහුණුව" to
        "$g ශ්‍රේණිය $subjectLabel (පාඩම ${spec.setNumber}) — '${spec.title}' සමස්ත පාඩම ආවරණය වන අවසන් රචනා ප්‍රශ්නය (ලකුණු $total)."
    }
  }

  fun buildSubQuestions(spec: LessonSpec, qIndex: Int): List<StructuredSubQuestion> {
    val essayNum = (qIndex - 12).coerceIn(1, 8)
    val m = marksForEssay(spec.subjectKey)
    if (spec.subjectKey == LessonSpecRegistry.KEY_ENGLISH) {
      return buildEnglishEssay(spec, essayNum, m)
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

    return when (essayNum) {
      1 -> listOf(
        StructuredSubQuestion(
          "(A)",
          "$g ශ්‍රේණිය '${spec.title}' පාඩම යටතේ '$t0' හි මූලික න්‍යායාත්මක පදනම සහ ප්‍රධාන කරුණු ($f0, $f1) සවිස්තරව විස්තර කරන්න.",
          m[0],
          "${spec.overview}\n• $f0\n• $f1\n• $f2\n• $f3",
          essayRubric(m[0], "මූලික අර්ථ දැක්වීම හා පසුබිම", "$f0 සහ $f1 විස්තර කිරීම", "කරුණු ක්‍රමානුකූලව පෙළගැස්වීම")
        ),
        StructuredSubQuestion(
          "(B)",
          "මෙම පාඩමේ '$t1' ක්‍රියාත්මක වන ප්‍රධාන මූලධර්මය හෝ ක්‍රියාවලිය සාකච්ඡා කරන්න.",
          m[1],
          spec.ruleOrProcess,
          essayRubric(m[1], "මූලධර්මය / ක්‍රියාවලිය දැක්වීම", "විශේෂිත කොන්දේසි පැහැදිලි කිරීම", "තාර්කික ගැලපීම")
        ),
        StructuredSubQuestion(
          "(C)",
          "'${spec.title}' ප්‍රායෝගිකව භාවිත වන ආකාරය කෙටියෙන් දක්වන්න.",
          m[2],
          spec.application,
          essayRubric(m[2], "ප්‍රායෝගික භාවිතය නම් කිරීම", "වැදගත්කම පැහැදිලි කිරීම", "නිගමනය")
        )
      )

      2 -> listOf(
        StructuredSubQuestion(
          "(A)",
          "'${spec.title}' ($g ශ්‍රේණිය) ඒකකය තුළ එන ප්‍රධාන සංකල්ප හෝ ප්‍රභේද සවිස්තරව සංසන්දනය කරන්න.",
          m[0],
          "${spec.comparison}\n\nමූලික කරුණු:\n1. $f0\n2. $f2",
          essayRubric(m[0], "සංකල්ප දෙක නිවැරදිව හඳුන්වා දීම", "ප්‍රධාන වෙනස්කම් සංසන්දනය", "පාඩමේ කරුණු ($f0, $f2) ඇතුළත් කිරීම")
        ),
        StructuredSubQuestion(
          "(B)",
          "ඉහත සංසන්දනය තහවුරු කිරීම සඳහා පාඩමට අදාළ නිදසුනක් විග්‍රහ කරන්න.",
          m[1],
          spec.workedExample,
          essayRubric(m[1], "නිවැරදි නිදසුන තෝරා ගැනීම", "පියවරෙන් පියවර පැහැදිලි කිරීම", "නිරවද්‍ය ප්‍රතිඵලය")
        ),
        StructuredSubQuestion(
          "(C)",
          "මෙම සංකල්ප අවබෝධ කරගැනීමේදී වැළැක්විය යුතු පොදු දෝෂයක් ලියන්න.",
          m[2],
          spec.pitfallAndFix,
          essayRubric(m[2], "දෝෂය හඳුනාගැනීම", "නිවැරදි කිරීමේ ක්‍රමය", "පැහැදිලි බව")
        )
      )

      3 -> listOf(
        StructuredSubQuestion(
          "(A)",
          "'${spec.title}' පාඩමේ '$t2' ආශ්‍රිත ප්‍රායෝගික ගැටලුව හෝ සිද්ධි අධ්‍යයනය පියවරෙන් පියවර විග්‍රහ කරන්න.",
          m[0],
          "${spec.workedExample}\n\nඅදාළ රීතිය: ${spec.ruleOrProcess}",
          essayRubric(m[0], "ගැටලුවේ / නිදසුනේ දත්ත හඳුනාගැනීම", "නිවැරදි ක්‍රමවේදය යෙදීම", "අවසන් නිගමනය / පිළිතුර")
        ),
        StructuredSubQuestion(
          "(B)",
          "'$t2' ක්‍රියාවලිය සැබෑ ලෝකයේ හෝ එදිනෙදා කටයුතුවලදී යොදාගන්නා ආකාරය සාකච්ඡා කරන්න.",
          m[1],
          spec.application,
          essayRubric(m[1], "ප්‍රායෝගික අවස්ථා දැක්වීම", "ප්‍රතිලාභ විශ්ලේෂණය", "සාධක ගලපා ලිවීම")
        ),
        StructuredSubQuestion(
          "(C)",
          "මෙහි වැදගත් වන ප්‍රධාන කරුණු '$f1' සහ '$f3' සාරාංශ කරන්න.",
          m[2],
          "• $f1\n• $f3",
          essayRubric(m[2], "$f1 නිවැරදිව සාරාංශ කිරීම", "$f3 නිවැරදිව සාරාංශ කිරීම", "සංක්ෂිප්ත බව")
        )
      )

      4 -> listOf(
        StructuredSubQuestion(
          "(A)",
          "$g ශ්‍රේණිය '${spec.title}' ඒකකයේ '$t1' යටතේ එන ප්‍රධාන ක්‍රියාදාමය හා පියවර අනුපිළිවෙළ විස්තර කරන්න.",
          m[0],
          "${spec.ruleOrProcess}\n\nප්‍රධාන අංග:\n1. $f0\n2. $f1\n3. $f2\n4. $f3",
          essayRubric(m[0], "මූලික ක්‍රියාදාමය හැඳින්වීම", "පියවර අනුපිළිවෙළින් දැක්වීම", "ප්‍රධාන අංග 4 ඇතුළත් කිරීම")
        ),
        StructuredSubQuestion(
          "(B)",
          "'${spec.title}' හි ප්‍රධාන සංකල්ප දෙක වෙන් කර හඳුනාගැනීමේ වැදගත්කම සාකච්ඡා කරන්න.",
          m[1],
          spec.comparison,
          essayRubric(m[1], "ප්‍රභේද / සංකල්ප දෙක දැක්වීම", "වෙනස්කම් පැහැදිලි කිරීම", "තාර්කික විග්‍රහය")
        ),
        StructuredSubQuestion(
          "(C)",
          "මෙම පාඩමෙන් එදිනෙදා ජීවිතයට හෝ ඉදිරි අධ්‍යයනයට ලැබෙන දායකත්වය ලියන්න.",
          m[2],
          spec.overview,
          essayRubric(m[2], "අධ්‍යයන වැදගත්කම", "මූලික හරය සාරාංශ කිරීම", "නිවැරදි භාෂාව")
        )
      )

      5 -> listOf(
        StructuredSubQuestion(
          "(A)",
          "'${spec.title}' ($g ශ්‍රේණිය) ඒකකයේ '$t3' ආශ්‍රිතව මතුවන ප්‍රධාන ගැටලු, අභියෝග සහ පොදු දෝෂ විග්‍රහ කරන්න.",
          m[0],
          "${spec.pitfallAndFix}\n\nමූලික සන්දර්භය: ${spec.overview}",
          essayRubric(m[0], "ගැටලු / දෝෂ පැහැදිලිව දැක්වීම", "හේතු විශ්ලේෂණය", "නිවැරදි විසඳුම් ඉදිරිපත් කිරීම")
        ),
        StructuredSubQuestion(
          "(B)",
          "එම ගැටලු වළක්වා නිවැරදි ක්‍රමවේදය අනුගමනය කිරීම නිදසුනක් මඟින් පෙන්වා දෙන්න.",
          m[1],
          "${spec.workedExample}\n(රීතිය: ${spec.ruleOrProcess})",
          essayRubric(m[1], "නිවැරදි රීතිය යෙදීම", "නිදසුන නිවැරදිව ඉදිරිපත් කිරීම", "පැහැදිලි බව")
        ),
        StructuredSubQuestion(
          "(C)",
          "නිවැරදි ක්‍රමවේදය අනුගමනය කිරීමෙන් අත්වන ප්‍රායෝගික වාසිය ලියන්න.",
          m[2],
          spec.application,
          essayRubric(m[2], "ප්‍රායෝගික වාසිය දැක්වීම", "පාඩමට අදාළ නිගමනය", "නිරවද්‍යතාව")
        )
      )

      6 -> listOf(
        StructuredSubQuestion(
          "(A)",
          "'${spec.title}' පාඩමේ ප්‍රායෝගික, සමාජීය හෝ ආර්ථික වැදගත්කම '$t2' ඇසුරෙන් රචනා කරන්න.",
          m[0],
          "${spec.application}\n\nසම්බන්ධ කරුණු: $f0, $f2",
          essayRubric(m[0], "ප්‍රායෝගික වැදගත්කම විග්‍රහය", "$f0 හා $f2 ඇතුළත් කිරීම", "උදාහරණ ඉදිරිපත් කිරීම")
        ),
        StructuredSubQuestion(
          "(B)",
          "'$t0' සහ '$t1' මෙම ප්‍රායෝගික සාර්ථකත්වයට පදනම සපයන ආකාරය සාකච්ඡා කරන්න.",
          m[1],
          "${spec.overview}\n${spec.ruleOrProcess}",
          essayRubric(m[1], "$t0 හි දායකත්වය", "$t1 හි නීති / ක්‍රියාදාමය", "සමස්ත ගැලපීම")
        ),
        StructuredSubQuestion(
          "(C)",
          "'${spec.title}' තුළ එන ප්‍රධාන වෙනස්කම හෝ වර්ගීකරණය කෙටියෙන් ලියන්න.",
          m[2],
          spec.comparison,
          essayRubric(m[2], "වෙනස්කම නිවැරදිව දැක්වීම", "කරුණු පැහැදිලි බව", "සංක්ෂිප්ත නිගමනය")
        )
      )

      7 -> listOf(
        StructuredSubQuestion(
          "(A)",
          "'${spec.title}' ($g ශ්‍රේණිය) හි සම්මත නිදසුන / සාක්ෂිය ඇසුරෙන් ප්‍රධාන සිද්ධාන්තය විස්තර කරන්න.",
          m[0],
          "${spec.workedExample}\n\nන්‍යායාත්මක පදනම: ${spec.overview}",
          essayRubric(m[0], "නිදසුන / සාක්ෂිය නිවැරදිව දැක්වීම", "සිද්ධාන්තය සමඟ සම්බන්ධ කිරීම", "පියවරවල නිරවද්‍යතාව")
        ),
        StructuredSubQuestion(
          "(B)",
          "මෙම පාඩමේ ප්‍රධාන සංරචක 4 ($f0, $f1, $f2, $f3) එකිනෙකට බැඳී පවතින ආකාරය විමසන්න.",
          m[1],
          "1. $f0\n2. $f1\n3. $f2\n4. $f3",
          essayRubric(m[1], "සංරචක 4 නිවැරදිව දැක්වීම", "අන්තර් සම්බන්ධතාව විස්තර කිරීම", "විෂය කරුණුවල නිරවද්‍යතාව")
        ),
        StructuredSubQuestion(
          "(C)",
          "පරීක්ෂණාත්මකව හෝ ප්‍රායෝගිකව මෙහි නිරවද්‍යතාවය තහවුරු කරන ක්‍රමයක් ලියන්න.",
          m[2],
          spec.pitfallAndFix,
          essayRubric(m[2], "තහවුරු කිරීමේ / දෝෂ පාලන ක්‍රමය", "පැහැදිලි නිගමනය", "සම්මත ව්‍යවහාරය")
        )
      )

      else -> listOf(
        StructuredSubQuestion(
          "(A)",
          "$g ශ්‍රේණිය '${spec.title}' සමස්ත ඒකකය ආවරණය වන පරිදි '$t0', '$t1' සහ මූලික නියමයන් සවිස්තරව රචනා කරන්න.",
          m[0],
          "${spec.overview}\n\nමූලික රීතිය: ${spec.ruleOrProcess}\n\nප්‍රධාන කරුණු:\n• $f0\n• $f1\n• $f2\n• $f3",
          essayRubric(m[0], "මූලික සංකල්පය හා නියමයන්", "ප්‍රධාන කරුණු 4 ආවරණය", "සම්මත O/L රචනා ආකෘතිය")
        ),
        StructuredSubQuestion(
          "(B)",
          "පාඩමේ එන සංසන්දනය සහ ප්‍රායෝගික නිදසුන ඇසුරෙන් '$t2' සහ '$t3' සාකච්ඡා කරන්න.",
          m[1],
          "${spec.comparison}\n\nනිදසුන: ${spec.workedExample}",
          essayRubric(m[1], "සංසන්දනාත්මක විග්‍රහය", "නිදසුන නිවැරදිව ඉදිරිපත් කිරීම", "$t2 හා $t3 ආවරණය")
        ),
        StructuredSubQuestion(
          "(C)",
          "මෙම පාඩමේ ප්‍රායෝගික යෙදවුම සහ වැළැක්විය යුතු ගැටලුව සාරාංශ කරන්න.",
          m[2],
          "${spec.application}\n• ${spec.pitfallAndFix}",
          essayRubric(m[2], "ප්‍රායෝගික යෙදවුම", "ගැටලු / දෝෂ පාලනය", "නිගමනය")
        )
      )
    }
  }

  private fun buildEnglishEssay(spec: LessonSpec, essayNum: Int, m: IntArray): List<StructuredSubQuestion> {
    val t0 = topicAt(spec, 0)
    val t1 = topicAt(spec, 1)
    val t2 = topicAt(spec, 2)
    val t3 = topicAt(spec, 3)
    val f0 = factAt(spec, 0)
    val f1 = factAt(spec, 1)
    val f2 = factAt(spec, 2)
    val f3 = factAt(spec, 3)
    val g = spec.grade

    return when (essayNum) {
      1 -> listOf(
        StructuredSubQuestion("(A)", "Write a structured explanation covering '$t0' and all core concepts in Grade $g '${spec.title}'.", m[0], "${spec.overview}\n• $f0\n• $f1\n• $f2\n• $f3", essayRubric(m[0], "Clear overview of Grade $g '${spec.title}' ($t0)", "Coverage of $f0 & $f1", "Coherent organization", true)),
        StructuredSubQuestion("(B)", "Discuss the key rules or format governing '$t1' in '${spec.title}'.", m[1], spec.ruleOrProcess, essayRubric(m[1], "Accurate rules for $t1", "Clear logical structure", "Appropriate Grade $g tone", true)),
        StructuredSubQuestion("(C)", "Explain how '${spec.title}' helps students in authentic communication.", m[2], spec.application, essayRubric(m[2], "Authentic communication value of ${spec.title}", "Concise summary", "Correct mechanics", true))
      )
      2 -> listOf(
        StructuredSubQuestion("(A)", "Compare and contrast the two main aspects ($t0 vs $t1) of Grade $g '${spec.title}'.", m[0], "${spec.comparison}\n1. $f0\n2. $f2", essayRubric(m[0], "Accurate contrast in Grade $g '${spec.title}'", "Clear distinction ($t0 vs $t1)", "Key points $f0 & $f2 integrated", true)),
        StructuredSubQuestion("(B)", "Illustrate the comparison using the worked sample for '${spec.title}'.", m[1], spec.workedExample, essayRubric(m[1], "Accurate worked sample for ${spec.title}", "Clear explanation", "Proper formatting", true)),
        StructuredSubQuestion("(C)", "Highlight one common mistake to avoid in '${spec.title}' when choosing between these forms.", m[2], spec.pitfallAndFix, essayRubric(m[2], "Mistake in ${spec.title} identified", "Practical fix stated", "Clear wording", true))
      )
      3 -> listOf(
        StructuredSubQuestion("(A)", "Produce or analyze a full worked response for '$t2' under Grade $g '${spec.title}'.", m[0], "${spec.workedExample}\nRule: ${spec.ruleOrProcess}", essayRubric(m[0], "Complete worked output for $t2", "Accurate grammar & style for ${spec.title}", "Adherence to Grade $g unit rules", true)),
        StructuredSubQuestion("(B)", "Explain how '$t2' applies to practical reading or writing tasks.", m[1], spec.application, essayRubric(m[1], "Practical application of $t2", "Supported explanation", "Logical flow", true)),
        StructuredSubQuestion("(C)", "Briefly summarize the significance of '$f1' and '$f3' in '${spec.title}'.", m[2], "• $f1\n• $f3", essayRubric(m[2], "Point for $f1", "Point for $f3", "Concise Grade $g English", true))
      )
      4 -> listOf(
        StructuredSubQuestion("(A)", "Detail the step-by-step format, mechanics, and sequence for '$t1' in Grade $g '${spec.title}'.", m[0], "${spec.ruleOrProcess}\n1. $f0\n2. $f1\n3. $f2\n4. $f3", essayRubric(m[0], "Complete sequence for $t1", "Unit elements ($f0, $f1) cited", "Clear Grade $g organization", true)),
        StructuredSubQuestion("(B)", "Contrast formal and informal or contrasting choices within '${spec.title}'.", m[1], spec.comparison, essayRubric(m[1], "Accurate contrast in ${spec.title}", "Clear examples", "Effective expression", true)),
        StructuredSubQuestion("(C)", "State the primary learning outcome of Grade $g '${spec.title}'.", m[2], spec.overview, essayRubric(m[2], "Outcome of ${spec.title} stated", "Clear link to Grade $g", "Grammar accuracy", true))
      )
      5 -> listOf(
        StructuredSubQuestion("(A)", "Examine common student errors in '$t3' under Grade $g '${spec.title}' and provide editing guidelines.", m[0], "${spec.pitfallAndFix}\nContext: ${spec.overview}", essayRubric(m[0], "Errors in $t3 clearly explained", "Editing rules for ${spec.title}", "Accurate terminology", true)),
        StructuredSubQuestion("(B)", "Demonstrate accurate correction through a model Grade $g example for '${spec.title}'.", m[1], "${spec.workedExample}\n(${spec.ruleOrProcess})", essayRubric(m[1], "Accurate correction for ${spec.title}", "Rule justified", "Clean mechanics", true)),
        StructuredSubQuestion("(C)", "Why does proofreading '$t3' improve O/L writing performance?", m[2], spec.application, essayRubric(m[2], "Benefits of proofreading $t3", "O/L exam link", "Concise phrasing", true))
      )
      6 -> listOf(
        StructuredSubQuestion("(A)", "Discuss the real-world and academic importance of '$t2' in Grade $g '${spec.title}'.", m[0], "${spec.application}\nRelated elements: $f0, $f2", essayRubric(m[0], "Real-world significance of $t2", "Key elements $f0 & $f2", "Well-developed Grade $g ideas", true)),
        StructuredSubQuestion("(B)", "Explain how '$t0' and '$t1' provide the foundation for fluent expression in '${spec.title}'.", m[1], "${spec.overview}\n${spec.ruleOrProcess}", essayRubric(m[1], "Role of $t0 in ${spec.title}", "Foundation rule for $t1", "Coherent flow", true)),
        StructuredSubQuestion("(C)", "Summarize the key structural distinction in '${spec.title}'.", m[2], spec.comparison, essayRubric(m[2], "Distinction in ${spec.title} stated", "Accurate wording", "Clarity", true))
      )
      7 -> listOf(
        StructuredSubQuestion("(A)", "Use a worked Grade $g sample to verify the main principle of '${spec.title}'.", m[0], "${spec.workedExample}\nOverview: ${spec.overview}", essayRubric(m[0], "Accurate sample for Grade $g '${spec.title}'", "Principle of $t0 verified", "Clear reasoning", true)),
        StructuredSubQuestion("(B)", "Show how the four core features ($f0, $f1, $f2, $f3) connect in '${spec.title}'.", m[1], "1. $f0\n2. $f1\n3. $f2\n4. $f3", essayRubric(m[1], "Features ($f0, $f1) covered", "Features ($f2, $f3) connected", "Correct Grade $g usage", true)),
        StructuredSubQuestion("(C)", "Provide a practical tip to avoid common mistakes in '${spec.title}'.", m[2], spec.pitfallAndFix, essayRubric(m[2], "Practical tip for ${spec.title}", "Error clearly addressed", "Concise style", true))
      )
      else -> listOf(
        StructuredSubQuestion("(A)", "Write a comprehensive Grade $g overview synthesizing '$t0', '$t1', and the core rules of '${spec.title}'.", m[0], "${spec.overview}\nRule: ${spec.ruleOrProcess}\n• $f0\n• $f1\n• $f2\n• $f3", essayRubric(m[0], "Synthesis of Grade $g '${spec.title}'", "Rules for $t0 & $t1 accurate", "O/L Paper II standard", true)),
        StructuredSubQuestion("(B)", "Demonstrate mastery of '$t2' and '$t3' using contrast and a worked example.", m[1], "${spec.comparison}\nSample: ${spec.workedExample}", essayRubric(m[1], "Accurate contrast for $t2", "Worked example for $t3", "Cohesive flow", true)),
        StructuredSubQuestion("(C)", "Conclude with practical applications and accuracy checks for '${spec.title}'.", m[2], "${spec.application}\n• ${spec.pitfallAndFix}", essayRubric(m[2], "Practical application of ${spec.title}", "Accuracy check", "Clean conclusion", true))
      )
    }
  }
}
