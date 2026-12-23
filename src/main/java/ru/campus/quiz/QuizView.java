package ru.campus.quiz;

import java.time.Instant;
import java.util.List;

public record QuizView(Long id, String title, Long moduleId, List<QuestionView> questions) {
    public record QuizSummary(Long id, String title, Long moduleId) {
        static QuizSummary from(Quiz quiz) {
            return new QuizSummary(quiz.getId(), quiz.getTitle(), quiz.getModule().getId());
        }
    }

    public record QuestionView(Long id, String text, List<OptionView> options) {
        static QuestionView from(Question question) {
            return new QuestionView(question.getId(), question.getText(), question.getOptions().stream()
                    .map(option -> new OptionView(option.getId(), option.getText())).toList());
        }
    }

    public record OptionView(Long id, String text) {
    }

    public record QuizResult(Long id, Long quizId, Long studentId, int score, int total, Instant takenAt) {
        static QuizResult from(QuizSubmission submission) {
            return new QuizResult(submission.getId(), submission.getQuiz().getId(), submission.getStudent().getId(),
                    submission.getScore(), submission.getTotal(), submission.getTakenAt());
        }
    }

    static QuizView from(Quiz quiz) {
        return new QuizView(quiz.getId(), quiz.getTitle(), quiz.getModule().getId(),
                quiz.getQuestions().stream().map(QuestionView::from).toList());
    }
}
