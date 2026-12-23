package ru.campus.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class QuizScorerTest {
    private final List<Question> questions = List.of(question(1, 10, 11), question(2, 20, 21));

    @Test
    void awardsOnePointPerCorrectAnswerRegardlessOfOrder() {
        assertThat(QuizScorer.score(questions, Map.of(2L, 20L, 1L, 11L))).isOne();
    }

    @Test
    void acceptsAllWrongAnswersAsZero() {
        assertThat(QuizScorer.score(questions, Map.of(1L, 11L, 2L, 21L))).isZero();
    }

    @Test
    void rejectsChoiceFromAnotherQuestion() {
        reject(Map.of(1L, 20L, 2L, 20L));
    }

    @Test
    void rejectsMissingAnswer() {
        reject(Map.of(1L, 10L));
    }

    @Test
    void rejectsUnknownQuestion() {
        reject(Map.of(1L, 10L, 3L, 20L));
    }

    private void reject(Map<Long, Long> answers) {
        assertThatThrownBy(() -> QuizScorer.score(questions, answers))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode().value()).isEqualTo(400));
    }

    private Question question(long id, long right, long wrong) {
        Question question = new Question();
        question.setId(id);
        AnswerOption correct = new AnswerOption();
        correct.setId(right);
        correct.setCorrect(true);
        AnswerOption incorrect = new AnswerOption();
        incorrect.setId(wrong);
        question.setOptions(List.of(correct, incorrect));
        return question;
    }
}
