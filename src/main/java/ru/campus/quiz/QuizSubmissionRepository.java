package ru.campus.quiz;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizSubmissionRepository extends JpaRepository<QuizSubmission, Long> {
    boolean existsByQuizId(Long quizId);

    List<QuizSubmission> findByQuizIdOrderByIdDesc(Long quizId);

    List<QuizSubmission> findByStudentIdOrderByIdDesc(Long studentId);
}
