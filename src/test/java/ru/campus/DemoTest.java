package ru.campus;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.hibernate.LazyInitializationException;
import ru.campus.catalog.CourseRepository;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"campus.demo=true", "spring.datasource.url=jdbc:h2:mem:demo;MODE=PostgreSQL"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DemoTest {
    @Autowired MockMvc api;
    @Autowired CourseRepository courses;

    @Test
    void detachedCollectionFailsButTransactionalDtoIsSafe() throws Exception {
        var detached = courses.findById(1L).orElseThrow();
        assertThatThrownBy(() -> detached.getModules().size()).isInstanceOf(LazyInitializationException.class);
        api.perform(get("/api/courses/1")).andExpect(jsonPath("$.modules.length()").value(2));
    }

    @Test
    void blockedDeleteRollsBackTheWholeCourseTree() throws Exception {
        api.perform(delete("/api/courses/1")).andExpect(status().isConflict());
        api.perform(get("/api/courses/1")).andExpect(jsonPath("$.modules[0].lessons.length()").value(2));
        api.perform(get("/api/users/3/submissions")).andExpect(jsonPath("$[0].score").value(9));
    }

    @Test
    void onlyEnrolledStudentsCanReviewOnce() throws Exception {
        String path = "/api/courses/1/reviews";
        String review = "{\"studentId\":3,\"rating\":5,\"comment\":\"Полезно\"}";
        api.perform(post(path).contentType("application/json").content(review.replace(":3", ":2")))
                .andExpect(status().isForbidden());
        api.perform(post(path).contentType("application/json").content(review.replace(":5", ":6")))
                .andExpect(status().isBadRequest());
        api.perform(post(path).contentType("application/json").content(review)).andExpect(status().isCreated());
        api.perform(post(path).contentType("application/json").content(review)).andExpect(status().isConflict());
        api.perform(get(path)).andExpect(jsonPath("$[0].rating").value(5));
    }

    @Test
    void showsCompleteHibernateCourse() throws Exception {
        api.perform(get("/api/courses/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Основы Hibernate"))
                .andExpect(jsonPath("$.modules[1].lessons[0].content").isNotEmpty());
    }

    @Test
    void malformedRequestHasReadableMessage() throws Exception {
        api.perform(get("/api/courses/abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
}
