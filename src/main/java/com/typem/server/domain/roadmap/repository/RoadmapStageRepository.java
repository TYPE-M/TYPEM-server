package com.typem.server.domain.roadmap.repository;

import com.typem.server.domain.roadmap.entity.RoadmapStage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoadmapStageRepository extends JpaRepository<RoadmapStage, Long> {

    /** 단계와 항목을 한 번에 가져온다. 항목이 없는 단계도 포함한다. */
    @Query(
            """
            SELECT s FROM RoadmapStage s
            LEFT JOIN FETCH s.items
            WHERE s.major.id = :majorId
            ORDER BY s.stageNumber
            """)
    List<RoadmapStage> findAllWithItemsByMajorId(@Param("majorId") String majorId);

    List<RoadmapStage> findAllByMajorId(String majorId);
}
