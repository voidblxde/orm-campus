package ru.campus.catalog;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

final class CatalogDto {
    private CatalogDto() {}

    record CourseRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 4000) String description,
            @NotNull @Positive Long teacherId,
            @NotNull @Positive Long categoryId,
            @Size(max = 100) Set<@NotNull @Positive Long> tagIds) {}

    record ModuleRequest(@NotNull @Positive Long courseId, @NotBlank @Size(max = 200) String title,
                         @NotNull @PositiveOrZero Integer orderIndex) {}

    record LessonRequest(@NotNull @Positive Long moduleId, @NotBlank @Size(max = 200) String title,
                         @NotBlank @Size(max = 50000) String content, Instant startsAt) {}

    record CourseTag(Long id, String name) {}

    record CourseView(Long id, String title, String description, Long teacherId, String teacherName,
                      Long categoryId, List<CourseTag> tags, @JsonInclude(NON_NULL) List<ModuleView> modules) {
        static CourseView summary(Course course) {
            return from(course, null);
        }

        static CourseView details(Course course) {
            return from(course, course.getModules().stream().map(ModuleView::nested).toList());
        }

        private static CourseView from(Course course, List<ModuleView> modules) {
            var tags = course.getTags().stream().map(t -> new CourseTag(t.getId(), t.getName())).toList();
            return new CourseView(course.getId(), course.getTitle(), course.getDescription(),
                    course.getTeacher().getId(), course.getTeacher().getName(),
                    course.getCategory().getId(), tags, modules);
        }
    }

    record ModuleView(Long id, String title, int orderIndex, @JsonInclude(NON_NULL) Long courseId,
                      @JsonInclude(NON_NULL) List<LessonView> lessons) {
        static ModuleView from(CourseModule module) {
            return new ModuleView(module.getId(), module.getTitle(), module.getOrderIndex(),
                    module.getCourse().getId(), null);
        }

        static ModuleView nested(CourseModule module) {
            return new ModuleView(module.getId(), module.getTitle(), module.getOrderIndex(), null,
                    module.getLessons().stream().map(l -> LessonView.from(l, null)).toList());
        }
    }

    record LessonView(Long id, String title, String content, Instant startsAt, @JsonInclude(NON_NULL) Long moduleId) {
        static LessonView from(Lesson lesson) {
            return from(lesson, lesson.getModule().getId());
        }

        private static LessonView from(Lesson lesson, Long moduleId) {
            return new LessonView(lesson.getId(), lesson.getTitle(), lesson.getContent(), lesson.getStartsAt(), moduleId);
        }
    }
}
