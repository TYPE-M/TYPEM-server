package com.typem.server.domain.roadmap.repository;

import com.typem.server.domain.roadmap.entity.RoadmapCheck;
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
}
