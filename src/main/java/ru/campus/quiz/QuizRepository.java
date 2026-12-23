package ru.campus.quiz;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    boolean existsByModuleId(Long moduleId);

    List<Quiz> findByModuleCourseIdOrderById(Long courseId);
}
