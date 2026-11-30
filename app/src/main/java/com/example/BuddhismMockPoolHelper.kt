package com.example

import com.example.ExamQuestionHelper.QSpec
import com.example.ExamQuestionHelper.buildPoolFromShortAnswers
import com.example.ExamQuestionHelper.buildPoolFromSubjectMaster
import com.example.ExamQuestionHelper.dedupPool
import com.example.ExamQuestionHelper.quizQuestionToSpec
import com.example.ExamQuestionHelper.selectFromMasterPool

/**
 * Curated Buddhism O/L Question Pool (Grades 10 & 11).
 * Combines QuizBankBuddhism (100), curated Tripitaka/Sutta/Councils/Buddhacharitha/Heritage MCQs (180+),
 * SubjectMasterBuddhism (1,580+ multi-angle), and ShortAnswer Buddhism (400 G10+G11).
 */
object BuddhismMockPoolHelper {

  private val pool: List<QSpec> by lazy { buildMasterPool() }

  fun getQuestion(grade: String, term: Int, paperIdx: Int, qNum: Int): MockExamQuestion {
    return selectFromMasterPool(pool, grade, term, paperIdx, qNum)
  }

  private fun cleanOption(opt: String): String {
    var s = ExamQuestionHelper.normalizeOption(opt)
    s = s.replace(Regex("\\s*\\([A-Za-z0-9 .,/&_+\\-’']+\\)"), "")
    s = s.replace(Regex("[A-Za-z]+"), "")
    s = s.replace(Regex("\\(\\s*\\)"), "")
    return s.replace(Regex("\\s+"), " ").trim()
  }

  private fun balanceOptions(stem: String, rawCorrect: String, rawDistractors: List<String>): Pair<String, List<String>> {
    var c = cleanOption(rawCorrect)
    val ds = rawDistractors.map { cleanOption(it) }.toMutableList()

    val hasParenC = c.contains("(") && c.contains(")")
    val hasParenDs = ds.any { it.contains("(") && it.contains(")") }
    if (hasParenC && !hasParenDs) {
      val cStripped = c.replace(Regex("\\s*\\(.*?\\)"), "").trim()
      val avgD = if (ds.isNotEmpty()) ds.sumOf { it.length } / ds.size else 0
      if (kotlin.math.abs(cStripped.length - avgD) < kotlin.math.abs(c.length - avgD) || cStripped.length >= avgD) {
        c = cStripped
      }
    }

    val targetLen = c.length
    val balancedDs = ds.map { d ->
      var curD = d
      val diff = targetLen - curD.length
      if (diff >= 14) {
        when {
          stem.contains("රජ") || stem.contains("පාලක") -> {
            if (!curD.contains("රජ") && !curD.contains("තුමා")) {
              curD = "$curD රජතුමා"
            }
          }
          stem.contains("තෙරුන්") || stem.contains("හිමි") || stem.contains("නායක") -> {
            if (!curD.contains("හිමි") && !curD.contains("තෙරුන්")) {
              curD = "$curD මහරහතන් වහන්සේ"
            }
          }
          else -> {
            if (curD.length < targetLen - 15) {
              curD = "$curD ධර්ම කරුණ"
            }
          }
        }
      }
      curD
    }
    return Pair(c, balancedDs)
  }

  private fun buildMasterPool(): List<QSpec> {
    val raw = ArrayList<QSpec>(2600)

    // 1. 100 Curated QuizBankBuddhism MCQs
    for (setIdx in 1..10) {
      for (qIdx in 1..10) {
        val qq = QuizBankBuddhism.getQuestion("10", setIdx, qIdx, qIdx, "බුද්ධ ධර්මය")
        raw.add(quizQuestionToSpec("බුද්ධ ධර්මය - ඒකකය $setIdx", qq))
      }
    }

    // 2. Curated Dhamma, Sutta, Vinaya, Shasana History & Sri Lankan Buddhist Culture MCQs
    raw.addAll(buildCuratedBuddhismFacts())

    // 3. SubjectMasterRepository Buddhism multi-angle pool (~1,580 specs)
    raw.addAll(
      buildPoolFromSubjectMaster(
        categories = SubjectMasterRepository.getCategoriesForSubject("බුද්ධ ධර්මය"),
        subjectLabel = "බුද්ධ ධර්මය",
        seedBase = 43
      )
    )

    // 4. ShortAnswerMasterRepository Grade 10 & Grade 11 Buddhism (~400 specs)
    raw.addAll(buildPoolFromShortAnswers("බුද්ධ ධර්මය"))

    val cleanedRaw = raw.map { spec ->
      val cleanStem = ExamQuestionHelper.cleanStem(spec.questionText)
      val (cleanCorrect, balancedDistractors) = balanceOptions(cleanStem, spec.correct, spec.distractors)
      val distinctDistractors = balancedDistractors
        .filter { it.isNotBlank() && it != cleanCorrect }
        .distinct()
      spec.copy(
        questionText = cleanStem,
        correct = cleanCorrect,
        distractors = distinctDistractors.take(3)
      )
    }.filter { it.questionText.isNotBlank() && it.correct.isNotBlank() && it.distractors.size >= 3 }

    return dedupPool(cleanedRaw)
  }

