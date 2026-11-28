package com.example

/**
 * Master Curated Repository for Grade 11 Mathematics Short Answer Assessment.
 * Combines 20 Sets (200 Questions total), strictly adhering to Grade 11 Mathematics syllabus.
 */
object MathsG11ShortAnswerBank {

  fun getSets(): List<QuestionSetInfo> {
    return MathsG11ShortAnswerSets1To10.sets + MathsG11ShortAnswerSets11To20.sets
  }

  fun getAllQuestions(): List<ShortAnswerQuestion> {
    return MathsG11ShortAnswerSets1To10.questions + MathsG11ShortAnswerSets11To20.questions
  }

  fun getQuestionsForSet(setNumber: Int): List<ShortAnswerQuestion> {
    return if (setNumber in 1..10) {
      MathsG11ShortAnswerSets1To10.questions.filter { it.setNumber == setNumber }
    } else {
      MathsG11ShortAnswerSets11To20.questions.filter { it.setNumber == setNumber }
    }
  }
}
