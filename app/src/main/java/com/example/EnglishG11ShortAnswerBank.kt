package com.example

object EnglishG11ShortAnswerBank {
    private val setsList = listOf(
        QuestionSetInfo(1, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 01: Past Perfect & Sequencing Actions", "English", "🇬🇧"),
        QuestionSetInfo(2, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 02: Future Continuous & Future Perfect", "English", "🇬🇧"),
        QuestionSetInfo(3, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 03: Advanced Passive Voice Constructions", "English", "🇬🇧"),
        QuestionSetInfo(4, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 04: Reported Speech with Questions & Requests", "English", "🇬🇧"),
        QuestionSetInfo(5, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 05: Third Conditional & Mixed Conditionals", "English", "🇬🇧"),
        QuestionSetInfo(6, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 06: Phrasal Verbs in Daily Communication", "English", "🇬🇧"),
        QuestionSetInfo(7, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 07: Gerunds and Infinitives", "English", "🇬🇧"),
        QuestionSetInfo(8, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 08: Subject-Verb Concord Advanced Rules", "English", "🇬🇧"),
        QuestionSetInfo(9, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 09: Complex Sentence Connectors (Although, Despite)", "English", "🇬🇧"),
        QuestionSetInfo(10, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 10: Adverbial Clauses of Reason and Concession", "English", "🇬🇧"),
        QuestionSetInfo(11, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 11: Prefixed & Suffixed Vocabulary Expansion", "English", "🇬🇧"),
        QuestionSetInfo(12, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 12: Idioms and Figurative Expressions", "English", "🇬🇧"),
        QuestionSetInfo(13, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 13: Formal Letters to Authorities & Editors", "English", "🇬🇧"),
        QuestionSetInfo(14, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 14: Professional Articles for School Magazines", "English", "🇬🇧"),
        QuestionSetInfo(15, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 15: Analytical Essay Frameworks", "English", "🇬🇧"),
        QuestionSetInfo(16, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 16: Speech Writing for Morning Assembly", "English", "🇬🇧"),
        QuestionSetInfo(17, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 17: Data Interpretation (Line & Bar Graphs)", "English", "🇬🇧"),
        QuestionSetInfo(18, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 18: Reading Comprehension & Critical Inferences", "English", "🇬🇧"),
        QuestionSetInfo(19, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 19: Cloze Passage Contextual Clues", "English", "🇬🇧"),
        QuestionSetInfo(20, "11", "ඉංග්‍රීසි 11 ශ්‍රේණිය - කාණ්ඩය 20: Dialogues & Conversational Etiquette", "English", "🇬🇧")
    )

    val questions: List<ShortAnswerQuestion> =
        EnglishG11ShortAnswerSets1To10.questions + EnglishG11ShortAnswerSets11To20.questions

    fun getSets(): List<QuestionSetInfo> = setsList

    fun getQuestionsForSet(setNumber: Int): List<ShortAnswerQuestion> {
        return questions.filter { it.setNumber == setNumber }
    }
}
