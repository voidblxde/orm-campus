package ru.campus.learning;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import ru.campus.catalog.Course;
import ru.campus.catalog.CourseModule;
import ru.campus.catalog.Lesson;
import ru.campus.people.Category;
import ru.campus.people.Role;
import ru.campus.people.User;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class LearningApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired EntityManager em;

    private Long student, teacher, outsider, lesson, course;

    @BeforeEach
    void setUp() {
        User owner = user("owner", Role.TEACHER);
        teacher = owner.getId();
        outsider = user("other", Role.TEACHER).getId();
        student = user("student", Role.STUDENT).getId();
        Category category = new Category();
        category.setName("Programming");
        em.persist(category);
        Course c = new Course();
        c.setTeacher(owner);
        c.setCategory(category);
        c.setTitle("JPA");
        c.setDescription("ORM basics");
        em.persist(c);
        course = c.getId();
        CourseModule module = new CourseModule();
        module.setCourse(c);
        module.setOrderIndex(1);
        module.setTitle("Entities");
        em.persist(module);
        Lesson l = new Lesson();
        l.setModule(module);
        l.setTitle("Relations");
        l.setContent("Example");
        l.setStartsAt(Instant.now());
        em.persist(l);
        lesson = l.getId();
        flush();
    }

    private void flush() {
        em.flush();
        em.clear();
    }

    private User user(String name, Role role) {
        User user = new User();
        user.setName(name);
        user.setEmail(name + "@campus.test");
        user.setRole(role);
        em.persist(user);
        return user;
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return request.contentType("application/json").content(mapper.writeValueAsBytes(body));
    }

    private long create(String path, Object body) throws Exception {
        byte[] response = mvc.perform(json(post(path), body)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsByteArray();
        flush();
        return mapper.readTree(response).required("id").asLong();
    }

    private Map<String, Object> task(long author, String title) {
        return Map.of("lessonId", lesson, "teacherId", author, "title", title, "description", "Design ERD",
                "maxScore", 10, "dueDate", Instant.now().plusSeconds(3600));
    }

    private void enroll() throws Exception {
        mvc.perform(post("/api/courses/{id}/enroll?user={user}", course, student)).andExpect(status().isCreated());
        flush();
    }

    @Test
    void enrollmentIsVisibleFromBothSidesAndCanBeCancelled() throws Exception {
        enroll();
        mvc.perform(get("/api/courses/{id}/students", course)).andExpect(jsonPath("$[0].id").value(student));
        mvc.perform(get("/api/users/{id}/courses", student)).andExpect(jsonPath("$[0].title").value("JPA"));
        mvc.perform(delete("/api/courses/{id}/enroll?user={user}", course, student)).andExpect(status().isNoContent());
        flush();
        mvc.perform(get("/api/users/{id}/courses", student)).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void duplicateEnrollmentReturnsConflict() throws Exception {
        enroll();
        mvc.perform(post("/api/courses/{id}/enroll?user={user}", course, student)).andExpect(status().isConflict());
    }

    @Test
    void teacherCannotEnrollAsStudent() throws Exception {
        mvc.perform(post("/api/courses/{id}/enroll?user={user}", course, teacher)).andExpect(status().isForbidden());
    }

    @Test
    void ownerCanManageAssignments() throws Exception {
        long id = create("/api/assignments", task(teacher, "ERD"));
        mvc.perform(get("/api/assignments?courseId={id}", course)).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(json(put("/api/assignments/{id}", id), task(teacher, "New ERD"))).andExpect(status().isOk());
        flush();
        mvc.perform(get("/api/assignments/{id}", id)).andExpect(jsonPath("$.title").value("New ERD"));
        mvc.perform(delete("/api/assignments/{id}?teacherId={t}", id, teacher)).andExpect(status().isNoContent());
        flush();
        mvc.perform(get("/api/assignments/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void otherTeacherCannotManageAssignments() throws Exception {
        mvc.perform(json(post("/api/assignments"), task(outsider, "ERD"))).andExpect(status().isForbidden());
        long id = create("/api/assignments", task(teacher, "ERD"));
        mvc.perform(json(put("/api/assignments/{id}", id), task(outsider, "X"))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/assignments/{id}?teacherId={t}", id, outsider)).andExpect(status().isForbidden());
    }

    @Test
    void submittingRequiresEnrollment() throws Exception {
        long id = create("/api/assignments", task(teacher, "ERD"));
        mvc.perform(json(post("/api/assignments/{id}/submit", id), Map.of("studentId", student, "content", "ERD")))
                .andExpect(status().isForbidden());
    }

    @Test
    void submissionSurvivesUnenrollmentAndCannotBeReplaced() throws Exception {
        enroll();
        long id = create("/api/assignments", task(teacher, "ERD"));
        String path = "/api/assignments/" + id + "/submit";
        var body = Map.of("studentId", student, "content", "My ERD");
        create(path, body);
        mvc.perform(json(post(path), body)).andExpect(status().isConflict());
        mvc.perform(delete("/api/courses/{id}/enroll?user={user}", course, student)).andExpect(status().isNoContent());
        flush();
        mvc.perform(get("/api/users/{id}/submissions", student))
                .andExpect(jsonPath("$[0].content").value("My ERD"))
                .andExpect(jsonPath("$[0].submittedAt").isNotEmpty());
        mvc.perform(delete("/api/assignments/{id}?teacherId={t}", id, teacher)).andExpect(status().isConflict());
    }

    @Test
    void onlyOwnerCanGradeWithinRange() throws Exception {
        enroll();
        long id = create("/api/assignments", task(teacher, "ERD"));
        long answer = create("/api/assignments/" + id + "/submit", Map.of("studentId", student, "content", "ERD"));
        String url = "/api/submissions/" + answer + "/grade";
        mvc.perform(json(patch(url), Map.of("teacherId", outsider, "score", 5))).andExpect(status().isForbidden());
        mvc.perform(json(patch(url), Map.of("teacherId", teacher, "score", 11))).andExpect(status().isBadRequest());
        mvc.perform(json(patch(url), Map.of("teacherId", teacher, "score", 10, "feedback", "OK")))
                .andExpect(status().isOk());
        flush();
        mvc.perform(get("/api/assignments/{id}/submissions", id)).andExpect(jsonPath("$[0].score").value(10));
        mvc.perform(get("/api/users/{id}/submissions", student)).andExpect(jsonPath("$[0].feedback").value("OK"));
    }
}
