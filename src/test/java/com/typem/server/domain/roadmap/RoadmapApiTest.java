package com.typem.server.domain.roadmap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.typem.server.domain.roadmap.service.RoadmapService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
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
@Sql({"/sql/majors.sql", "/sql/roadmap.sql"})
class RoadmapApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private RoadmapService roadmapService;
    @Autowired private EntityManagerFactory entityManagerFactory;

    @Test
    @DisplayName("단계와 항목을 DB에 있는 만큼 순서대로 준다")
    void roadmap() throws Exception {
        mockMvc.perform(get("/api/v1/majors/frontend/roadmap"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.majorId").value("frontend"))
                .andExpect(jsonPath("$.totalCount").value(3))
                .andExpect(jsonPath("$.stages[*].stage", contains(1, 2, 3)))
                .andExpect(jsonPath("$.stages[0].title").value("기초 다지기"))
                .andExpect(jsonPath("$.stages[0].items[*].itemId", contains("fe-1-2", "fe-1-1")))
                .andExpect(jsonPath("$.stages[0].items[0].text").value("첫 번째 항목"))
                .andExpect(jsonPath("$.stages[1].items[*].itemId", contains("fe-2-1")))
                .andExpect(jsonPath("$.stages[2].items", empty()));
    }

    @Test
    @DisplayName("추천 자료는 항목에 붙고, 없으면 null이다")
    void resource() throws Exception {
        mockMvc.perform(get("/api/v1/majors/frontend/roadmap"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stages[0].items[0].resource.title").value("자료 이름"))
                .andExpect(
                        jsonPath("$.stages[0].items[0].resource.url")
                                .value("https://example.com/html"))
                .andExpect(jsonPath("$.stages[0].items[1]", hasKey("resource")))
                .andExpect(jsonPath("$.stages[0].items[1].resource").value(nullValue()));
    }

    @Test
    @DisplayName("로드맵 내용이 없는 전공은 빈 목록을 준다")
    void emptyRoadmap() throws Exception {
        mockMvc.perform(get("/api/v1/majors/security/roadmap"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(0))
                .andExpect(jsonPath("$.stages", empty()));
    }

    @Test
    @DisplayName("없는 전공이면 404를 준다")
    void majorNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/majors/unknown/roadmap"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MAJOR_NOT_FOUND"));
    }

    @Test
    @DisplayName("단계 수와 상관없이 쿼리는 2번만 나간다")
    void noNPlusOne() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        try {
            roadmapService.getRoadmap("frontend");

            assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);
        } finally {
            statistics.setStatisticsEnabled(false);
        }
    }
}
