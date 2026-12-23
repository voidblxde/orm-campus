package ru.campus.learning;

import static org.springframework.http.HttpStatus.*;
import static ru.campus.learning.LearningDto.*;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.campus.catalog.CourseRepository;
import ru.campus.people.Role;
import ru.campus.people.UserRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class EnrollmentService {
    private final CourseRepository courses;
    private final UserRepository users;
    private final EnrollmentRepository enrollments;

    @Transactional
    public EnrollmentView enroll(Long courseId, Long studentId) {
        var student = users.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Пользователь не найден"));
        if (student.getRole() != Role.STUDENT) {
            throw new ResponseStatusException(FORBIDDEN, "Записаться на курс может только студент");
        }
        var course = courses.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Курс не найден"));
        if (enrollments.existsByCourseIdAndStudentId(courseId, studentId)) {
            throw new ResponseStatusException(CONFLICT, "Студент уже записан на этот курс");
        }
        Enrollment enrollment = new Enrollment();
        enrollment.setCourse(course);
        enrollment.setStudent(student);
        enrollments.save(enrollment);
        return new EnrollmentView(enrollment.getId(), courseId, studentId, enrollment.getEnrolledAt());
    }

    @Transactional
    public void unenroll(Long courseId, Long studentId) {
        Enrollment enrollment = enrollments.findByCourseIdAndStudentId(courseId, studentId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Запись на курс не найдена"));
        enrollments.delete(enrollment);
    }

    public List<StudentView> students(Long courseId) {
        if (!courses.existsById(courseId)) {
            throw new ResponseStatusException(NOT_FOUND, "Курс не найден");
        }
        return enrollments.findByCourseIdOrderById(courseId).stream().map(Enrollment::getStudent)
                .map(s -> new StudentView(s.getId(), s.getName(), s.getEmail())).toList();
    }

    public List<EnrolledCourseView> courses(Long studentId) {
        if (!users.existsById(studentId)) {
            throw new ResponseStatusException(NOT_FOUND, "Пользователь не найден");
        }
        return enrollments.findByStudentIdOrderById(studentId).stream().map(Enrollment::getCourse)
                .map(c -> new EnrolledCourseView(c.getId(), c.getTitle())).toList();
    }
}
