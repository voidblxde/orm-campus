package ru.campus.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import ru.campus.catalog.Course;
import ru.campus.catalog.CourseModule;
import ru.campus.learning.Enrollment;
import ru.campus.people.Category;
import ru.campus.people.Role;
import ru.campus.people.User;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class QuizApiTest {
    private static final String API = "/api/quizzes";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired EntityManager em;
    @Autowired TransactionTemplate tx;
    private Long teacher, otherTeacher, student, outsider, moduleId, courseId;

    @BeforeEach
    void prepareCourse() {
        tx.executeWithoutResult(status -> {
            User owner = user(Role.TEACHER);
            teacher = owner.getId();
            otherTeacher = user(Role.TEACHER).getId();
            User member = user(Role.STUDENT);
            student = member.getId();
            outsider = user(Role.STUDENT).getId();
            Category category = new Category();
            category.setName(UUID.randomUUID().toString());
            em.persist(category);
            Course course = new Course();
            course.setTeacher(owner);
            course.setTitle("Arithmetic");
            course.setDescription("Basic arithmetic");
            course.setCategory(category);
            em.persist(course);
            courseId = course.getId();
            CourseModule module = new CourseModule();
            module.setCourse(course);
            module.setTitle("Addition");
            module.setOrderIndex(1);
            em.persist(module);
            moduleId = module.getId();
            Enrollment enrollment = new Enrollment();
            enrollment.setCourse(course);
            enrollment.setStudent(member);
            enrollment.setEnrolledAt(Instant.now());
            em.persist(enrollment);
        });
    }

    private User user(Role role) {
        User user = new User();
        user.setRole(role);
        user.setName(role.name());
        user.setEmail(UUID.randomUUID() + "@example.org");
        em.persist(user);
        return user;
    }

    private String body(Long owner) {
        return """
                {"teacherId":%d,"moduleId":%d,"title":"Math","questions":[
                  {"text":"2+2?","options":[{"text":"4","correct":true},{"text":"5","correct":false}]}]}
                """.formatted(owner, moduleId);
    }

    private JsonNode create() throws Exception {
        byte[] response = mvc.perform(post(API).contentType("application/json").content(body(teacher)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$..correct").doesNotExist())
                .andReturn().getResponse().getContentAsByteArray();
        return mapper.readTree(response);
    }

    @Test
    void replacesQuestionsAndDeletesOrphans() throws Exception {
        JsonNode quiz = create();
        String path = API + "/" + quiz.get("id");
        mvc.perform(get(API).param("courseId", courseId.toString()))
                .andExpect(jsonPath("$[0].moduleId").value(moduleId))
                .andExpect(jsonPath("$[0].questions").doesNotExist());
        mvc.perform(put(path).contentType("application/json").content(body(teacher).replace("2+2?", "3+1?")))
                .andExpect(status().isOk());
        mvc.perform(get(path)).andExpect(jsonPath("$.questions[0].text").value("3+1?"))
                .andExpect(jsonPath("$..correct").doesNotExist());
        assertThat(em.find(AnswerOption.class, quiz.at("/questions/0/options/0/id").asLong())).isNull();
        mvc.perform(delete(path).param("teacherId", teacher.toString())).andExpect(status().isNoContent());
        mvc.perform(get(path)).andExpect(status().isNotFound());
    }

    @Test
    void checksCourseOwnerOnEveryWrite() throws Exception {
        String foreign = body(otherTeacher);
        mvc.perform(post(API).contentType("application/json").content(foreign)).andExpect(status().isForbidden());
        String path = API + "/" + create().get("id");
        mvc.perform(put(path).contentType("application/json").content(foreign)).andExpect(status().isForbidden());
        mvc.perform(delete(path).param("teacherId", otherTeacher.toString())).andExpect(status().isForbidden());
    }

    @Test
    void requiresExactlyOneCorrectOption() throws Exception {
        for (String invalid : new String[]{body(teacher).replace("true", "false"), body(teacher).replace("false", "true")}) {
            mvc.perform(post(API).contentType("application/json").content(invalid)).andExpect(status().isBadRequest());
        }
    }

    @Test
    void enforcesSingleQuizPerModule() throws Exception {
        create();
        mvc.perform(post(API).contentType("application/json").content(body(teacher))).andExpect(status().isConflict());
    }

    @Test
    void onlyMembersCanSubmitAndBothHistoriesKeepRetakes() throws Exception {
        JsonNode quiz = create();
        String path = API + "/" + quiz.get("id");
        JsonNode question = quiz.at("/questions/0");
        String answer = "{\"studentId\":%d,\"answers\":{\"%s\":%s}}";
        mvc.perform(post(path + "/submit").contentType("application/json")
                .content(answer.formatted(outsider, question.get("id"), question.at("/options/0/id"))))
                .andExpect(status().isForbidden());
        for (int i = 0; i < 2; i++) {
            mvc.perform(post(path + "/submit").contentType("application/json")
                    .content(answer.formatted(student, question.get("id"), question.get("options").get(i).get("id"))))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.score").value(1 - i))
                    .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.takenAt").exists());
        }
        mvc.perform(get(path + "/results")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/users/{id}/quiz-results", student)).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(delete(path).param("teacherId", teacher.toString())).andExpect(status().isConflict());
    }
}
