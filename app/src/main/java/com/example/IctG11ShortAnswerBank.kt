package com.example

object IctG11ShortAnswerBank {
    private val setsList = listOf(
        QuestionSetInfo(1, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 01: ගැටලු විසඳීම, ඇල්ගොරිතම සහ වියෝජනය", "ICT", "💻"),
        QuestionSetInfo(2, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 02: ගැලීම් සටහන් (Flowcharts)", "ICT", "💻"),
        QuestionSetInfo(3, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 03: ව්‍යාජ කේත (Pseudocode) සහ අනුරේඛන වගු", "ICT", "💻"),
        QuestionSetInfo(4, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 04: ක්‍රමලේඛන භාෂා, පරිවර්තක සහ දෝෂ", "ICT", "💻"),
        QuestionSetInfo(5, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 05: Pascal ක්‍රමලේඛනය: මූලිකාංග, විචල්‍ය සහ කාරක", "ICT", "💻"),
        QuestionSetInfo(6, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 06: Pascal පාලන ව්‍යුහ: තේරීම් සහ පුනරාවර්තන", "ICT", "💻"),
        QuestionSetInfo(7, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 07: අරා (Arrays) සහ උපක්‍රමලේඛ (Subprograms)", "ICT", "💻"),
        QuestionSetInfo(8, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 08: පද්ධති සංවර්ධන ජීවන චක්‍රය (SDLC) සහ විශ්ලේෂණය", "ICT", "💻"),
        QuestionSetInfo(9, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 09: SDLC නිර්මාණය, පරීක්ෂාව, ස්ථාපනය සහ නඩත්තුව", "ICT", "💻"),
        QuestionSetInfo(10, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 10: අන්තර්ජාලය, WWW සහ වෙබ් ලිපින", "ICT", "💻"),
        QuestionSetInfo(11, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 11: අන්තර්ජාල ප්‍රොටෝකෝල, බ්‍රවුසර සහ සෙවුම් යන්ත්‍ර", "ICT", "💻"),
        QuestionSetInfo(12, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 12: විද්‍යුත් තැපෑල (Email) සහ සන්නිවේදන සේවා", "ICT", "💻"),
        QuestionSetInfo(13, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 13: බහුමාධ්‍ය මූලධර්ම සහ ඩිජිටල් ග්‍රැෆික්ස්", "ICT", "💻"),
        QuestionSetInfo(14, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 14: ශ්‍රව්‍ය, දෘශ්‍ය සහ සජීවීකරණ", "ICT", "💻"),
        QuestionSetInfo(15, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 15: වෙබ් අඩවි නිර්මාණය: HTML මූලික ව්‍යුහය සහ පෙළ", "ICT", "💻"),
        QuestionSetInfo(16, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 16: HTML ලැයිස්තු, අධිසබැඳි (Hyperlinks) සහ රූප", "ICT", "💻"),
        QuestionSetInfo(17, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 17: HTML වගු, ආකෘති පත්‍ර සහ CSS මූලිකාංග", "ICT", "💻"),
        QuestionSetInfo(18, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 18: ඊ-සමාජය: e-Government, e-Commerce සහ e-Learning", "ICT", "💻"),
        QuestionSetInfo(19, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 19: තොරතුරු ආරක්ෂාව, සයිබර් අපරාධ සහ නීතිමය ගැටලු", "ICT", "💻"),
        QuestionSetInfo(20, "11", "ICT 11 ශ්‍රේණිය - කාණ්ඩය 20: සදාචාරය, සෞඛ්‍ය බලපෑම් සහ හරිත පරිගණකකරණය", "ICT", "💻")
    )

    val questions: List<ShortAnswerQuestion> =
        IctG11ShortAnswerSets1To10.questions + IctG11ShortAnswerSets11To20.questions

    fun getSets(): List<QuestionSetInfo> = setsList

    fun getQuestionsForSet(setNumber: Int): List<ShortAnswerQuestion> {
        return questions.filter { it.setNumber == setNumber }
    }
}
