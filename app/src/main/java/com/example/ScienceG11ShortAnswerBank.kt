package com.example

/**
 * Master Curated Repository for Grade 11 Science Short Answer Assessment.
 * Combines 20 Sets (200 Questions total), strictly adhering to Grade 11 syllabus.
 */
object ScienceG11ShortAnswerBank {

  fun getSets(): List<QuestionSetInfo> {
    return ScienceG11ShortAnswerSets1To10.sets + ScienceG11ShortAnswerSets11To20.sets
  }

  fun getAllQuestions(): List<ShortAnswerQuestion> {
    return ScienceG11ShortAnswerSets1To10.questions + ScienceG11ShortAnswerSets11To20.questions
  }

  fun getQuestionsForSet(setNumber: Int): List<ShortAnswerQuestion> {
    return if (setNumber in 1..10) {
      ScienceG11ShortAnswerSets1To10.questions.filter { it.setNumber == setNumber }
    } else {
      ScienceG11ShortAnswerSets11To20.questions.filter { it.setNumber == setNumber }
    }
  }
}
