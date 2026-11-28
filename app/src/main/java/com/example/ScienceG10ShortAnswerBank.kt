package com.example

/**
 * Master Curated Repository for Grade 10 Science Short Answer Assessment.
 * Combines 20 Sets (200 Questions total), strictly adhering to Grade 10 Science syllabus.
 */
object ScienceG10ShortAnswerBank {

  fun getSets(): List<QuestionSetInfo> {
    return ScienceG10ShortAnswerSets1To10.sets + ScienceG10ShortAnswerSets11To20.sets
  }

  fun getAllQuestions(): List<ShortAnswerQuestion> {
    return ScienceG10ShortAnswerSets1To10.questions + ScienceG10ShortAnswerSets11To20.questions
  }

  fun getQuestionsForSet(setNumber: Int): List<ShortAnswerQuestion> {
    return if (setNumber in 1..10) {
      ScienceG10ShortAnswerSets1To10.questions.filter { it.setNumber == setNumber }
    } else {
      ScienceG10ShortAnswerSets11To20.questions.filter { it.setNumber == setNumber }
    }
  }
}
