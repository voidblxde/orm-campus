package ru.campus.catalog;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {
    @EntityGraph(attributePaths = {"teacher", "tags"})
    List<Course> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = {"teacher", "tags"})
    Optional<Course> findWithTagsById(Long id);
}
