package com.typem.server.domain.admin.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 로드맵 전체. 배열 순서가 단계와 항목의 순서다.
 *
 * @param version 고치기 시작할 때 받은 버전. null이면 비교하지 않고 저장한다
 */
public record UpdateRoadmapRequest(@NotEmpty List<@NotNull @Valid Stage> stages, Long version) {

    public record Stage(
            @NotBlank @Size(max = 100) String title, @NotEmpty List<@NotNull @Valid Item> items) {}

    /**
     * @param itemId 새 항목이면 null
     * @param resource 추천 자료가 없으면 null
     */
    public record Item(
            String itemId, @NotBlank @Size(max = 255) String text, @Valid Resource resource) {}

    public record Resource(
            @NotBlank @Size(max = 255) String title,
            @NotNull
                    @Size(max = 1000)
                    @Pattern(
                            regexp = "(?i)https?://[^\\s/]\\S*",
                            message = "http:// 또는 https://로 시작하는 주소여야 합니다")
                    String url) {}
}
