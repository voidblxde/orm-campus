package ru.campus.learning;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.campus.catalog.CourseRepository;
import ru.campus.learning.ReviewController.Review;
import ru.campus.learning.ReviewController.ReviewInput;

import static org.springframework.http.HttpStatus.*;

@Service
@RequiredArgsConstructor
class ReviewService {
    private final EnrollmentRepository enrollments;
    private final CourseRepository courses;
    private final CourseReviewRepository reviews;

    @Transactional(readOnly = true)
    public List<Review> list(Long courseId) {
        if (!courses.existsById(courseId)) {
            throw new ResponseStatusException(NOT_FOUND, "Курс не найден");
        }
        return reviews.findByCourseIdOrderByIdDesc(courseId).stream().map(Review::from).toList();
    }

    @Transactional
    public Review create(Long courseId, ReviewInput input) {
        Enrollment enrollment = enrollments.findByCourseIdAndStudentId(courseId, input.studentId())
                .orElseThrow(() -> new ResponseStatusException(FORBIDDEN, "Сначала запишитесь на курс"));
        CourseReview review = new CourseReview();
        review.setStudent(enrollment.getStudent());
        review.setCourse(enrollment.getCourse());
        review.setRating(input.rating());
        review.setComment(input.comment());
        return Review.from(reviews.save(review));
    }
}
