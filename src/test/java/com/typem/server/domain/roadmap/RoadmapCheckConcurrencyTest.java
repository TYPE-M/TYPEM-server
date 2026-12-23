package com.typem.server.domain.roadmap;

import static org.assertj.core.api.Assertions.assertThat;

import com.typem.server.domain.roadmap.dto.RoadmapCheckResponse;
import com.typem.server.domain.roadmap.repository.RoadmapCheckRepository;
import com.typem.server.domain.roadmap.service.RoadmapCheckService;
import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import java.util.ArrayList;
import java.util.List;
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
    "classpath:db/migration/V7__insert_roadmaps.sql"
})
@Sql(
        scripts = "/sql/clean-roadmap-checks.sql",
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class RoadmapCheckConcurrencyTest {

    private static final int REQUESTS = 4;

    @Autowired private RoadmapCheckService roadmapCheckService;
    @Autowired private RoadmapCheckRepository roadmapCheckRepository;
    @Autowired private UserRepository userRepository;

    @Test
    @DisplayName("같은 항목을 동시에 체크하고 해제해도 모두 성공하고 한 번만 저장된다")
    void sameItem() throws Exception {
        Long userId = userRepository.save(User.create(1L, "김학생", 1)).getId();

        assertThat(checkTogether(userId, true))
                .hasSize(REQUESTS)
                .containsOnly(new RoadmapCheckResponse("backend", 1, 24));
        assertThat(roadmapCheckRepository.count()).isEqualTo(1);

        assertThat(checkTogether(userId, false))
                .hasSize(REQUESTS)
                .containsOnly(new RoadmapCheckResponse("backend", 0, 24));
        assertThat(roadmapCheckRepository.count()).isZero();
    }

    private List<RoadmapCheckResponse> checkTogether(Long userId, boolean done) throws Exception {
        CountDownLatch ready = new CountDownLatch(REQUESTS);
        List<RoadmapCheckResponse> responses = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(REQUESTS)) {
            List<Future<RoadmapCheckResponse>> futures = new ArrayList<>();
            for (int i = 0; i < REQUESTS; i++) {
                futures.add(
                        executor.submit(() -> {
                            ready.countDown();
                            ready.await();
                            return roadmapCheckService.check(userId, "backend", "be-1-1", done);
                        }));
            }
            for (Future<RoadmapCheckResponse> future : futures) {
                responses.add(future.get(10, TimeUnit.SECONDS));
            }
        }
        return responses;
    }
}
