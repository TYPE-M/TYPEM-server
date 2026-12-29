package com.typem.server.domain.test;

import static org.assertj.core.api.Assertions.assertThat;

import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.result.entity.Result;
import com.typem.server.domain.result.repository.ResultRepository;
import com.typem.server.domain.result.service.ResultService;
import com.typem.server.domain.test.dto.AnswerRequest;
import com.typem.server.domain.test.dto.TestState;
import com.typem.server.domain.test.entity.AptitudeTest;
import com.typem.server.domain.test.repository.AptitudeTestRepository;
import com.typem.server.domain.test.service.TestService;
import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.support.TransactionTemplate;

/** 트랜잭션을 나눠 확인하므로 @Transactional을 쓰지 않고, 끝나면 데이터를 지운다. */
@SpringBootTest
@ActiveProfiles("test")
@Sql({
    "classpath:db/migration/V2__insert_majors.sql",
    "classpath:db/migration/V5__insert_questions.sql"
})
@Sql(scripts = "/sql/clean-tests.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class TestConcurrencyTest {

    private static final int REQUESTS = 4;

    @Autowired private TestService testService;
    @Autowired private ResultService resultService;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private AptitudeTestRepository testRepository;
    @Autowired private ResultRepository resultRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private TransactionTemplate transactionTemplate;

    @Test
    @DisplayName("같은 답과 완료가 동시에 와도 모두 성공하고 한 번만 저장된다")
    void sameRequests() throws Exception {
        String testId = testService.start().testId();

        TestState state = testService.getTest(testId);
        int asked = 0;
        while (!state.finished()) {
            Long questionId = state.question().id();
            // 일반 문항만 5점이라 GENERAL로 정해지고, 세부 문항은 모두 5점이라 20문항까지 간다.
            int answer =
                    "GENERAL"
                                    .equals(
                                            jdbcTemplate.queryForObject(
                                                    "SELECT track FROM test_questions WHERE id = ?",
                                                    String.class,
                                                    questionId))
                            ? 5
                            : 1;
            AnswerRequest request = new AnswerRequest(questionId, answer, null, null);
            runTogether(() -> testService.answer(testId, request));
            state = testService.getTest(testId);
            asked++;
        }

        assertThat(asked).isEqualTo(32);
        assertThat(count("test_questions")).isEqualTo(32);
        assertThat(runTogether(() -> resultService.complete(testId, null)))
                .hasSize(REQUESTS)
                .containsOnly(resultService.complete(testId, null));
        assertThat(count("results")).isEqualTo(1);
    }

    @Test
    @DisplayName("주인 없는 결과를 여러 명이 동시에 가져가도 한 명에게만 연결된다")
    void assignOwner() throws Exception {
        AptitudeTest test = AptitudeTest.create();
        test.decideTrack(Track.GENERAL);
        testRepository.save(test);
        resultRepository.save(Result.create(test, List.of(), "추천 이유"));
        AtomicLong accountId = new AtomicLong();

        List<Integer> assigned =
                runTogether(() -> {
                    User user =
                            userRepository.save(User.create(accountId.incrementAndGet(), "학생", 1));
                    return transactionTemplate.execute(status ->
                            resultRepository.assignOwner(
                                    user, List.of(test.getId()), LocalDateTime.now()));
                });

        assertThat(assigned).containsExactlyInAnyOrder(1, 0, 0, 0);
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    private static <T> List<T> runTogether(Callable<T> task) throws Exception {
        CountDownLatch ready = new CountDownLatch(REQUESTS);
        List<T> results = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(REQUESTS)) {
            List<Future<T>> futures = new ArrayList<>();
            for (int i = 0; i < REQUESTS; i++) {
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
