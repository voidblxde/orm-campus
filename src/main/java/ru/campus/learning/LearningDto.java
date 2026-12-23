package ru.campus.learning;

import jakarta.validation.constraints.*;
import java.time.Instant;

final class LearningDto {
    private LearningDto() {}

    record StudentView(Long id, String name, String email) {}
    record EnrolledCourseView(Long id, String title) {}
    record EnrollmentView(Long id, Long courseId, Long studentId, Instant enrolledAt) {}

    record AssignmentRequest(
            @NotNull @Positive Long lessonId,
            @NotNull @Positive Long teacherId,
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 10000) String description,
            @NotNull @Positive Integer maxScore,
            @Future Instant dueDate) {}

    record AssignmentView(Long id, Long lessonId, String title, String description, int maxScore, Instant dueDate) {
        static AssignmentView of(Assignment a) {
            return new AssignmentView(a.getId(), a.getLesson().getId(), a.getTitle(), a.getDescription(),
                    a.getMaxScore(), a.getDueDate());
        }
    }

    record SubmissionRequest(@NotNull @Positive Long studentId, @NotBlank @Size(max = 10000) String content) {}
    record GradeRequest(@NotNull @Positive Long teacherId, @NotNull @PositiveOrZero Integer score,
                        @Size(max = 2000) String feedback) {}

    record SubmissionView(Long id, Long assignmentId, Long studentId, String content, Integer score, String feedback,
                          Instant submittedAt) {
        static SubmissionView of(Submission s) {
            return new SubmissionView(s.getId(), s.getAssignment().getId(), s.getStudent().getId(),
                    s.getContent(), s.getScore(), s.getFeedback(), s.getSubmittedAt());
        }
    }
}
