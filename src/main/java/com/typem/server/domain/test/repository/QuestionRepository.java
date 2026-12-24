package com.typem.server.domain.test.repository;

import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.test.entity.Question;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionRepository extends JpaRepository<Question, String> {

    /** 활성 성향 문항. 일반과 기능반이 번갈아 나온다. */
    @Query(
            "SELECT q FROM Question q WHERE q.major IS NULL AND q.active = true"
                    + " AND q.deleted = false ORDER BY q.sortOrder, q.track")
    List<Question> findTypeQuestions();

    /** 타입의 활성 세부 문항. 전공 순서, 문항 순서대로 준다. */
    @Query(
            "SELECT q FROM Question q JOIN FETCH q.major m WHERE m.track = :track AND q.active = true"
                    + " AND q.deleted = false ORDER BY m.sortOrder, q.sortOrder")
    List<Question> findMajorQuestions(@Param("track") Track track);

    /** 삭제한 문항은 빼고, 조건이 null이면 거르지 않는다. 성향 문항, 전공 순서로 준다. */
    @Query(
            """
            SELECT q FROM Question q
            LEFT JOIN q.major m
            WHERE q.deleted = false
            AND (:track IS NULL OR q.track = :track)
            AND (:majorId IS NULL OR m.id = :majorId)
            AND (:active IS NULL OR q.active = :active)
            ORDER BY m.sortOrder, q.track, q.sortOrder
            """)
    List<Question> search(
            @Param("track") Track track,
            @Param("majorId") String majorId,
            @Param("active") Boolean active);

    /** 삭제한 문항은 없는 것으로 본다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT q FROM Question q WHERE q.id = :id AND q.deleted = false")
    Optional<Question> findByIdForUpdate(@Param("id") String id);

    /** 전공의 마지막 문항 순서. 문항이 없으면 0이다. id를 다시 쓰지 않도록 삭제한 문항도 센다. */
    @Query("SELECT COALESCE(MAX(q.sortOrder), 0) FROM Question q WHERE q.major.id = :majorId")
    int findLastSortOrder(@Param("majorId") String majorId);
}
