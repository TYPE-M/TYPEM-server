package com.typem.server.domain.result.repository;

import com.typem.server.domain.result.entity.Result;
import com.typem.server.domain.user.entity.User;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResultRepository extends JpaRepository<Result, String> {

    boolean existsByTestId(String testId);

    @Query("SELECT r FROM Result r JOIN FETCH r.scores s JOIN FETCH s.major WHERE r.id = :id")
    Optional<Result> findWithScoresById(@Param("id") String id);

    @Query(
            "SELECT r FROM Result r JOIN FETCH r.scores s JOIN FETCH s.major"
                    + " WHERE r.test.id = :testId")
    Optional<Result> findWithScoresByTestId(@Param("testId") String testId);

    /** 사용자의 결과를 최신순으로 준다. 점수와 전공까지 한 번에 가져온다. */
    @Query(
            "SELECT r FROM Result r JOIN FETCH r.scores s JOIN FETCH s.major"
                    + " WHERE r.user.id = :userId ORDER BY r.createdAt DESC, r.id")
    List<Result> findAllWithScoresByUserId(@Param("userId") Long userId);

    /** 사용자의 결과일 때만 그 검사의 id를 준다. */
    @Query("SELECT r.test.id FROM Result r WHERE r.id = :id AND r.user.id = :userId")
    Optional<String> findTestIdByIdAndUserId(@Param("id") String id, @Param("userId") Long userId);

    /** 주인이 없는 결과만 사용자에게 연결하고, 연결한 개수를 준다. 동시에 요청해도 한 명에게만 연결된다. */
    @Modifying(flushAutomatically = true)
    @Query(
            "UPDATE Result r SET r.user = :user, r.updatedAt = :now"
                    + " WHERE r.test.id IN :testIds AND r.user IS NULL")
    int assignOwner(
            @Param("user") User user,
            @Param("testIds") Collection<String> testIds,
            @Param("now") LocalDateTime now);
}
