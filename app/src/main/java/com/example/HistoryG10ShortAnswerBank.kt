package com.example

object HistoryG10ShortAnswerBank {
    private val allQuestions: List<ShortAnswerQuestion> by lazy {
        HistoryG10ShortAnswerSets1To10.questions + HistoryG10ShortAnswerSets11To20.questions
    }

    fun getSets(): List<QuestionSetInfo> {
        val topicTitles = listOf(
            "මූලාශ්‍ර සහ ප්‍රාග් ඓතිහාසික යුගය",
            "මුල් ජනාවාස සහ ග්‍රාමීය ආර්ථිකය",
            "රජරට ශිෂ්ටාචාරයේ ආරම්භය",
            "බුදුදහම පැමිණීම සහ සමාජ බලපෑම",
            "වාරි ශිෂ්ටාචාරය සහ වැව් තාක්ෂණය",
            "අනුරාධපුර යුගයේ රජවරු සහ ආක්‍රමණ",
            "අනුරාධපුර යුගයේ බිඳවැටීම",
            "පොළොන්නරු රාජධානිය",
            "දඹදෙණිය සහ යාපහුව යුග",
            "කුරුණෑගල, ගම්පොළ සහ කෝට්ටේ යුග",
            "පෘතුගීසි යුගය",
            "පෘතුගීසි පාලනය හා ප්‍රතිඵල",
            "ලන්දේසි පාලනය සහ ආර්ථිකය",
            "උඩරට රාජධානිය සහ නායක්කර් වංශය",
            "බ්‍රිතාන්‍ය ආධිපත්‍යය සහ 1815 ගිවිසුම",
            "1818 ඌව වෙල්ලස්ස අරගලය",
            "කෝල්බෲක්-කැමරන් ප්‍රතිසංස්කරණ",
            "1848 මාතලේ නිදහස් සටන",
            "ආගමික හා ජාතික පුනර්ජීවනය",
            "නිදහස් අරගලයට මංපෙත්"
        )

        return (1..20).map { setNum ->
            val title = topicTitles.getOrElse(setNum - 1) { "විෂය ඒකකය $setNum" }
            QuestionSetInfo(
                setNumber = setNum,
                grade = "10",
                titleSinhala = "කාණ්ඩය ${String.format("%02d", setNum)}: $title",
                subject = "ඉතිහාසය",
                icon = "🏛️"
            )
        }
    }

    fun getQuestionsForSet(setNumber: Int): List<ShortAnswerQuestion> {
        val filtered = allQuestions.filter { it.setNumber == setNumber }
        if (filtered.isNotEmpty()) {
            return filtered.take(10)
        }
        return emptyList()
    }
}
