package com.typem.server.domain.admin;

import static org.assertj.core.api.Assertions.assertThat;

import com.typem.server.domain.admin.dto.CreateQuestionRequest;
import com.typem.server.domain.admin.dto.UpdateQuestionRequest;
import com.typem.server.domain.admin.service.AdminQuestionService;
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
import org.springframework.test.context.ActiveProfiles;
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

    private String deactivate(String questionId) {
        try {
            adminQuestionService.update(questionId, new UpdateQuestionRequest(null, false));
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
