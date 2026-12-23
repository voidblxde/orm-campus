package ru.campus.people;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PeopleApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired ProfileRepository profiles;

    private long create(String url, String json) throws Exception {
        byte[] response = mvc.perform(post(url).contentType(APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsByteArray();
        return mapper.readTree(response).get("id").asLong();
    }

    @Test
    void userOwnsProfileThroughoutCrud() throws Exception {
        long before = profiles.count();
        long id = create("/api/users", """
                {"name":" Анна ","email":"Anna@Example.org","role":"STUDENT","bio":"Java"}
                """);
        String path = "/api/users/" + id;
        mvc.perform(get("/api/users")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email == 'anna@example.org')].name").value(org.hamcrest.Matchers.contains("Анна")))
                .andExpect(jsonPath("$[*].bio").doesNotExist());
        mvc.perform(get(path)).andExpect(jsonPath("$.bio").value("Java"));
        mvc.perform(put(path).contentType(APPLICATION_JSON).content("""
                {"name":"Аня","email":"anya@example.org","role":"STUDENT","bio":"SQL"}
                """)).andExpect(status().isOk());
        mvc.perform(get(path)).andExpect(jsonPath("$.name").value("Аня"))
                .andExpect(jsonPath("$.bio").value("SQL"));
        assertThat(profiles.count()).isEqualTo(before + 1);
        mvc.perform(delete(path)).andExpect(status().isNoContent());
        mvc.perform(get(path)).andExpect(status().isNotFound());
        assertThat(profiles.count()).isEqualTo(before);
    }

    @Test
    void cannotChangeRoleOrPartiallyUpdateUser() throws Exception {
        long id = create("/api/users", """
                {"name":"Иван","email":"ivan@example.org","role":"TEACHER"}
                """);
        mvc.perform(put("/api/users/{id}", id).contentType(APPLICATION_JSON).content("""
                {"name":"Игорь","email":"igor@example.org","role":"ADMIN"}
                """)).andExpect(status().isConflict()).andExpect(jsonPath("$.message").isNotEmpty());
        mvc.perform(get("/api/users/{id}", id)).andExpect(jsonPath("$.role").value("TEACHER"))
                .andExpect(jsonPath("$.name").value("Иван"));
        mvc.perform(delete("/api/users/{id}", id)).andExpect(status().isNoContent());
    }

    @Test
    void emailIsUniqueAcrossRolesAndCase() throws Exception {
        long id = create("/api/users", """
                {"name":"Пётр","email":"PETER@example.org","role":"TEACHER"}
                """);
        mvc.perform(post("/api/users").contentType(APPLICATION_JSON).content("""
                {"name":"Пётр","email":"peter@example.org","role":"STUDENT"}
                """)).andExpect(status().isConflict());
        mvc.perform(delete("/api/users/{id}", id)).andExpect(status().isNoContent());
    }

    @Test
    void rejectsMalformedEmail() throws Exception {
        mvc.perform(post("/api/users").contentType(APPLICATION_JSON).content("""
                {"name":"Пётр","email":"invalid","role":"STUDENT"}
                """)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("email: укажите корректный адрес электронной почты"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2", "\"2\"", "\"UNKNOWN\""})
    void rejectsRoleOutsideDocumentedNames(String role) throws Exception {
        long before = profiles.count();
        mvc.perform(post("/api/users").contentType(APPLICATION_JSON).content("""
                {"name":"Ирина","email":"role@example.org","role":%s}
                """.formatted(role))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("role: укажите STUDENT, TEACHER или ADMIN"));
        assertThat(profiles.count()).isEqualTo(before);
    }

    @ParameterizedTest
    @ValueSource(strings = {"categories", "tags"})
    void directoryCrud(String resource) throws Exception {
        String url = "/api/" + resource;
        String path = url + "/" + create(url, "{\"name\":\" People CRUD \"}");
        mvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == 'People CRUD')]").isNotEmpty());
        mvc.perform(post(url).contentType(APPLICATION_JSON).content("{\"name\":\"People CRUD\"}"))
                .andExpect(status().isConflict());
        mvc.perform(put(path).contentType(APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put(path).contentType(APPLICATION_JSON).content("{\"name\":\"Java SE\"}"))
                .andExpect(status().isOk());
        mvc.perform(get(path)).andExpect(jsonPath("$.name").value("Java SE"));
        mvc.perform(delete(path)).andExpect(status().isNoContent());
        mvc.perform(get(path)).andExpect(status().isNotFound());
    }
}
