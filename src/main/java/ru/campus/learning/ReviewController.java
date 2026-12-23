package ru.campus.learning;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/courses/{id}/reviews")
@RequiredArgsConstructor
class ReviewController {
    private final ReviewService service;

    record ReviewInput(@Positive @NotNull Long studentId, @Min(1) @Max(5) @NotNull Integer rating,
                       @Size(max = 2000) String comment) {}

    record Review(Long id, Long studentId, int rating, String comment) {
        static Review from(CourseReview review) {
            return new Review(review.getId(), review.getStudent().getId(), review.getRating(), review.getComment());
        }
    }

    @GetMapping
    List<Review> list(@PathVariable Long id) {
        return service.list(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Review create(@PathVariable Long id, @Valid @RequestBody ReviewInput input) {
        return service.create(id, input);
    }
}
