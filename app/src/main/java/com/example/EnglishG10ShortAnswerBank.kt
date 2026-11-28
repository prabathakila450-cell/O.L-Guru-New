package com.example

object EnglishG10ShortAnswerBank {
    private val setsList = listOf(
        QuestionSetInfo(1, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 01: Simple Present & Daily Routines", "English", "🇬🇧"),
        QuestionSetInfo(2, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 02: Present Continuous & Active Moments", "English", "🇬🇧"),
        QuestionSetInfo(3, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 03: Simple Past & Historical Events", "English", "🇬🇧"),
        QuestionSetInfo(4, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 04: Past Continuous & Narratives", "English", "🇬🇧"),
        QuestionSetInfo(5, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 05: Present Perfect & Experiences", "English", "🇬🇧"),
        QuestionSetInfo(6, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 06: Future Forms (Will & Going to)", "English", "🇬🇧"),
        QuestionSetInfo(7, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 07: Active to Passive Voice", "English", "🇬🇧"),
        QuestionSetInfo(8, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 08: Direct and Indirect Speech", "English", "🇬🇧"),
        QuestionSetInfo(9, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 09: Conditional Clauses (Types 0, 1, 2)", "English", "🇬🇧"),
        QuestionSetInfo(10, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 10: Prepositions of Time and Place", "English", "🇬🇧"),
        QuestionSetInfo(11, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 11: Subject-Verb Concord Rules", "English", "🇬🇧"),
        QuestionSetInfo(12, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 12: Relative Pronouns (Who, Which, That)", "English", "🇬🇧"),
        QuestionSetInfo(13, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 13: Modal Auxiliaries (Can, Must, Should)", "English", "🇬🇧"),
        QuestionSetInfo(14, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 14: Conjunctions and Sentence Connectors", "English", "🇬🇧"),
        QuestionSetInfo(15, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 15: Adjectives and Degrees of Comparison", "English", "🇬🇧"),
        QuestionSetInfo(16, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 16: Adverbs and Word Formation", "English", "🇬🇧"),
        QuestionSetInfo(17, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 17: Formal Letter Vocabulary & Format", "English", "🇬🇧"),
        QuestionSetInfo(18, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 18: Informal Letters and Invitations", "English", "🇬🇧"),
        QuestionSetInfo(19, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 19: Notices, Notes and Announcements", "English", "🇬🇧"),
        QuestionSetInfo(20, "10", "ඉංග්‍රීසි 10 ශ්‍රේණිය - කාණ්ඩය 20: Bar Charts & Pie Chart Descriptions", "English", "🇬🇧")
    )

    val questions: List<ShortAnswerQuestion> =
        EnglishG10ShortAnswerSets1To10.questions + EnglishG10ShortAnswerSets11To20.questions

    fun getSets(): List<QuestionSetInfo> = setsList

    fun getQuestionsForSet(setNumber: Int): List<ShortAnswerQuestion> {
        return questions.filter { it.setNumber == setNumber }
    }
}
