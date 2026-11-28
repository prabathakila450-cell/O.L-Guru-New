package com.example

object HistoryG11ShortAnswerBank {
    private val allQuestions: List<ShortAnswerQuestion> by lazy {
        HistoryG11ShortAnswerSets1To10.questions + HistoryG11ShortAnswerSets11To20.questions
    }

    fun getSets(): List<QuestionSetInfo> {
        val topicTitles = listOf(
            "කාර්මික විප්ලවය සහ එහි බලපෑම",
            "ප්‍රංශ විප්ලවය සහ යුරෝපීය පෙරළි",
            "පළමුවන ලෝක යුද්ධය",
            "දෙවන ලෝක යුද්ධය",
            "එක්සත් ජාතීන්ගේ සංවිධානය සහ සීතල යුද්ධය",
            "19 වන සියවසේ ලංකාවේ සමාජ ආර්ථිකය",
            "උඩරට ගිවිසුම සහ 1818 අරගලය",
            "කෝල්බෲක්-කැමරන් ප්‍රතිසංස්කරණ",
            "ආගමික හා ජාතික පුනර්ජීවනය",
            "ව්‍යවස්ථාදායක සභා සහ කම්කරු ව්‍යාපාරය",
            "ඩොනමෝර් ආණ්ඩුක්‍රමය",
            "නිදහස් අධ්‍යාපනය",
            "සෝල්බරි ආණ්ඩුක්‍රමය සහ 1948 නිදහස",
            "ඩී.එස්. සේනානායක යුගය",
            "1956 සමාජ හා දේශපාලන පරිවර්තනය",
            "1972 පළමු ජනරජ ආණ්ඩුක්‍රමය",
            "1978 ආණ්ඩුක්‍රමය",
            "සමකාලීන සංවර්ධන අභියෝග",
            "ගෝලීයකරණය සහ මෑතකාලීන ප්‍රවණතා",
            "උරුමයන් සංරක්ෂණය සහ අනාගතය"
        )

        return (1..20).map { setNum ->
            val title = topicTitles.getOrElse(setNum - 1) { "විෂය ඒකකය $setNum" }
            QuestionSetInfo(
                setNumber = setNum,
                grade = "11",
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
        // Fallback generator if needed
        return emptyList()
    }
}
