package ru.campus.learning;

import static org.springframework.http.HttpStatus.*;
import static ru.campus.learning.LearningDto.*;

import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.campus.catalog.Lesson;
import ru.campus.catalog.LessonRepository;
import ru.campus.people.UserRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class AssignmentService {
    private final AssignmentRepository assignments;
    private final LessonRepository lessons;
    private final SubmissionRepository submissions;
    private final EnrollmentRepository enrollments;
    private final UserRepository users;

    public List<AssignmentView> list(Long courseId) {
        var result = courseId == null ? assignments.findAll(Sort.by("id"))
                : assignments.findByLessonModuleCourseIdOrderById(courseId);
        return result.stream().map(AssignmentView::of).toList();
    }

    public AssignmentView get(Long id) {
        return AssignmentView.of(find(id));
    }

    @Transactional
    public AssignmentView create(AssignmentRequest request) {
        Lesson lesson = lessons.findById(request.lessonId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Урок не найден"));
        checkOwner(lesson, request.teacherId());
        Assignment assignment = new Assignment();
        assignment.setLesson(lesson);
        apply(assignment, request);
        return AssignmentView.of(assignments.save(assignment));
    }

    @Transactional
    public AssignmentView update(Long id, AssignmentRequest request) {
        Assignment assignment = find(id);
        checkOwner(assignment.getLesson(), request.teacherId());
        if (!assignment.getLesson().getId().equals(request.lessonId())) {
            throw new ResponseStatusException(CONFLICT, "Нельзя перенести задание на другой урок");
        }
        if (assignment.getMaxScore() != request.maxScore() && submissions.existsByAssignmentId(id)) {
            throw new ResponseStatusException(CONFLICT, "После сдачи решений нельзя менять шкалу оценивания");
        }
        apply(assignment, request);
        return AssignmentView.of(assignment);
    }

    private void apply(Assignment assignment, AssignmentRequest request) {
        assignment.setTitle(request.title().strip());
        assignment.setDescription(request.description());
        assignment.setMaxScore(request.maxScore());
        assignment.setDueDate(request.dueDate());
    }

    @Transactional
    public void delete(Long id, Long teacherId) {
        Assignment assignment = find(id);
        checkOwner(assignment.getLesson(), teacherId);
        if (submissions.existsByAssignmentId(id)) {
            throw new ResponseStatusException(CONFLICT, "Нельзя удалить задание с решениями");
        }
        assignments.delete(assignment);
    }

    @Transactional
    public SubmissionView submit(Long id, SubmissionRequest request) {
        Assignment assignment = find(id);
        Long courseId = assignment.getLesson().getModule().getCourse().getId();
        Enrollment enrollment = enrollments.findByCourseIdAndStudentId(courseId, request.studentId())
                .orElseThrow(() -> new ResponseStatusException(FORBIDDEN, "Сначала запишитесь на курс"));
        if (submissions.existsByAssignmentIdAndStudentId(id, request.studentId())) {
            throw new ResponseStatusException(CONFLICT, "Решение уже отправлено");
        }
        if (assignment.getDueDate() != null && !Instant.now().isBefore(assignment.getDueDate())) {
            throw new ResponseStatusException(CONFLICT, "Срок сдачи задания истёк");
        }
        Submission submission = new Submission();
        submission.setAssignment(assignment);
        submission.setStudent(enrollment.getStudent());
        submission.setContent(request.content());
        return SubmissionView.of(submissions.save(submission));
    }

    @Transactional
    public SubmissionView grade(Long id, GradeRequest request) {
        Submission submission = submissions.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Решение не найдено"));
        Assignment assignment = submission.getAssignment();
        checkOwner(assignment.getLesson(), request.teacherId());
        if (request.score() > assignment.getMaxScore()) {
            throw new ResponseStatusException(BAD_REQUEST, "Максимальный балл: " + assignment.getMaxScore());
        }
        submission.setScore(request.score());
        submission.setFeedback(request.feedback());
        return SubmissionView.of(submission);
    }

    public List<SubmissionView> byAssignment(Long id) {
        find(id);
        return submissions.findByAssignmentIdOrderById(id).stream().map(SubmissionView::of).toList();
    }

    public List<SubmissionView> byStudent(Long id) {
        if (!users.existsById(id)) {
            throw new ResponseStatusException(NOT_FOUND, "Пользователь не найден");
        }
        return submissions.findByStudentIdOrderById(id).stream().map(SubmissionView::of).toList();
    }

    private Assignment find(Long id) {
        return assignments.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Задание не найдено"));
    }

    private void checkOwner(Lesson lesson, Long teacherId) {
        if (!lesson.getModule().getCourse().getTeacher().getId().equals(teacherId)) {
            throw new ResponseStatusException(FORBIDDEN, "Нужен преподаватель этого курса");
        }
    }
}
