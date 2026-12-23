package com.typem.server.domain.test.repository;

import com.typem.server.domain.test.entity.TestQuestion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TestQuestionRepository extends JpaRepository<TestQuestion, Long> {

    /** 검사에서 낸 문항을 낸 순서대로 준다. */
    @Query(
            "SELECT q FROM TestQuestion q LEFT JOIN FETCH q.major"
                    + " WHERE q.test.id = :testId ORDER BY q.questionNumber")
    List<TestQuestion> findAllInTest(@Param("testId") String testId);

    @Modifying
    @Query("DELETE FROM TestQuestion q WHERE q.test.id = :testId")
    void deleteAllInTest(@Param("testId") String testId);
}
