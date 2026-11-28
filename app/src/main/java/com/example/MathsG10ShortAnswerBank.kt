package com.example

/**
 * Master Curated Repository for Grade 10 Mathematics Short Answer Assessment.
 * Combines 20 Sets (200 Questions total), strictly adhering to Grade 10 Mathematics syllabus.
 */
object MathsG10ShortAnswerBank {

  fun getSets(): List<QuestionSetInfo> {
    return MathsG10ShortAnswerSets1To10.sets + MathsG10ShortAnswerSets11To20.sets
  }

  fun getAllQuestions(): List<ShortAnswerQuestion> {
    return MathsG10ShortAnswerSets1To10.questions + MathsG10ShortAnswerSets11To20.questions
  }

  fun getQuestionsForSet(setNumber: Int): List<ShortAnswerQuestion> {
    return if (setNumber in 1..10) {
      MathsG10ShortAnswerSets1To10.questions.filter { it.setNumber == setNumber }
    } else {
      MathsG10ShortAnswerSets11To20.questions.filter { it.setNumber == setNumber }
    }
  }
}
