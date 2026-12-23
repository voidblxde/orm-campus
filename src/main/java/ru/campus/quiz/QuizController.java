package ru.campus.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.campus.quiz.QuizRequest.QuizAttempt;
import ru.campus.quiz.QuizView.QuizResult;
import ru.campus.quiz.QuizView.QuizSummary;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class QuizController {
    private final QuizService service;

    @GetMapping("/quizzes")
    public List<QuizSummary> list(@RequestParam(required = false) @Positive Long courseId) {
        return service.list(courseId);
    }

    @GetMapping("/quizzes/{id}")
    public QuizView get(@PathVariable @Positive Long id) {
        return service.get(id);
    }

    @PostMapping("/quizzes")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizView create(@Valid @RequestBody QuizRequest request) {
        return service.create(request);
    }

    @PutMapping("/quizzes/{id}")
    public QuizView replace(@PathVariable @Positive Long id, @Valid @RequestBody QuizRequest request) {
        return service.replace(id, request);
    }

    @DeleteMapping("/quizzes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Positive Long id, @RequestParam @Positive Long teacherId) {
        service.delete(id, teacherId);
    }

    @PostMapping("/quizzes/{id}/submit")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizResult submit(@PathVariable @Positive Long id, @Valid @RequestBody QuizAttempt attempt) {
        return service.submit(id, attempt);
    }

    @GetMapping("/quizzes/{id}/results")
    public List<QuizResult> results(@PathVariable @Positive Long id) {
        return service.forQuiz(id);
    }

    @GetMapping("/users/{id}/quiz-results")
    public List<QuizResult> history(@PathVariable @Positive Long id) {
        return service.forUser(id);
    }
}
