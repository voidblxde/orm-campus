package ru.campus.catalog;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.campus.catalog.CatalogDto.*;
import ru.campus.people.CategoryRepository;
import ru.campus.people.Role;
import ru.campus.people.TagRepository;
import ru.campus.people.UserRepository;

import java.util.List;
import java.util.Set;

import static org.springframework.http.HttpStatus.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogService {
    private final CourseRepository courses;
    private final CourseModuleRepository modules;
    private final LessonRepository lessons;
    private final CategoryRepository categories;
    private final UserRepository users;
    private final TagRepository tags;

    public List<CourseView> courses() {
        return courses.findAllByOrderByIdAsc().stream().map(CourseView::summary).toList();
    }

    public CourseView course(Long id) {
        return courses.findWithTagsById(id).map(CourseView::details)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Курс не найден"));
    }

    @Transactional
    public CourseView saveCourse(Long id, CourseRequest request) {
        var course = id == null ? new Course() : require(courses, id, "Курс");
        var teacher = require(users, request.teacherId(), "Преподаватель");
        if (teacher.getRole() != Role.TEACHER) {
            throw new ResponseStatusException(BAD_REQUEST, "Курс может вести только преподаватель");
        }
        var category = categories.findById(request.categoryId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Категория не найдена"));
        Set<Long> ids = request.tagIds() == null ? Set.of() : request.tagIds();
        var selected = tags.findAllById(ids);
        if (selected.size() != ids.size()) {
            throw new ResponseStatusException(NOT_FOUND, "Один из тегов не найден");
        }
        course.setTitle(request.title().strip());
        course.setDescription(request.description());
        course.setTeacher(teacher);
        course.setCategory(category);
        course.getTags().clear();
        course.getTags().addAll(selected);
        return CourseView.summary(courses.save(course));
    }

    @Transactional
    public void deleteCourse(Long id) {
        courses.delete(require(courses, id, "Курс"));
        courses.flush();
    }

    public List<ModuleView> modules() {
        return modules.findAll(Sort.by("course.id", "orderIndex")).stream().map(ModuleView::from).toList();
    }

    public ModuleView module(Long id) {
        return ModuleView.from(require(modules, id, "Модуль"));
    }

    @Transactional
    public ModuleView saveModule(Long id, ModuleRequest request) {
        var module = id == null ? new CourseModule() : require(modules, id, "Модуль");
        if (id == null) {
            module.setCourse(require(courses, request.courseId(), "Курс"));
        } else if (!module.getCourse().getId().equals(request.courseId())) {
            throw new ResponseStatusException(CONFLICT, "Нельзя перенести модуль в другой курс");
        }
        module.setTitle(request.title().strip());
        module.setOrderIndex(request.orderIndex());
        return ModuleView.from(modules.saveAndFlush(module));
    }

    @Transactional
    public void deleteModule(Long id) {
        modules.delete(require(modules, id, "Модуль"));
        modules.flush();
    }

    public List<LessonView> lessons() {
        return lessons.findAll(Sort.by("module.id", "startsAt", "id")).stream().map(LessonView::from).toList();
    }

    public LessonView lesson(Long id) {
        return LessonView.from(require(lessons, id, "Урок"));
    }

    @Transactional
    public LessonView saveLesson(Long id, LessonRequest request) {
        var lesson = id == null ? new Lesson() : require(lessons, id, "Урок");
        if (id == null) {
            lesson.setModule(require(modules, request.moduleId(), "Модуль"));
        } else if (!lesson.getModule().getId().equals(request.moduleId())) {
            throw new ResponseStatusException(CONFLICT, "Нельзя перенести урок в другой модуль");
        }
        lesson.setTitle(request.title().strip());
        lesson.setContent(request.content());
        lesson.setStartsAt(request.startsAt());
        return LessonView.from(lessons.save(lesson));
    }

    @Transactional
    public void deleteLesson(Long id) {
        lessons.delete(require(lessons, id, "Урок"));
        lessons.flush();
    }

    private static <T> T require(JpaRepository<T, Long> repository, Long id, String label) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, label + " не найден"));
    }
}
