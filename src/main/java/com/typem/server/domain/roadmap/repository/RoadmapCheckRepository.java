package com.typem.server.domain.roadmap.repository;

import com.typem.server.domain.roadmap.entity.RoadmapCheck;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoadmapCheckRepository extends JpaRepository<RoadmapCheck, Long> {

    boolean existsByUserIdAndItemId(Long userId, String itemId);

    int countByUserIdAndItemStageMajorId(Long userId, String majorId);

    @Modifying
    @Query("DELETE FROM RoadmapCheck c WHERE c.user.id = :userId AND c.item.id = :itemId")
    void deleteByUserIdAndItemId(@Param("userId") Long userId, @Param("itemId") String itemId);

    /** 전공에서 체크한 항목의 id를 로드맵 순서대로 준다. */
    @Query(
            """
            SELECT i.id FROM RoadmapCheck c
            JOIN c.item i
            JOIN i.stage s
            WHERE c.user.id = :userId AND s.major.id = :majorId
            ORDER BY s.stageNumber, i.sortOrder, i.id
            """)
    List<String> findCheckedItemIds(@Param("userId") Long userId, @Param("majorId") String majorId);
}
