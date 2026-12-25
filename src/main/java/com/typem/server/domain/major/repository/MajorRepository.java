package com.typem.server.domain.major.repository;

import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.entity.Track;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MajorRepository extends JpaRepository<Major, String> {

    List<Major> findAllByOrderBySortOrderAsc();

    List<Major> findAllByTrackOrderBySortOrderAsc(Track track);

    @Query("SELECT m FROM Major m LEFT JOIN FETCH m.coreSkills ORDER BY m.sortOrder")
    List<Major> findAllWithCoreSkills();

    /** 전공을 잠그고 가져온다. 같은 전공을 고치는 요청이 하나씩 처리된다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Major m WHERE m.id = :id")
    Optional<Major> findByIdForUpdate(@Param("id") String id);

    /** 로드맵 버전을 1 올린다. 전공 글의 수정일이 바뀌지 않도록 엔티티를 거치지 않는다. */
    @Modifying
    @Query("UPDATE Major m SET m.roadmapVersion = m.roadmapVersion + 1 WHERE m.id = :id")
    void increaseRoadmapVersion(@Param("id") String id);

    /** 타입의 전공을 모두 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Major m WHERE m.track = :track ORDER BY m.id")
    List<Major> findAllByTrackForUpdate(@Param("track") Track track);
}
