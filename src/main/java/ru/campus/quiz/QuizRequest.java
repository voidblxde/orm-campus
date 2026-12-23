package ru.campus.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public record QuizRequest(
        @NotNull @Positive Long teacherId,
        @NotNull @Positive Long moduleId,
        @NotBlank @Size(max = 200) String title,
        @NotNull @Size(min = 1, max = 100) List<@NotNull @Valid QuestionRequest> questions) {

    public record QuestionRequest(
            @NotBlank @Size(max = 2000) String text,
            @NotNull @Size(min = 2, max = 10) List<@NotNull @Valid OptionRequest> options) {
    }

    public record OptionRequest(@NotBlank @Size(max = 1000) String text, @NotNull Boolean correct) {
    }

    public record QuizAttempt(@NotNull @Positive Long studentId,
                              @NotNull @Size(min = 1, max = 100) Map<@NotNull @Positive Long, @NotNull @Positive Long> answers) {
    }

    void applyTo(Quiz quiz) {
        quiz.setTitle(title.strip());
        quiz.getQuestions().clear();
        for (QuestionRequest item : questions) {
            if (item.options().stream().filter(OptionRequest::correct).count() != 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "У каждого вопроса должен быть ровно один правильный ответ");
            }
            Question question = new Question();
            question.setQuiz(quiz);
            question.setText(item.text().strip());
            quiz.getQuestions().add(question);
            for (OptionRequest input : item.options()) {
                AnswerOption option = new AnswerOption();
                option.setQuestion(question);
                option.setText(input.text().strip());
                option.setCorrect(input.correct());
                question.getOptions().add(option);
            }
        }
    }
}
