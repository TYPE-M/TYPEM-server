package com.typem.server.domain.roadmap.dto;

import com.typem.server.domain.roadmap.entity.RoadmapItem;
import com.typem.server.domain.roadmap.entity.RoadmapStage;
import java.util.List;

/**
 * 전공 로드맵.
 *
 * @param version 로드맵의 버전. 관리자가 수정할 때 그대로 보낸다
 * @param totalCount 모든 단계의 항목 수를 더한 값
 */
public record RoadmapResponse(String majorId, long version, int totalCount, List<Stage> stages) {

    public record Stage(int stage, String title, List<Item> items) {

        private static Stage from(RoadmapStage stage) {
            return new Stage(
                    stage.getStageNumber(),
                    stage.getTitle(),
                    stage.getItems().stream().map(Item::from).toList());
        }
    }

    /** resource는 추천 자료가 없으면 null이다. */
    public record Item(String itemId, String text, Resource resource) {

        private static Item from(RoadmapItem item) {
            Resource resource =
                    item.hasResource()
                            ? new Resource(item.getResourceTitle(), item.getResourceUrl())
                            : null;
            return new Item(item.getId(), item.getContent(), resource);
        }
    }

    public record Resource(String title, String url) {}

    public static RoadmapResponse of(
            String majorId, long version, List<RoadmapStage> roadmapStages) {
        List<Stage> stages = roadmapStages.stream().map(Stage::from).toList();
        int totalCount = stages.stream().mapToInt(stage -> stage.items().size()).sum();
        return new RoadmapResponse(majorId, version, totalCount, stages);
    }
}