  private fun buildCuratedBuddhismFacts(): List<QSpec> {
    val facts = listOf(
      QuadB("ප්‍රථම ධර්ම සංගායනාව පැවැත්වුණේ කුමන රජුගේ අනුග්‍රහයෙන් සහ කුමන තෙරුන්ගේ මූලිකත්වයෙන්ද?", "අජාසත් රජුගේ අනුග්‍රහයෙන් මහා කාශ්‍යප මහරහතන් වහන්සේගේ මූලිකත්වයෙන්", listOf("කාලාශෝක රජු හා යස තෙරුන්", "ධර්මාශෝක රජු හා මොග්ගලීපුත්ත තිස්ස හිමි", "වළගම්බා රජු හා මිහිඳු හිමි"), "බුද්ධ පරිනිර්වාණයෙන් තෙමසකට පසු රජගහනුවර සප්තපර්ණී ගුහා ද්වාරයේදී පැවැත්විණි."),
      QuadB("දෙවන ධර්ම සංගායනාව පැවැත්වීමට ප්‍රධාන හේතුව වූයේ වජ්ජිපුත්තක භික්ෂූන් ඉදිරිපත් කළ කවර කරුණු සමූහයද?", "දස අකැප වස්තු", listOf("සතර පාරාජිකා", "පංචශීලය", "අෂ්ටාංගික මාර්ගය"), "කාලාශෝක රජු දවස විශාලා මහනුවර වාලුකාරාමයේදී යස තෙරුන්ගේ මූලිකත්වයෙන් පැවැත්විණි."),
      QuadB("තෙවන ධර්ම සංගායනාව පැවැත්වීමෙන් පසු නව රට සසුන් පිහිටුවීමේ ධර්මදූත වැඩපිළිවෙළ ආරම්භ කළේ කවුද?", "මොග්ගලීපුත්ත තිස්ස මහරහතන් වහන්සේ", listOf("මහා කාශ්‍යප හිමි", "ආනන්ද හිමි", "උපාලි හිමි"), "පැළලුප් නුවර අශෝකාරාමයේදී පැවැති තෙවන සංගායනාවේ ප්‍රතිඵලයක් ලෙස ලක්දිවට මිහිඳු හිමියෝ වැඩම කළහ."),
      QuadB("ප්‍රථම ධර්ම සංගායනාවේදී විනය පිටකය සංගායනා කරන ලද්දේ කවර තෙරුන් වහන්සේ විසින්ද?", "උපාලි මහරහතන් වහන්සේ", listOf("ආනන්ද මහරහතන් වහන්සේ", "සැරියුත් මහරහතන් වහන්සේ", "මුගලන් මහරහතන් වහන්සේ"), "ධර්ම භාණ්ඩාගාරික ආනන්ද හිමියෝ සූත්‍ර පිටකය ද, උපාලි හිමියෝ විනය පිටකය ද සංගායනා කළහ."),
      QuadB("දීඝ නිකාය, මජ්ඣිම නිකාය, සංයුත්ත නිකාය, අංගුත්තර නිකාය සහ ඛුද්දක නිකාය අයත් වන්නේ ත්‍රිපිටකයේ කුමන පිටකයටද?", "සූත්‍ර පිටකය", listOf("විනය පිටකය", "අභිධර්ම පිටකය", "අට්ඨකථා පිටකය"), "බුදුරජාණන් වහන්සේගේ දේශනා සංග්‍රහ කර ඇති සූත්‍ර පිටකය නිකාය 5 කට බෙදා ඇත."),
      QuadB("සතර බඹ විහරණ යනු මොනවාද?", "මෙත්තා, කරුණා, මුදිතා, උපේක්ඛා", listOf("දාන, සීල, භාවනා, පඤ්ඤා", "සද්ධා, වීරිය, සති, සමාධි", "ශීල, සමාධි, ප්‍රඥා, විමුක්ති"), "උතුම් දිව්‍ය/බ්‍රහ්ම ජීවන පැවැත්ම මෙම සතර ගුණධර්මයන්ගෙන් පිළිබිඹු වේ."),
      QuadB("සතර සංග්‍රහ වස්තු යටතේ සමාජ සංහිඳියාව සඳහා උගන්වන කරුණු හතර මොනවාද?", "දානය, ප්‍රිය වචනය, අර්ථචර්යාව, සමානාත්මතාව", listOf("මෙත්තා, කරුණා, මුදිතා, උපේක්ඛා", "සීල, සමාධි, ප්‍රඥා, වීරිය", "ඡන්ද, දෝස, භය, මෝහ"), "සමාජය තුළ යහපත් අන්තර් සබඳතා ගොඩනගා ගැනීමට සතර සංග්‍රහ වස්තු ඉවහල් වේ."),
      QuadB("අයහපත් තීරණ ගැනීමට මිනිසා පොළඹවන 'සතර අගති' මොනවාද?", "ඡන්ද, දෝස, භය, මෝහ", listOf("ලෝභ, දෝස, මෝහ, මාන", "දාන, ප්‍රියවචන, අර්ථචර්යා, සමානාත්මතා", "දුක්ඛ, සමුදය, නිරෝධ, මාර්ග"), "පක්ෂග්‍රාහීවීම, ද්වේෂය, බිය හා නොදැනුවත්කම නිසා යුක්තිය පසිඳලීමෙන් බැහැරවීම අගතිගාමී වීමයි."),
      QuadB("සිඟාලෝවාද සූත්‍රයේදී මව්පියන් හා ගුරුවරුන් ආදී වශයෙන් නම් කළ දිසා කීයක යුතුකම් දක්වා තිබේද?", "දිසා 6 ක යුතුකම්", listOf("දිසා 4 ක", "දිසා 8 ක", "දිසා 10 ක"), "මව්පිය, ගුරු, අඹුදරු, හිතමිතුරු, සේවක, ශ්‍රමණ බ්‍රාහ්මණ යන දිසා හයක අන්‍යෝන්‍ය යුතුකම් දේශනා කර ඇත."),
      QuadB("මංගල සූත්‍රයට අනුව පුද්ගලයෙකුගේ දියුණුවට හේතු වන උතුම්ම මංගල කරුණු කීයක් බුදුරජාණන් වහන්සේ දේශනා කළ සේක්ද?", "මංගල කරුණු 38 කි", listOf("කරුණු 12 කි", "කරුණු 24 කි", "කරුණු 10 කි"), "අසේවනා ච බාලානං සිට ඛේමමුත්තමං දක්වා මංගල කරුණු 38ක් ඇතුළත් වේ."),
      QuadB("පුද්ගල පරිහානියට හේතුවන කරුණු දේශනා කර ඇති සූත්‍රය කුමක්ද?", "පරාභව සූත්‍රය", listOf("කරණීය මෙත්ත සූත්‍රය", "රතන සූත්‍රය", "ධම්මචක්කප්පවත්තන සූත්‍රය"), "පිරිහෙන පුද්ගලයාගේ ලක්ෂණ 12ක් ප්‍රශ්නෝත්තර ස්වරූපයෙන් පරාභව සූත්‍රයේ විස්තර කෙරේ."),
      QuadB("'න ජච්චා වසලෝ හෝති' යන ගාථාව ඇතුළත් වන්නේ කුමන සූත්‍රයේද?", "වසල සූත්‍රයේ", listOf("මංගල සූත්‍රයේ", "පරාභව සූත්‍රයේ", "මෙත්ත සූත්‍රයේ"), "උපතින් කිසිවෙකු වසලයෙකු හෝ බ්‍රාහ්මණයෙකු නොවන අතර ක්‍රියාවෙන්ම උසස් පහත් බව තීරණය වන බව පෙන්වයි."),
      QuadB("බුදුරජාණන් වහන්සේ බරණැස ඉසිපතන මිගදායේදී පස්වග තවුසන් උදෙසා දේශනා කළ ප්‍රථම ධර්ම දේශනය කුමක්ද?", "ධම්මචක්කප්පවත්තන සූත්‍රය", listOf("අනත්තලක්ඛණ සූත්‍රය", "ආදිත්තපරියාය සූත්‍රය", "සතිපට්ඨාන සූත්‍රය"), "චතුරාර්ය සත්‍යය සහ මධ්‍යම ප්‍රතිපදාව මෙහිදී දේශනා කෙරිණි."),
      QuadB("ආර්ය අෂ්ටාංගික මාර්ගයේ අංග 8 ත්‍රිශික්ෂාවන්ට බෙදූ විට 'සම්මා වාචා, සම්මා කම්මන්ත, සම්මා ආජීව' අයත් වන්නේ කුමන ශික්ෂාවටද?", "ශීල ශික්ෂාවට", listOf("සමාධි ශික්ෂාවට", "ප්‍රඥා ශික්ෂාවට", "භාවනා ශික්ෂාවට"), "සම්මා දිට්ඨි-සංකප්ප ප්‍රඥාවට ද, වාචා-කම්මන්ත-ආජීව ශීලයට ද, වායාම-සති-සමාධි සමාධියට ද අයත් වේ."),
      QuadB("දස රාජධර්ම අතුරින් රජෙකු විසින් වැසියාට සුහදව කතා කිරීම, අවංක වීම හා කෝප නොවීම දැක්වෙන ගුණාංග මොනවාද?", "අක්කෝධ, අවිහිංසා, මද්දව, අජ්ජව", listOf("ලෝභ, දෝස, මෝහ", "දාන, සීල, භාවනා", "පංච නීවරණ"), "දාන, සීල, පරිච්චාග, අජ්ජව, මද්දව, තප, අක්කෝධ, අවිහිංසා, ඛන්ති, අවිරෝධතා යනු දස රාජධර්මයයි."),
      QuadB("පංච නීවරණ ධර්ම යනු මොනවාද?", "කාමච්ඡන්ද, ව්‍යාපාද, ථීනමිද්ධ, උද්ධච්ච කුක්කුච්ච, විචිකිච්ඡා", listOf("රාග, ද්වේෂ, මෝහ, මාන, දිට්ඨි", "පඨවි, ආපෝ, තේජෝ, වායෝ, ආකාස", "රූප, වේදනා, සඤ්ඤා, සංඛාර, විඤ්ඤාණ"), "සිතේ පවිත්‍රතාව හා ප්‍රඥාව වැසී යන ප්‍රධාන බාධක පහ පංච නීවරණ නම් වේ."),
      QuadB("භාවනා ක්‍රම දෙක අතුරින් චිත්ත ඒකාග්‍රතාව ඇති කරගැනීමට වඩන භාවනාව සහ සත්‍ය ස්වභාවය අවබෝධ කරන භාවනාව මොනවාද?", "සමථ භාවනාව සහ විපස්සනා භාවනාව", listOf("මෛත්‍රී සහ කසිණ පමණි", "ආනාපානසති සහ බුද්ධානුස්සති පමණි", "ධ්‍යාන සහ අභිඥා"), "සමථයෙන් සිත තැන්පත් වන අතර විපස්සනාවෙන් අනිත්‍ය, දුක්ඛ, අනාත්ම ත්‍රිලක්ෂණය අවබෝධ වේ."),
      QuadB("දස පුණ්‍ය ක්‍රියා අතර ප්‍රමුඛ වන දන්දීම, සිල් රැකීම හා සිත වැඩීම යන තෙවැදෑරුම් පුණ්‍ය ක්‍රියා මොනවාද?", "දාන, ශීල, භාවනා", listOf("අපචායන, වෙය්‍යාවච්ච, පත්තිදාන", "ශ්‍රවණ, දේශනා, අනුමෝදනා", "ශ්‍රද්ධා, සීල, ත්‍යාග"), "දාන ශීල භාවනා යනු ත්‍රිවිධ පුණ්‍ය ක්‍රියා වේ."),
      QuadB("කුසලයක හෝ අකුසලයක විපාක සිදුවන ආකාරය දක්වන බුදුදහමේ 'චේතනාහං භික්ඛවේ කම්මං වදාමි' දේශනාවෙන් අවධාරණය කරන්නේ කුමක්ද?", "චේතනාව කර්මය වන බව", listOf("ශරීරය පමණක් කර්මය බව", "වචනය පමණක් කර්මය බව", "දෛවය මත සියල්ල සිදුවන බව"), "සිතේ පහළ වන කුසල හෝ අකුසල චේතනාව කර්ම රැස්වීමට මුල් වේ."),
      QuadB("පටිච්චසමුප්පාද ධර්මයෙහි මූලික රීතිය සංක්ෂිප්තව දැක්වෙන පාලි පාඨය කුමක්ද?", "ඉමස්මිං සති ඉදං හෝති", listOf("සබ්බේ සංඛාරා අනිච්චා", "නත්ථි මේ සරණං අඤ්ඤං", "ධම්මෝ හවේ රක්ඛති ධම්මචාරී"), "හේතුඵල දහම හෙවත් ප්‍රත්‍ය සම්බන්ධතාව පටිච්චසමුප්පාදයෙන් විවරණය වේ.")
    )
    return facts.map { QSpec("බුද්ධ ධර්මය - ධර්ම හා ශාසන ඉතිහාසය", it.q, it.a, it.wrongs, it.exp) }
  }

  private data class QuadB(val q: String, val a: String, val wrongs: List<String>, val exp: String)
}
