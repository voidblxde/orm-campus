package ru.campus.quiz;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class QuizScorer {
    private QuizScorer() {
    }

    static int score(List<Question> questions, Map<Long, Long> answers) {
        if (answers.size() != questions.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Нужен один ответ на каждый вопрос");
        }
        int score = 0;
        for (Question question : questions) {
            Long choice = answers.get(question.getId());
            AnswerOption selected = question.getOptions().stream()
                    .filter(option -> option.getId().equals(choice))
                    .findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Укажите вариант ответа для вопроса №" + question.getId()));
            if (selected.isCorrect()) {
                score++;
            }
        }
        return score;
    }
}
