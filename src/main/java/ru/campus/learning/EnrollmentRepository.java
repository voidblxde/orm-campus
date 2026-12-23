package ru.campus.learning;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    boolean existsByCourseIdAndStudentId(Long courseId, Long studentId);

    Optional<Enrollment> findByCourseIdAndStudentId(Long courseId, Long studentId);

    @EntityGraph(attributePaths = "student")
    List<Enrollment> findByCourseIdOrderById(Long courseId);

    @EntityGraph(attributePaths = "course")
    List<Enrollment> findByStudentIdOrderById(Long studentId);
}
