package com.typem.server.domain.result.repository;

import com.typem.server.domain.result.entity.Result;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
