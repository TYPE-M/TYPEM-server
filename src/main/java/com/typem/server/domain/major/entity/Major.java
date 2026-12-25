package com.typem.server.domain.major.entity;

import com.typem.server.global.entity.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 전공. id는 backend 같은 문자열이고 바뀌지 않는다. */
@Getter
@Entity
@Table(name = "majors")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Major extends BaseEntity {

    @Id
    @Column(length = 30)
    private String id;

    @Column(nullable = false, length = 50)
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Track track;

    /** 하는 일. 아직 정해지지 않았으면 null이다. */
    @Column(length = 500)
    private String description;

    /** 하는 일을 자세히 쓴 글. 아직 정해지지 않았으면 null이다. */
    @Column(length = 1000)
    private String detail;

    /** 선배 조언. 아직 받지 못했으면 null이다. */
    @Column(columnDefinition = "TEXT")
    private String seniorAdvice;

    @Column(nullable = false)
    private int sortOrder;

    /** 전공 글의 버전. 관리자가 저장할 때마다 1씩 는다. */
    @ColumnDefault("1")
    @Column(nullable = false)
    private long contentVersion = 1;

    /** 로드맵의 버전. MajorRepository.increaseRoadmapVersion으로만 바꾼다. */
    @ColumnDefault("1")
    @Column(nullable = false, updatable = false)
    private long roadmapVersion = 1;

    @ElementCollection
    @CollectionTable(name = "major_core_skills", joinColumns = @JoinColumn(name = "major_id"))
    @OrderColumn(name = "sort_order")
    @Column(name = "name", nullable = false, length = 100)
    private List<String> coreSkills = new ArrayList<>();

    public void updateContent(
            String description,
            String detail,
            List<String> coreSkills,
            String seniorAdvice,
            LocalDateTime now) {
        this.description = description;
        this.detail = detail;
        this.coreSkills.clear();
        this.coreSkills.addAll(coreSkills);
        this.seniorAdvice = seniorAdvice;
        this.contentVersion++;
        touch(now);
    }
}
