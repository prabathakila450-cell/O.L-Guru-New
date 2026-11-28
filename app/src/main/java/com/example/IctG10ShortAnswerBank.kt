package com.example

object IctG10ShortAnswerBank {
    private val setsList = listOf(
        QuestionSetInfo(1, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 01: තොරතුරු හා සන්නිවේදන තාක්ෂණය හැඳින්වීම", "ICT", "💻"),
        QuestionSetInfo(2, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 02: විවිධ ක්ෂේත්‍රවල ICT භාවිතය", "ICT", "💻"),
        QuestionSetInfo(3, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 03: පරිගණකයේ ඉතිහාසය සහ පරම්පරා 1–5", "ICT", "💻"),
        QuestionSetInfo(4, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 04: පරිගණක වර්ගීකරණය", "ICT", "💻"),
        QuestionSetInfo(5, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 05: මධ්‍ය සැකසුම් ඒකකය සහ අභ්‍යන්තර ව්‍යුහය", "ICT", "💻"),
        QuestionSetInfo(6, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 06: ප්‍රාථමික මතකය සහ හැඹිලි මතකය", "ICT", "💻"),
        QuestionSetInfo(7, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 07: ද්විතීයික ආචයන මාධ්‍ය සහ ධාරිතා ඒකක", "ICT", "💻"),
        QuestionSetInfo(8, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 08: ආදාන උපාංග (Input Devices)", "ICT", "💻"),
        QuestionSetInfo(9, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 09: ප්‍රතිදාන උපාංග සහ පරිගණක වරායන්", "ICT", "💻"),
        QuestionSetInfo(10, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 10: සංඛ්‍යා පද්ධති සහ මූලික පරිවර්තන", "ICT", "💻"),
        QuestionSetInfo(11, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 11: අෂ්ටක, ෂඩ්දශම පරිවර්තන සහ අක්ෂර කේතකරණය", "ICT", "💻"),
        QuestionSetInfo(12, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 12: මූලික තාර්කික ද්වාර (AND, OR, NOT)", "ICT", "💻"),
        QuestionSetInfo(13, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 13: සංයුක්ත තාර්කික ද්වාර සහ සත්‍යතා වගු", "ICT", "💻"),
        QuestionSetInfo(14, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 14: මෙහෙයුම් පද්ධති සහ මෘදුකාංග වර්ග", "ICT", "💻"),
        QuestionSetInfo(15, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 15: ගොනු කළමනාකරණය සහ උපයෝගිතා මෘදුකාංග", "ICT", "💻"),
        QuestionSetInfo(16, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 16: වදන් සැකසුම් මෘදුකාංග (Word Processing)", "ICT", "💻"),
        QuestionSetInfo(17, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 17: පැතුරුම්පත් මෘදුකාංග: මූලිකාංග සහ සූත්‍ර", "ICT", "💻"),
        QuestionSetInfo(18, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 18: පැතුරුම්පත් මෘදුකාංග: ශ්‍රිත සහ ප්‍රස්තාර", "ICT", "💻"),
        QuestionSetInfo(19, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 19: ඉදිරිපත් කිරීමේ මෘදුකාංග (Presentations)", "ICT", "💻"),
        QuestionSetInfo(20, "10", "ICT 10 ශ්‍රේණිය - කාණ්ඩය 20: දත්ත සමුදා කළමනාකරණ පද්ධති (DBMS)", "ICT", "💻")
    )

    val questions: List<ShortAnswerQuestion> =
        IctG10ShortAnswerSets1To10.questions + IctG10ShortAnswerSets11To20.questions

    fun getSets(): List<QuestionSetInfo> = setsList

    fun getQuestionsForSet(setNumber: Int): List<ShortAnswerQuestion> {
        return questions.filter { it.setNumber == setNumber }
    }
}
