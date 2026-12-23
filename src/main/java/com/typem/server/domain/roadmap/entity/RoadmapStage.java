package com.typem.server.domain.roadmap.entity;

import com.typem.server.domain.major.entity.Major;
import com.typem.server.global.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 전공별 로드맵의 한 단계. 단계 수는 전공마다 다를 수 있다. */
@Getter
@Entity
@Table(
        name = "roadmap_stages",
        uniqueConstraints = @UniqueConstraint(columnNames = {"major_id", "stage_number"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoadmapStage extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "major_id", nullable = false)
    private Major major;

    @Column(nullable = false)
    private int stageNumber;

    @Column(nullable = false, length = 100)
    private String title;

    @OneToMany(mappedBy = "stage")
    @OrderBy("sortOrder ASC, id ASC")
    private List<RoadmapItem> items = new ArrayList<>();

    private RoadmapStage(Major major, int stageNumber, String title) {
        this.major = major;
        this.stageNumber = stageNumber;
        this.title = title;
    }

    public static RoadmapStage create(Major major, int stageNumber, String title) {
        return new RoadmapStage(major, stageNumber, title);
    }

    public void changeTitle(String title) {
        this.title = title;
    }
}
