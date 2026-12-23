package com.typem.server.domain.roadmap.dto;

import java.util.List;

public record MyRoadmapsResponse(List<MyRoadmap> roadmaps) {

    public record MyRoadmap(String majorId, String name, long doneCount, long totalCount) {}
}
