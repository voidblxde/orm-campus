package ru.campus.catalog;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.campus.catalog.CatalogDto.*;

import java.util.List;

import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogController {
    private final CatalogService catalog;

    @GetMapping("/courses")
    public List<CourseView> courses() {
        return catalog.courses();
    }

    @GetMapping("/courses/{id}")
    public CourseView course(@PathVariable Long id) {
        return catalog.course(id);
    }

    @PostMapping("/courses")
    @ResponseStatus(CREATED)
    public CourseView createCourse(@Valid @RequestBody CourseRequest request) {
        return catalog.saveCourse(null, request);
    }

    @PutMapping("/courses/{id}")
    public CourseView updateCourse(@PathVariable Long id, @Valid @RequestBody CourseRequest request) {
        return catalog.saveCourse(id, request);
    }

    @DeleteMapping("/courses/{id}")
    @ResponseStatus(NO_CONTENT)
    public void deleteCourse(@PathVariable Long id) {
        catalog.deleteCourse(id);
    }

    @GetMapping("/modules")
    public List<ModuleView> modules() {
        return catalog.modules();
    }

    @GetMapping("/modules/{id}")
    public ModuleView module(@PathVariable Long id) {
        return catalog.module(id);
    }

    @PostMapping("/modules")
    @ResponseStatus(CREATED)
    public ModuleView createModule(@Valid @RequestBody ModuleRequest request) {
        return catalog.saveModule(null, request);
    }

    @PutMapping("/modules/{id}")
    public ModuleView updateModule(@PathVariable Long id, @Valid @RequestBody ModuleRequest request) {
        return catalog.saveModule(id, request);
    }

    @DeleteMapping("/modules/{id}")
    @ResponseStatus(NO_CONTENT)
    public void deleteModule(@PathVariable Long id) {
        catalog.deleteModule(id);
    }

    @GetMapping("/lessons")
    public List<LessonView> lessons() {
        return catalog.lessons();
    }

    @GetMapping("/lessons/{id}")
    public LessonView lesson(@PathVariable Long id) {
        return catalog.lesson(id);
    }

    @PostMapping("/lessons")
    @ResponseStatus(CREATED)
    public LessonView createLesson(@Valid @RequestBody LessonRequest request) {
        return catalog.saveLesson(null, request);
    }

    @PutMapping("/lessons/{id}")
    public LessonView updateLesson(@PathVariable Long id, @Valid @RequestBody LessonRequest request) {
        return catalog.saveLesson(id, request);
    }

    @DeleteMapping("/lessons/{id}")
    @ResponseStatus(NO_CONTENT)
    public void deleteLesson(@PathVariable Long id) {
        catalog.deleteLesson(id);
    }
}
