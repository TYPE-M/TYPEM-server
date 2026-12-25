package com.typem.server.domain.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import com.typem.server.domain.admin.dto.CreateQuestionRequest;
import com.typem.server.domain.admin.dto.UpdateMajorRequest;
import com.typem.server.domain.admin.dto.UpdateQuestionRequest;
import com.typem.server.domain.admin.dto.UpdateRoadmapRequest;
import com.typem.server.domain.admin.service.AdminMajorService;
import com.typem.server.domain.admin.service.AdminQuestionService;
import com.typem.server.domain.admin.service.AdminRoadmapService;
import com.typem.server.domain.roadmap.dto.RoadmapResponse;
import com.typem.server.domain.roadmap.repository.RoadmapCheckRepository;
import com.typem.server.domain.roadmap.service.RoadmapCheckService;
import com.typem.server.domain.roadmap.service.RoadmapService;
import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import com.typem.server.global.exception.BusinessException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.jdbc.Sql;

/** 트랜잭션을 나눠 확인하므로 @Transactional을 쓰지 않고, 끝나면 데이터를 지운다. */
@SpringBootTest
@ActiveProfiles("test")
@Sql({
    "classpath:db/migration/V2__insert_majors.sql",
    "classpath:db/migration/V5__insert_questions.sql",
    "classpath:db/migration/V7__insert_roadmaps.sql"
})
@Sql(scripts = "/sql/clean-admin.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class AdminTransactionTest {

    @Autowired private AdminQuestionService adminQuestionService;
    @Autowired private AdminMajorService adminMajorService;
    @Autowired private AdminRoadmapService adminRoadmapService;
    @Autowired private RoadmapService roadmapService;
    @Autowired private RoadmapCheckService roadmapCheckService;
    @Autowired private UserRepository userRepository;
    @MockitoSpyBean private RoadmapCheckRepository roadmapCheckRepository;

    @Test
    @DisplayName("동시에 여러 문항을 꺼도 활성 문항이 20개 아래로 내려가지 않는다")
    void deactivateTogether() throws Exception {
        adminQuestionService.create(new CreateQuestionRequest("security", "새 문항"));

        List<String> results =
                runTogether(
                        List.of("security-1", "robotics-1", "network-1", "cloud-1").stream()
                                .map(id -> (Callable<String>) () -> deactivate(id))
                                .toList());

        assertThat(results)
                .containsExactlyInAnyOrder(
                        "OK",
                        "NOT_ENOUGH_QUESTIONS",
                        "NOT_ENOUGH_QUESTIONS",
                        "NOT_ENOUGH_QUESTIONS");
    }

    @Test
    @DisplayName("동시에 문항을 추가해도 id와 순서가 겹치지 않는다")
    void createTogether() throws Exception {
        Callable<String> create =
                () ->
                        adminQuestionService
                                .create(new CreateQuestionRequest("backend", "새 문항"))
                                .questionId();

        assertThat(runTogether(List.of(create, create, create, create)))
                .containsExactlyInAnyOrder("backend-4", "backend-5", "backend-6", "backend-7");
    }

    @Test
    @DisplayName("로드맵을 고치다 실패하면 이미 바꾼 내용까지 모두 되돌린다")
    void rollback() {
        Long userId = userRepository.save(User.create(1L, "김학생", 1)).getId();
        roadmapCheckService.check(userId, "backend", "be-1-2", true);
        RoadmapResponse before = roadmapService.getRoadmap("backend");
        doThrow(new QueryTimeoutException("시간 초과"))
                .when(roadmapCheckRepository)
                .deleteAllByItems(any());
        List<UpdateRoadmapRequest.Stage> stages = new ArrayList<>();
        for (int number = 1; number <= 7; number++) {
            String itemId = number == 1 ? "be-1-1" : null;
            stages.add(
                    new UpdateRoadmapRequest.Stage(
                            "새 단계", List.of(new UpdateRoadmapRequest.Item(itemId, "새 항목", null))));
        }

        assertThatThrownBy(() ->
                        adminRoadmapService.update(
                                "backend", new UpdateRoadmapRequest(stages, null)))
                .isInstanceOf(QueryTimeoutException.class);

        assertThat(roadmapService.getRoadmap("backend")).isEqualTo(before);
        assertThat(roadmapCheckService.getProgress(userId, "backend").checkedItemIds())
                .containsExactly("be-1-2");
    }

    @Test
    @DisplayName("같은 버전으로 동시에 저장하면 전공 글과 로드맵 모두 하나만 저장된다")
    void saveTogether() throws Exception {
        Callable<String> saveMajor =
                () ->
                        codeOf(() ->
                                adminMajorService.update(
                                        "backend",
                                        new UpdateMajorRequest("설명", "상세", List.of(), null, 1L)));
        UpdateRoadmapRequest roadmap =
                new UpdateRoadmapRequest(
                        List.of(
                                new UpdateRoadmapRequest.Stage(
                                        "단계",
                                        List.of(new UpdateRoadmapRequest.Item(null, "항목", null)))),
                        1L);
        Callable<String> saveRoadmap =
                () -> codeOf(() -> adminRoadmapService.update("backend", roadmap));

        assertThat(runTogether(List.of(saveMajor, saveMajor, saveMajor)))
                .containsExactlyInAnyOrder("OK", "EDIT_CONFLICT", "EDIT_CONFLICT");
        assertThat(runTogether(List.of(saveRoadmap, saveRoadmap, saveRoadmap)))
                .containsExactlyInAnyOrder("OK", "EDIT_CONFLICT", "EDIT_CONFLICT");
        assertThat(roadmapService.getRoadmap("backend").version()).isEqualTo(2);
    }

    private String deactivate(String questionId) {
        return codeOf(() ->
                adminQuestionService.update(questionId, new UpdateQuestionRequest(null, false)));
    }

    private static String codeOf(Runnable action) {
        try {
            action.run();
            return "OK";
        } catch (BusinessException e) {
            return e.getErrorCode().name();
        }
    }

    private static <T> List<T> runTogether(List<Callable<T>> tasks) throws Exception {
        CountDownLatch ready = new CountDownLatch(tasks.size());
        List<T> results = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(tasks.size())) {
            List<Future<T>> futures = new ArrayList<>();
            for (Callable<T> task : tasks) {
                futures.add(
                        executor.submit(() -> {
                            ready.countDown();
                            ready.await();
                            return task.call();
                        }));
            }
            for (Future<T> future : futures) {
                results.add(future.get(10, TimeUnit.SECONDS));
            }
        }
        return results;
    }
}
