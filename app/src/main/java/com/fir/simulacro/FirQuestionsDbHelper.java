package com.fir.simulacro;

import android.content.Context;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class FirQuestionsDbHelper {
    private final AppDatabaseHelper appDatabaseHelper;

    public FirQuestionsDbHelper(Context context) {
        this.appDatabaseHelper = new AppDatabaseHelper(context);
    }

    public List<QuestionRecord> loadAllQuestions() throws IOException {
        return mapQuestions(appDatabaseHelper.loadAllQuestions());
    }

    public List<QuestionRecord> loadAllQuestionsUnfiltered() throws IOException {
        return mapQuestions(appDatabaseHelper.loadAllQuestionsUnfiltered());
    }

    public List<QuestionRecord> loadAllQuestionsWithoutLegislation() throws IOException {
        return mapQuestions(appDatabaseHelper.loadAllQuestionsWithoutLegislation());
    }

    public List<QuestionRecord> loadQuestionsByStates(List<String> states) throws IOException {
        return mapQuestions(appDatabaseHelper.loadQuestionsByStates(states));
    }

    public List<QuestionRecord> loadQuestionsByTopic(String tema, String subtema, List<String> states, String texto) throws IOException {
        return mapQuestions(appDatabaseHelper.loadQuestionsByTopic(tema, subtema, states, texto));
    }

    public int countQuestionsByTopic(String tema, String subtema, List<String> states, String texto) throws IOException {
        return appDatabaseHelper.countQuestionsByTopic(tema, subtema, states, texto);
    }

    public List<String> getAvailableTemas() throws IOException {
        return appDatabaseHelper.getAvailableTemas();
    }

    public List<String> getAvailableSubtemas(String tema) throws IOException {
        return appDatabaseHelper.getAvailableSubtemas(tema);
    }

    private List<QuestionRecord> mapQuestions(List<AppDatabaseHelper.QuestionRecord> sourceQuestions) {
        List<QuestionRecord> questions = new ArrayList<>();
        for (AppDatabaseHelper.QuestionRecord question : sourceQuestions) {
            questions.add(new QuestionRecord(
                    question.comunidad,
                    question.year,
                    question.questionNumber,
                    question.statement,
                    question.options,
                    question.correctIndex
            ));
        }
        return questions;
    }

    public static class QuestionRecord {
        public final String comunidad;
        public final String year;
        public final String questionNumber;
        public final String statement;
        public final List<String> options;
        public final int correctIndex;

        public QuestionRecord(String comunidad, String year, String questionNumber, String statement, List<String> options, int correctIndex) {
            this.comunidad = comunidad;
            this.year = year;
            this.questionNumber = questionNumber;
            this.statement = statement;
            this.options = options;
            this.correctIndex = correctIndex;
        }
    }
}
