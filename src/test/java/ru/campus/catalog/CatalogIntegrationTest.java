package ru.campus.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ru.campus.people.Category;
import ru.campus.people.Role;
import ru.campus.people.Tag;
import ru.campus.people.User;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class CatalogIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired EntityManager em;
    @Autowired ObjectMapper json;
    @Autowired CourseRepository courses;
    private User teacher;
    private Category category;
    private Tag tag;

    @BeforeEach
    void references() {
        teacher = new User();
        teacher.setName("Иван");
        teacher.setEmail("catalog@example.org");
        teacher.setRole(Role.TEACHER);
        em.persist(teacher);
        category = new Category();
        category.setName("Базы данных");
        em.persist(category);
        tag = new Tag();
        tag.setName("JPA");
        em.persist(tag);
        reload();
    }

    private void reload() {
        em.flush();
        em.clear();
    }

    private long create(String resource, String body) throws Exception {
        var result = mvc.perform(post("/api/" + resource).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        reload();
        return json.readTree(result.getResponse().getContentAsByteArray()).get("id").longValue();
    }

    private String course(String title) {
        return course(title, teacher);
    }

    private String course(String title, User author) {
        return """
                {"title":"%s","description":"Практикум","teacherId":%d,"categoryId":%d,"tagIds":[%d]}
                """.formatted(title, author.getId(), category.getId(), tag.getId());
    }

    private String module(long courseId, int index) {
        return """
                {"courseId":%d,"title":"Модуль %d","orderIndex":%d}
                """.formatted(courseId, index, index);
    }

    private String lesson(long moduleId, String content) {
        return """
                {"moduleId":%d,"title":"Связи","content":"%s","startsAt":"2026-09-01T10:00:00Z"}
                """.formatted(moduleId, content);
    }

    @Test
    void courseCrudWithSharedTag() throws Exception {
        long id = create("courses", course("ORM"));
        mvc.perform(get("/api/courses")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].teacherName").value("Иван"))
                .andExpect(jsonPath("$[0].tags[0].name").value("JPA"))
                .andExpect(jsonPath("$[0].modules").doesNotExist());
        mvc.perform(put("/api/courses/{id}", id).contentType(APPLICATION_JSON).content(course("Java")))
                .andExpect(status().isOk());
        reload();
        mvc.perform(get("/api/courses/{id}", id)).andExpect(jsonPath("$.title").value("Java"));
        mvc.perform(delete("/api/courses/{id}", id)).andExpect(status().isNoContent());
        reload();
        mvc.perform(get("/api/courses/{id}", id)).andExpect(status().isNotFound());
        assertThat(em.find(Tag.class, tag.getId())).isNotNull();
    }

    @Test
    void modulesAndLessonsCanBeEditedAndRemovedIndependently() throws Exception {
        long id = create("courses", course("ORM"));
        long mid = create("modules", module(id, 1));
        long lid = create("lessons", lesson(mid, "A"));
        mvc.perform(put("/api/modules/{id}", mid).contentType(APPLICATION_JSON).content(module(id, 2)))
                .andExpect(status().isOk());
        mvc.perform(put("/api/lessons/{id}", lid).contentType(APPLICATION_JSON).content(lesson(mid, "B")))
                .andExpect(status().isOk());
        reload();
        mvc.perform(get("/api/modules/{id}", mid)).andExpect(jsonPath("$.orderIndex").value(2));
        mvc.perform(get("/api/lessons/{id}", lid)).andExpect(jsonPath("$.content").value("B"));
        mvc.perform(delete("/api/lessons/{id}", lid)).andExpect(status().isNoContent());
        reload();
        mvc.perform(get("/api/lessons")).andExpect(jsonPath("$").isEmpty());
        mvc.perform(delete("/api/modules/{id}", mid)).andExpect(status().isNoContent());
        reload();
        mvc.perform(get("/api/modules")).andExpect(jsonPath("$").isEmpty());
        assertThat(courses.existsById(id)).isTrue();
    }

    @Test
    void associationsAreLazyAndDetailsIncludeOrderedSchedule() throws Exception {
        long id = create("courses", course("ORM"));
        create("modules", module(id, 2));
        long mid = create("modules", module(id, 1));
        create("lessons", lesson(mid, "Введение"));
        Course saved = courses.findById(id).orElseThrow();
        assertThat(Hibernate.isInitialized(saved.getTeacher())).isFalse();
        assertThat(Hibernate.isInitialized(saved.getTags())).isFalse();
        assertThat(Hibernate.isInitialized(saved.getModules())).isFalse();
        assertThat(Hibernate.isInitialized(saved.getModules().get(0).getLessons())).isFalse();
        reload();
        mvc.perform(get("/api/courses/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[0].orderIndex").value(1))
                .andExpect(jsonPath("$.modules[0].lessons[0].startsAt").value("2026-09-01T10:00:00Z"))
                .andExpect(jsonPath("$.modules[1].lessons").isEmpty());
    }

    @Test
    void deletingCourseCascadesOnlyToContent() throws Exception {
        long id = create("courses", course("ORM"));
        long mid = create("modules", module(id, 1));
        long lid = create("lessons", lesson(mid, "A"));
        mvc.perform(delete("/api/courses/{id}", id)).andExpect(status().isNoContent());
        reload();
        assertThat(em.find(Lesson.class, lid)).isNull();
        assertThat(em.find(CourseModule.class, mid)).isNull();
        assertThat(em.find(User.class, teacher.getId())).isNotNull();
        assertThat(em.find(Category.class, category.getId())).isNotNull();
    }

    @Test
    void positionsAreUniqueWithinOneCourse() throws Exception {
        long first = create("courses", course("Java"));
        long second = create("courses", course("SQL"));
        create("modules", module(first, 0));
        create("modules", module(second, 0));
        mvc.perform(post("/api/modules").contentType(APPLICATION_JSON).content(module(first, 0)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void cannotMoveContentToAnUnrelatedCourse() throws Exception {
        long first = create("courses", course("Java"));
        long second = create("courses", course("SQL"));
        long mid = create("modules", module(first, 0));
        long other = create("modules", module(second, 0));
        long lid = create("lessons", lesson(mid, "A"));
        mvc.perform(put("/api/modules/{id}", mid).contentType(APPLICATION_JSON).content(module(second, 1)))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/lessons/{id}", lid).contentType(APPLICATION_JSON).content(lesson(other, "B")))
                .andExpect(status().isConflict());
        reload();
        mvc.perform(get("/api/courses/{id}", first))
                .andExpect(jsonPath("$.modules[0].lessons[0].content").value("A"));
    }

    @Test
    void rejectsStudentAsTeacher() throws Exception {
        User student = new User();
        student.setRole(Role.STUDENT);
        student.setName("Ольга");
        student.setEmail("student-catalog@example.org");
        em.persist(student);
        reload();
        mvc.perform(post("/api/courses").contentType(APPLICATION_JSON).content(course("ORM", student)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isNotEmpty());
        assertThat(courses.count()).isZero();
    }

    @Test
    void invalidInputAndMissingReferencesAreDifferentErrors() throws Exception {
        mvc.perform(post("/api/courses").contentType(APPLICATION_JSON).content(course(" ")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/modules").contentType(APPLICATION_JSON).content(module(99999, -1)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/modules").contentType(APPLICATION_JSON).content(module(99999, 1)))
                .andExpect(status().isNotFound());
    }
}
