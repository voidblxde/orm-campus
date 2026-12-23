package ru.campus.learning;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {
    java.util.List<CourseReview> findByCourseIdOrderByIdDesc(Long courseId);
}
