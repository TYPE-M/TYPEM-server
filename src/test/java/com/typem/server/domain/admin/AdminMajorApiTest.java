package com.typem.server.domain.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

class AdminMajorApiTest extends AdminApiTestSupport {

    @Autowired private ObjectMapper objectMapper;

    @Test
    @DisplayName("전공 API는 관리자만 쓸 수 있다")
    void adminOnly() throws Exception {
        assertAdminOnly(GET, "/admin/majors", null);
        assertAdminOnly(PUT, "/admin/majors/backend", body("설명", "상세", List.of(), null));
    }

    @Test
    @DisplayName("전공 목록은 고칠 수 있는 글을 모두 준다")
    void majors() throws Exception {
        asAdmin(GET, "/admin/majors", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.majors", hasSize(14)))
                .andExpect(jsonPath("$.majors[1].length()").value(8))
                .andExpect(jsonPath("$.majors[1].majorId").value("backend"))
                .andExpect(jsonPath("$.majors[1].name").value("백엔드"))
                .andExpect(jsonPath("$.majors[1].track").value("GENERAL"))
                .andExpect(jsonPath("$.majors[1].description").isString())
                .andExpect(jsonPath("$.majors[1].detail").isString())
                .andExpect(
                        jsonPath(
                                "$.majors[1].coreSkills", contains("Java", "Spring Boot", "MySQL")))
                .andExpect(jsonPath("$.majors[1].seniorAdvice").isString())
                .andExpect(jsonPath("$.majors[1].updatedAt").isString());
    }

    @Test
    @DisplayName("전공 글을 고치면 공개 API에도 반영되고 id와 track은 바뀌지 않는다")
    void update() throws Exception {
        String body =
                """
                {"majorId":"hacked","name":"다른 이름","track":"SKILL","description":"설명",
                 "detail":"상세","coreSkills":["Kotlin","Java"],"seniorAdvice":"조언"}
                """;

        asAdmin(PUT, "/admin/majors/backend", body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.majorId").value("backend"))
                .andExpect(jsonPath("$.name").value("백엔드"))
                .andExpect(jsonPath("$.track").value("GENERAL"));

        asStudent(GET, "/majors/backend", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.majorId").value("backend"))
                .andExpect(jsonPath("$.track").value("GENERAL"))
                .andExpect(jsonPath("$.description").value("설명"))
                .andExpect(jsonPath("$.detail").value("상세"))
                .andExpect(jsonPath("$.coreSkills", contains("Kotlin", "Java")))
                .andExpect(jsonPath("$.seniorAdvice").value("조언"));
    }

    @Test
    @DisplayName("선배 조언은 빼거나 공백이면 비워진다")
    void emptySeniorAdvice() throws Exception {
        for (String advice : new String[] {null, " "}) {
            update("backend", body("설명", "상세", List.of("Java"), advice))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.seniorAdvice").value(nullValue()));
        }
    }

    @Test
    @DisplayName("핵심 기술만 바꿔도 수정일이 바뀐다")
    void updatedAt() throws Exception {
        update("backend", body("설명", "상세", List.of("Java"), null)).andExpect(status().isOk());
        jdbcTemplate.update(
                "UPDATE majors SET updated_at = ? WHERE id = 'backend'",
                LocalDateTime.of(2026, 1, 1, 0, 0));
        entityManager.clear();

        update("backend", body("설명", "상세", List.of("Kotlin"), null))
                .andExpect(jsonPath("$.coreSkills", contains("Kotlin")))
                .andExpect(jsonPath("$.updatedAt", not("2026-01-01T00:00:00")));
        assertThat(
                        jdbcTemplate.queryForObject(
                                "SELECT updated_at FROM majors WHERE id = 'backend'",
                                LocalDateTime.class))
                .isAfter(LocalDateTime.of(2026, 1, 2, 0, 0));
    }

    @Test
    @DisplayName("글이 빠지거나 컬럼 길이를 넘으면 400을 준다")
    void invalidUpdate() throws Exception {
        List<String> skills = List.of("Java");
        for (String body :
                List.of(
                        "{}",
                        body(null, "상세", skills, null),
                        body(" ", "상세", skills, null),
                        body("설명", null, skills, null),
                        body("설명", "상세", null, null),
                        body("설명", "상세", List.of(" "), null),
                        body("가".repeat(501), "상세", skills, null),
                        body("설명", "가".repeat(1001), skills, null),
                        body("설명", "상세", List.of("가".repeat(101)), null),
                        body("설명", "상세", skills, "가".repeat(21_846)))) {
            assertInvalidInput(update("backend", body));
        }
        update(
                        "backend",
                        body(
                                "가".repeat(500),
                                "가".repeat(1000),
                                List.of("가".repeat(100)),
                                "가".repeat(21_845)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("없는 전공이면 404를 준다")
    void notFound() throws Exception {
        update("unknown", body("설명", "상세", List.of(), null))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MAJOR_NOT_FOUND"));
    }

    private ResultActions update(String majorId, String body) throws Exception {
        return asAdmin(PUT, "/admin/majors/" + majorId, body);
    }

    private String body(
            String description, String detail, List<String> coreSkills, String seniorAdvice) {
        Map<String, Object> body = new HashMap<>();
        body.put("description", description);
        body.put("detail", detail);
        body.put("coreSkills", coreSkills);
        body.put("seniorAdvice", seniorAdvice);
        return objectMapper.writeValueAsString(body);
    }
}
