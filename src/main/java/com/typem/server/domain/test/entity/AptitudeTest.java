package com.typem.server.domain.test.entity;

import com.typem.server.domain.major.entity.Track;
import com.typem.server.global.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 전공 매칭 검사 한 번. */
@Getter
@Entity
@Table(name = "tests")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AptitudeTest extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36)
    private String id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private TestPhase phase = TestPhase.TYPE;

    /** 성향 검사가 끝나기 전에는 null이다. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 20)
    private Track track;

    /** 성향 점수가 동점이라 사용자가 직접 골랐으면 true다. */
    @Column(nullable = false)
    private boolean typeTie;

    /** 상위 전공 점수가 비슷할 때 사용자가 고른 전공의 id. 고르지 않았으면 null이다. */
    @Column(length = 30)
    private String chosenMajorId;

    public static AptitudeTest create() {
        return new AptitudeTest();
    }

    /** 성향 점수로 타입이 정해져 세부 검사로 넘어간다. */
    public void decideTrack(Track track) {
        startMajorPhase(track, false);
    }

    /** 동점이라 사용자가 고른 타입으로 세부 검사로 넘어간다. */
    public void chooseTrack(Track track) {
        startMajorPhase(track, true);
    }

    public void chooseMajor(String majorId) {
        this.chosenMajorId = majorId;
    }

    /** 답이 바뀌면 후보도 달라질 수 있어 고른 전공을 지운다. */
    public void clearChosenMajor() {
        this.chosenMajorId = null;
    }

    private void startMajorPhase(Track track, boolean typeTie) {
        this.phase = TestPhase.MAJOR;
        this.track = track;
        this.typeTie = typeTie;
    }
}
