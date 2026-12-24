package com.typem.server.domain.test.entity;

import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.entity.Track;
import com.typem.server.global.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 기본 문항. */
@Getter
@Entity
@Table(name = "questions")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Question extends BaseEntity {

    @Id
    @Column(length = 30)
    private String id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Track track;

    /** 성향 문항이면 null이다. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "major_id")
    private Major major;

    @Column(nullable = false)
    private String text;

    @Column(nullable = false)
    private int sortOrder;

    /** false면 새 검사에 내지 않는다. 이미 낸 문항은 그대로 둔다. */
    @ColumnDefault("true")
    @Column(nullable = false)
    private boolean active = true;

    /** 삭제한 문항. 이미 낸 검사가 참조하고 id를 다시 쓰지 않도록 행은 남긴다. */
    @ColumnDefault("false")
    @Column(nullable = false)
    private boolean deleted = false;

    private Question(String id, Major major, String text, int sortOrder) {
        this.id = id;
        this.track = major.getTrack();
        this.major = major;
        this.text = text;
        this.sortOrder = sortOrder;
    }

    /** 세부 문항을 만든다. 성향 문항은 개수가 정해져 있어 추가하지 않는다. */
    public static Question create(String id, Major major, String text, int sortOrder) {
        return new Question(id, major, text, sortOrder);
    }

    public boolean isTypeQuestion() {
        return major == null;
    }

    public void changeText(String text) {
        this.text = text;
    }

    public void changeActive(boolean active) {
        this.active = active;
    }

    public void delete() {
        this.deleted = true;
    }
}
