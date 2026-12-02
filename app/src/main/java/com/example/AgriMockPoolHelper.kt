package com.example

/**
 * Agriculture Science (කෘෂි විද්‍යාව) Live Exam Hall Pool Helper.
 * Delegates strictly to the curated, 10-domain AgriLiveExamQuestionBank so every
 * paper serves authentic Sri Lankan O/L Agriculture MCQs in pure Sinhala with
 * zero synthetic templates or cross-subject leakage.
 */
object AgriMockPoolHelper {

  fun getQuestion(grade: String, term: Int, paperIdx: Int, qNum: Int): MockExamQuestion {
    return AgriLiveExamQuestionBank.getQuestion(grade, term, paperIdx, qNum)
  }
}
