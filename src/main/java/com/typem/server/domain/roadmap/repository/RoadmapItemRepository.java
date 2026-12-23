package com.typem.server.domain.roadmap.repository;

import com.typem.server.domain.roadmap.entity.RoadmapItem;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoadmapItemRepository extends JpaRepository<RoadmapItem, String> {

    Optional<RoadmapItem> findByIdAndStageMajorId(String id, String majorId);

    int countByStageMajorId(String majorId);
}
