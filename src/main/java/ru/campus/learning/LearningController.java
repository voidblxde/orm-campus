package ru.campus.learning;

import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static ru.campus.learning.LearningDto.*;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
class LearningController {
    private final EnrollmentService enrollments;
    private final AssignmentService assignments;

    @PostMapping("/courses/{id}/enroll")
    @ResponseStatus(CREATED)
    EnrollmentView enroll(@PathVariable Long id, @RequestParam Long user) {
        return enrollments.enroll(id, user);
    }

    @DeleteMapping("/courses/{id}/enroll")
    @ResponseStatus(NO_CONTENT)
    void unenroll(@PathVariable Long id, @RequestParam Long user) {
        enrollments.unenroll(id, user);
    }

    @GetMapping("/courses/{id}/students")
    List<StudentView> students(@PathVariable Long id) {
        return enrollments.students(id);
    }

    @GetMapping("/users/{id}/courses")
    List<EnrolledCourseView> courses(@PathVariable Long id) {
        return enrollments.courses(id);
    }

    @GetMapping("/assignments")
    List<AssignmentView> list(@RequestParam(required = false) Long courseId) {
        return assignments.list(courseId);
    }

    @GetMapping("/assignments/{id}")
    AssignmentView get(@PathVariable Long id) {
        return assignments.get(id);
    }

    @PostMapping("/assignments")
    @ResponseStatus(CREATED)
    AssignmentView create(@Valid @RequestBody AssignmentRequest request) {
        return assignments.create(request);
    }

    @PutMapping("/assignments/{id}")
    AssignmentView update(@PathVariable Long id, @Valid @RequestBody AssignmentRequest request) {
        return assignments.update(id, request);
    }

    @DeleteMapping("/assignments/{id}")
    @ResponseStatus(NO_CONTENT)
    void delete(@PathVariable Long id, @RequestParam Long teacherId) {
        assignments.delete(id, teacherId);
    }

    @PostMapping("/assignments/{id}/submit")
    @ResponseStatus(CREATED)
    SubmissionView submit(@PathVariable Long id, @Valid @RequestBody SubmissionRequest request) {
        return assignments.submit(id, request);
    }

    @GetMapping("/assignments/{id}/submissions")
    List<SubmissionView> byAssignment(@PathVariable Long id) {
        return assignments.byAssignment(id);
    }

    @GetMapping("/users/{id}/submissions")
    List<SubmissionView> byStudent(@PathVariable Long id) {
        return assignments.byStudent(id);
    }

    @PatchMapping("/submissions/{id}/grade")
    SubmissionView grade(@PathVariable Long id, @Valid @RequestBody GradeRequest request) {
        return assignments.grade(id, request);
    }
}
