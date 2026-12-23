package com.typem.server.domain.roadmap.dto;

import java.util.List;

/** checkedItemIds는 로드맵 순서대로다. */
public record RoadmapProgressResponse(
        String majorId, int doneCount, int totalCount, List<String> checkedItemIds) {}
