package com.typem.server.domain.roadmap.repository;

import com.typem.server.domain.roadmap.dto.MyRoadmapsResponse.MyRoadmap;
import com.typem.server.domain.roadmap.entity.RoadmapCheck;
import com.typem.server.domain.roadmap.entity.RoadmapItem;
import java.util.Collection;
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

    @Modifying
    @Query("DELETE FROM RoadmapCheck c WHERE c.item IN :items")
    void deleteAllByItems(@Param("items") Collection<RoadmapItem> items);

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

    /** 하나라도 체크한 전공을 가장 최근에 체크한 순서로 준다. */
    @Query(
            """
            SELECT new com.typem.server.domain.roadmap.dto.MyRoadmapsResponse$MyRoadmap(
                m.id,
                m.name,
                COUNT(c),
                (SELECT COUNT(total) FROM RoadmapItem total WHERE total.stage.major.id = m.id))
            FROM RoadmapCheck c
            JOIN c.item i
            JOIN i.stage s
            JOIN s.major m
            WHERE c.user.id = :userId
            GROUP BY m.id, m.name, m.sortOrder
            ORDER BY MAX(c.createdAt) DESC, m.sortOrder
            """)
    List<MyRoadmap> findMyRoadmaps(@Param("userId") Long userId);
}
