package com.typem.server.domain.roadmap.dto;

import jakarta.validation.constraints.NotNull;

public record RoadmapCheckRequest(@NotNull Boolean done) {}
