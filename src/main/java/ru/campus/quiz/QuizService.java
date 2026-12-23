package ru.campus.quiz;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.campus.catalog.CourseModule;
import ru.campus.catalog.CourseModuleRepository;
import ru.campus.learning.EnrollmentRepository;
import ru.campus.people.Role;
import ru.campus.people.User;
import ru.campus.people.UserRepository;
import ru.campus.quiz.QuizRequest.QuizAttempt;
import ru.campus.quiz.QuizView.QuizResult;
import ru.campus.quiz.QuizView.QuizSummary;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuizService {
    private final QuizRepository quizzes;
    private final CourseModuleRepository modules;
    private final QuizSubmissionRepository results;
    private final EnrollmentRepository enrollments;
    private final UserRepository users;

    public List<QuizSummary> list(Long courseId) {
        List<Quiz> items = courseId == null ? quizzes.findAll(Sort.by("id"))
                : quizzes.findByModuleCourseIdOrderById(courseId);
        return items.stream().map(QuizSummary::from).toList();
    }

    public QuizView get(Long id) {
        return QuizView.from(requireQuiz(id));
    }

    @Transactional
    public QuizView create(QuizRequest request) {
        CourseModule module = modules.findById(request.moduleId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Модуль не найден"));
        checkOwner(module, request.teacherId());
        if (quizzes.existsByModuleId(module.getId())) {
            throw new ResponseStatusException(CONFLICT, "В модуле уже есть тест");
        }
        Quiz quiz = new Quiz();
        quiz.setModule(module);
        request.applyTo(quiz);
        return QuizView.from(quizzes.saveAndFlush(quiz));
    }

    @Transactional
    public QuizView replace(Long id, QuizRequest request) {
        Quiz quiz = requireQuiz(id);
        checkOwner(quiz.getModule(), request.teacherId());
        if (!quiz.getModule().getId().equals(request.moduleId())) {
            throw new ResponseStatusException(BAD_REQUEST, "Нельзя перенести тест в другой модуль");
        }
        request.applyTo(quiz);
        quizzes.flush();
        return QuizView.from(quiz);
    }

    @Transactional
    public void delete(Long id, Long teacherId) {
        Quiz quiz = requireQuiz(id);
        checkOwner(quiz.getModule(), teacherId);
        if (results.existsByQuizId(id)) {
            throw new ResponseStatusException(CONFLICT, "Нельзя удалить тест с результатами");
        }
        quizzes.delete(quiz);
    }

    @Transactional
    public QuizResult submit(Long id, QuizAttempt attempt) {
        Quiz quiz = requireQuiz(id);
        User student = requireUser(attempt.studentId());
        Long courseId = quiz.getModule().getCourse().getId();
        if (student.getRole() != Role.STUDENT || !enrollments.existsByCourseIdAndStudentId(courseId, student.getId())) {
            throw new ResponseStatusException(FORBIDDEN, "Пройти тест может только студент, записанный на курс");
        }
        QuizSubmission result = new QuizSubmission();
        result.setStudent(student);
        result.setQuiz(quiz);
        result.setScore(QuizScorer.score(quiz.getQuestions(), attempt.answers()));
        result.setTotal(quiz.getQuestions().size());
        result.setTakenAt(Instant.now());
        return QuizResult.from(results.save(result));
    }

    public List<QuizResult> forQuiz(Long id) {
        requireQuiz(id);
        return results.findByQuizIdOrderByIdDesc(id).stream().map(QuizResult::from).toList();
    }

    public List<QuizResult> forUser(Long id) {
        requireUser(id);
        return results.findByStudentIdOrderByIdDesc(id).stream().map(QuizResult::from).toList();
    }

    private Quiz requireQuiz(Long id) {
        return quizzes.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Тест не найден"));
    }

    private User requireUser(Long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Пользователь не найден"));
    }

    private void checkOwner(CourseModule module, Long teacherId) {
        if (!module.getCourse().getTeacher().getId().equals(teacherId)) {
            throw new ResponseStatusException(FORBIDDEN, "Управлять тестом может только преподаватель курса");
        }
    }
}
