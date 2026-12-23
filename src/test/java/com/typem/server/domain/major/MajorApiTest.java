package com.typem.server.domain.major;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql("/sql/majors.sql")
class MajorApiTest {

    @Autowired private MockMvc mockMvc;

    @Test
    @DisplayName("track이 없으면 전체 전공을 순서대로 준다")
    void allMajors() throws Exception {
        mockMvc.perform(get("/api/v1/majors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.majors[*].majorId", contains("frontend", "ios", "security")))
                .andExpect(jsonPath("$.majors[0].name").value("프론트엔드"))
                .andExpect(jsonPath("$.majors[0].track").value("GENERAL"))
                .andExpect(jsonPath("$.majors[0].description").value("프론트 설명"));
    }

    @Test
    @DisplayName("track으로 전공을 거른다")
    void majorsByTrack() throws Exception {
        mockMvc.perform(get("/api/v1/majors").param("track", "GENERAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.majors[*].majorId", contains("frontend", "ios")));
        mockMvc.perform(get("/api/v1/majors").param("track", "SKILL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.majors[*].majorId", contains("security")));
    }

    @Test
    @DisplayName("track이 잘못된 값이면 400을 준다")
    void invalidTrack() throws Exception {
        mockMvc.perform(get("/api/v1/majors").param("track", "WRONG"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    @DisplayName("전공 상세를 준다")
    void majorDetail() throws Exception {
        mockMvc.perform(get("/api/v1/majors/frontend"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.majorId").value("frontend"))
                .andExpect(jsonPath("$.description").value("프론트 설명"))
                .andExpect(jsonPath("$.coreSkills", contains("JavaScript", "React")))
                .andExpect(jsonPath("$.seniorAdvice").value("선배 조언"));
    }

    @Test
    @DisplayName("아직 내용이 없는 전공은 null과 빈 목록을 준다")
    void majorDetailWithoutContent() throws Exception {
        mockMvc.perform(get("/api/v1/majors/ios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value(nullValue()))
                .andExpect(jsonPath("$.coreSkills", empty()))
                .andExpect(jsonPath("$.seniorAdvice").value(nullValue()));
    }

    @Test
    @DisplayName("없는 전공이면 404를 준다")
    void majorNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/majors/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MAJOR_NOT_FOUND"));
    }
}
