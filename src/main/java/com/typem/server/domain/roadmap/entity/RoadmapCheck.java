package com.typem.server.domain.roadmap.entity;

import com.typem.server.domain.user.entity.User;
import com.typem.server.global.entity.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 사용자가 체크한 로드맵 항목. 체크를 해제하면 지운다. */
@Getter
@Entity
@Table(
        name = "roadmap_checks",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "item_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoadmapCheck extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false, updatable = false)
    private RoadmapItem item;

    private RoadmapCheck(User user, RoadmapItem item) {
        this.user = user;
        this.item = item;
    }

    public static RoadmapCheck create(User user, RoadmapItem item) {
        return new RoadmapCheck(user, item);
    }
}
