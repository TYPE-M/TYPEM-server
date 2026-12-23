package com.typem.server.domain.roadmap.entity;

import com.typem.server.global.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 로드맵 단계 안의 항목. id는 체크 기록에 쓰므로 한 번 정하면 바꾸지 않는다. */
@Getter
@Entity
@Table(name = "roadmap_items")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoadmapItem extends BaseEntity {

    @Id
    @Column(length = 30)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private RoadmapStage stage;

    @Column(nullable = false)
    private String content;

    /** 추천 자료 이름. 추천 자료가 없으면 resourceUrl과 함께 null이다. */
    private String resourceTitle;

    @Column(length = 1000)
    private String resourceUrl;

    @Column(nullable = false)
    private int sortOrder;

    public boolean hasResource() {
        return resourceUrl != null;
    }
}
