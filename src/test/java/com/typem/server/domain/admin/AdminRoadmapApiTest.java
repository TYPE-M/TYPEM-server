package com.typem.server.domain.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.typem.server.domain.major.repository.MajorRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

class AdminRoadmapApiTest extends AdminApiTestSupport {

    private static final String BACKEND = "/admin/majors/backend/roadmap";

    @Autowired private MajorRepository majorRepository;

    @Test
    @DisplayName("로드맵 수정은 관리자만 할 수 있다")
    void adminOnly() throws Exception {
        assertAdminOnly(PUT, BACKEND, stages(stage("단계", item("be-1-1", "항목"))));
    }

    @Test
    @DisplayName("조회한 로드맵을 그대로 보내면 버전만 오른다")
    void sameContent() throws Exception {
        for (String majorId :
                majorRepository.findAll().stream().map(major -> major.getId()).toList()) {
            String before = roadmap(majorId);

            asAdmin(PUT, "/admin/majors/" + majorId + "/roadmap", before)
                    .andExpect(status().isOk());

            assertThat(roadmap(majorId))
                    .isEqualTo(before.replace("\"version\":1,", "\"version\":2,"));
        }
    }

    @Test
    @DisplayName("남은 항목은 옮기고 고쳐도 체크가 유지되고, 빠진 항목은 체크와 함께 지운다")
    void update() throws Exception {
        for (String itemId : List.of("be-1-1", "be-1-2", "be-6-4")) {
            check("backend", itemId);
        }
        check("frontend", "fe-1-1");

        // be-6-4를 1단계로, be-1-1을 새 2단계로 옮긴다. be-1-2와 나머지 항목, 3~6단계는 빠진다.
        String response =
                body(
                        asAdmin(
                                        PUT,
                                        BACKEND,
                                        stages(
                                                stage(
                                                        "새 1단계",
                                                        item("be-6-4", "고친 항목"),
                                                        "{\"text\":\"새 항목\",\"resource\":"
                                                                + "{\"title\":\"자료\",\"url\":\"https://example.com\"}}"),
                                                stage("새 2단계", item("be-1-1", "옮긴 항목"))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.majorId").value("backend"))
                                .andExpect(jsonPath("$.totalCount").value(3))
                                .andExpect(
                                        jsonPath("$.stages[*].title", contains("새 1단계", "새 2단계")))
                                .andExpect(jsonPath("$.stages[*].stage", contains(1, 2)))
                                .andExpect(jsonPath("$.stages[0].items[0].itemId").value("be-6-4"))
                                .andExpect(jsonPath("$.stages[0].items[0].text").value("고친 항목"))
                                .andExpect(
                                        jsonPath("$.stages[0].items[0].resource")
                                                .value(nullValue()))
                                .andExpect(
                                        jsonPath(
                                                "$.stages[0].items[1].itemId",
                                                matchesPattern("backend-[0-9a-f]{12}")))
                                .andExpect(
                                        jsonPath("$.stages[0].items[1].resource.url")
                                                .value("https://example.com"))
                                .andExpect(
                                        jsonPath("$.stages[1].items[0].itemId").value("be-1-1")));
        assertThat(roadmap("backend")).isEqualTo(response);

        asStudent(GET, "/users/me/roadmaps/backend/progress", null)
                .andExpect(jsonPath("$.totalCount").value(3))
                .andExpect(jsonPath("$.checkedItemIds", contains("be-6-4", "be-1-1")));
        asStudent(GET, "/users/me/roadmaps/frontend/progress", null)
                .andExpect(jsonPath("$.checkedItemIds", contains("fe-1-1")));

        // 새 항목도 체크할 수 있고, 단계를 다시 늘릴 수 있다.
        check("backend", JsonPath.read(response, "$.stages[0].items[1].itemId"));
        asAdmin(
                        PUT,
                        BACKEND,
                        stages(
                                stage("1", item("be-1-1", "항목")),
                                stage("2", item(null, "항목")),
                                stage("3", item("be-6-4", "항목"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stages[*].items[*].text", contains("항목", "항목", "항목")));
        asStudent(GET, "/users/me/roadmaps/backend/progress", null)
                .andExpect(jsonPath("$.checkedItemIds", contains("be-1-1", "be-6-4")));
    }

    @Test
    @DisplayName("다른 전공이거나 없거나 중복된 itemId가 있으면 아무것도 바꾸지 않는다")
    void invalidItemId() throws Exception {
        check("backend", "be-1-2");
        String before = roadmap("backend");

        for (String itemId : List.of("fe-1-1", "be-9-9", "")) {
            asAdmin(
                            PUT,
                            BACKEND,
                            stages(stage("바뀌면 안 됨", item("be-1-1", "항목"), item(itemId, "항목"))))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ROADMAP_ITEM_NOT_FOUND"));
        }
        asAdmin(
                        PUT,
                        BACKEND,
                        stages(
                                stage("바뀌면 안 됨", item("be-1-1", "항목")),
                                stage("바뀌면 안 됨", item("be-1-1", "항목"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUPLICATE_ROADMAP_ITEM"));

        assertThat(roadmap("backend")).isEqualTo(before);
        asStudent(GET, "/users/me/roadmaps/backend/progress", null)
                .andExpect(jsonPath("$.checkedItemIds", contains("be-1-2")));
    }

    @Test
    @DisplayName("고치기 시작한 뒤 다른 곳에서 먼저 저장했으면 아무것도 바꾸지 않고 409를 준다")
    void editConflict() throws Exception {
        LocalDateTime majorUpdatedAt = majorUpdatedAt();
        // 먼저 저장한 사람이 be-1-2를 지우고 새 항목을 추가한다.
        asAdmin(PUT, BACKEND, versioned(1, item("be-1-1", "항목"), item(null, "새 항목")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2));
        String saved = roadmap("backend");
        check("backend", JsonPath.read(saved, "$.stages[0].items[1].itemId"));

        asAdmin(PUT, BACKEND, versioned(1, item("be-1-1", "항목"), item("be-1-2", "항목")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EDIT_CONFLICT"));

        assertThat(roadmap("backend")).isEqualTo(saved);
        asStudent(GET, "/users/me/roadmaps/backend/progress", null)
                .andExpect(jsonPath("$.checkedItemIds", hasSize(1)));
        asAdmin(PUT, BACKEND, versioned(2, item("be-1-1", "항목")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(3));
        // 전공 글의 버전과 수정일은 그대로다.
        asAdmin(GET, "/admin/majors", null)
                .andExpect(jsonPath("$.majors[1].majorId").value("backend"))
                .andExpect(jsonPath("$.majors[1].version").value(1));
        assertThat(majorUpdatedAt()).isEqualTo(majorUpdatedAt);
    }

    @Test
    @DisplayName("버전을 보내지 않으면 비교하지 않고 저장하고 버전을 올린다")
    void updateWithoutVersion() throws Exception {
        for (int version = 2; version <= 3; version++) {
            asAdmin(PUT, BACKEND, stages(stage("단계", item("be-1-1", "항목"))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.version").value(version));
        }
    }

    @Test
    @DisplayName("없는 전공이면 404를 준다")
    void majorNotFound() throws Exception {
        asAdmin(PUT, "/admin/majors/unknown/roadmap", stages(stage("단계", item(null, "항목"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MAJOR_NOT_FOUND"));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"stages\":[]}",
                "{\"stages\":[null]}",
                "{\"stages\":[{\"title\":\"단계\"}]}",
                "{\"stages\":[{\"title\":\"단계\",\"items\":[]}]}",
                "{\"stages\":[{\"title\":\"단계\",\"items\":[null]}]}",
                "{\"stages\":[{\"title\":\" \",\"items\":[{\"text\":\"항목\"}]}]}",
                "{\"stages\":[{\"title\":\"단계\",\"items\":[{\"text\":\" \"}]}]}"
            })
    @DisplayName("단계나 항목이 비어 있으면 400을 준다")
    void emptyContent(String body) throws Exception {
        assertInvalidInput(asAdmin(PUT, BACKEND, body));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"title\":\"자료\"}",
                "{\"url\":\"https://example.com\"}",
                "{\"title\":\" \",\"url\":\"https://example.com\"}",
                "{\"title\":\"자료\",\"url\":\"\"}",
                "{\"title\":\"자료\",\"url\":\"javascript:alert(1)\"}",
                "{\"title\":\"자료\",\"url\":\"ftp://example.com\"}",
                "{\"title\":\"자료\",\"url\":\"https://\"}",
                "{\"title\":\"자료\",\"url\":\"example.com\"}"
            })
    @DisplayName("추천 자료는 이름과 주소가 둘 다 있어야 하고 주소는 http, https만 받는다")
    void invalidResource(String resource) throws Exception {
        assertInvalidInput(
                asAdmin(
                        PUT,
                        BACKEND,
                        stages(stage("단계", "{\"text\":\"항목\",\"resource\":" + resource + "}"))));
    }

    @Test
    @DisplayName("글자 수가 컬럼 길이를 넘으면 400을 준다")
    void tooLong() throws Exception {
        assertInvalidInput(asAdmin(PUT, BACKEND, stages(stage("가".repeat(101), item(null, "항목")))));
        assertInvalidInput(asAdmin(PUT, BACKEND, stages(stage("단계", item(null, "가".repeat(256))))));
        assertInvalidInput(asAdmin(PUT, BACKEND, stages(stage("단계", itemWithResource(256, 1000)))));
        assertInvalidInput(asAdmin(PUT, BACKEND, stages(stage("단계", itemWithResource(255, 1001)))));

        asAdmin(
                        PUT,
                        BACKEND,
                        stages(
                                stage(
                                        "가".repeat(100),
                                        item(null, "가".repeat(255)),
                                        itemWithResource(255, 1000))))
                .andExpect(status().isOk());
    }

    private void check(String majorId, String itemId) throws Exception {
        asStudent(PUT, "/users/me/roadmaps/" + majorId + "/items/" + itemId, "{\"done\":true}")
                .andExpect(status().isOk());
    }

    private String roadmap(String majorId) throws Exception {
        return body(asStudent(GET, "/majors/" + majorId + "/roadmap", null));
    }

    private static String body(ResultActions actions) throws Exception {
        return actions.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private LocalDateTime majorUpdatedAt() {
        return jdbcTemplate.queryForObject(
                "SELECT updated_at FROM majors WHERE id = 'backend'", LocalDateTime.class);
    }

    private static String versioned(long version, String... items) {
        return "{\"version\":%d,\"stages\":[%s]}".formatted(version, stage("단계", items));
    }

    private static String stages(String... stages) {
        return "{\"stages\":[" + String.join(",", stages) + "]}";
    }

    private static String stage(String title, String... items) {
        return "{\"title\":\"%s\",\"items\":[%s]}".formatted(title, String.join(",", items));
    }

    private static String item(String itemId, String text) {
        String id = itemId == null ? "null" : "\"" + itemId + "\"";
        return "{\"itemId\":%s,\"text\":\"%s\",\"resource\":null}".formatted(id, text);
    }

    private static String itemWithResource(int titleLength, int urlLength) {
        String url = "https://example.com/";
        return "{\"text\":\"항목\",\"resource\":{\"title\":\"%s\",\"url\":\"%s\"}}"
                .formatted("가".repeat(titleLength), url + "a".repeat(urlLength - url.length()));
    }
}
