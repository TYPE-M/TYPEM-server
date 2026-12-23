package com.typem.server.domain.test.repository;

import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.test.entity.Question;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionRepository extends JpaRepository<Question, String> {

    /** 활성 성향 문항. 일반과 기능반이 번갈아 나온다. */
    @Query(
            "SELECT q FROM Question q WHERE q.major IS NULL AND q.active = true"
                    + " ORDER BY q.sortOrder, q.track")
    List<Question> findTypeQuestions();

    /** 타입의 활성 세부 문항. 전공 순서, 문항 순서대로 준다. */
    @Query(
            "SELECT q FROM Question q JOIN FETCH q.major m WHERE m.track = :track AND q.active = true"
                    + " ORDER BY m.sortOrder, q.sortOrder")
    List<Question> findMajorQuestions(@Param("track") Track track);
}
