package com.typem.server.domain.roadmap.repository;

import com.typem.server.domain.roadmap.entity.RoadmapItem;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoadmapItemRepository extends JpaRepository<RoadmapItem, String> {

    /** 전공의 항목을 가져온다. 체크를 저장하는 동안 관리자가 이 항목을 지우지 못하게 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT i FROM RoadmapItem i WHERE i.id = :id AND i.stage.major.id = :majorId")
    Optional<RoadmapItem> findInMajorForShare(
            @Param("id") String id, @Param("majorId") String majorId);

    /** 전공의 항목을 모두 잠그고 가져온다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM RoadmapItem i WHERE i.stage.major.id = :majorId ORDER BY i.id")
    List<RoadmapItem> findAllByMajorIdForUpdate(@Param("majorId") String majorId);

    int countByStageMajorId(String majorId);
}
