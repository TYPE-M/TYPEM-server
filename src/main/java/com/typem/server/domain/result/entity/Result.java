package com.typem.server.domain.result.entity;

import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.test.entity.AptitudeTest;
import com.typem.server.domain.user.entity.User;
import com.typem.server.global.entity.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 검사 결과. 검사마다 하나만 만든다. id는 공유 링크에 쓴다. */
@Getter
@Entity
@Table(name = "results")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Result extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36)
    private String id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_id", nullable = false, updatable = false, unique = true)
    private AptitudeTest test;

    /** 로그인하지 않고 만든 결과면 null이다. ResultRepository.assignOwner로만 바꾼다. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, updatable = false, length = 20)
    private Track track;

    @Column(nullable = false, length = 1000)
    private String reason;

    @ElementCollection
    @CollectionTable(name = "result_scores", joinColumns = @JoinColumn(name = "result_id"))
    private List<ResultScore> scores = new ArrayList<>();

    private Result(AptitudeTest test, List<ResultScore> scores, String reason) {
        this.test = test;
        this.track = test.getTrack();
        this.scores.addAll(scores);
        this.reason = reason;
    }

    public static Result create(AptitudeTest test, List<ResultScore> scores, String reason) {
        return new Result(test, scores, reason);
    }

    /** 주인이 없는 결과이거나 userId가 null이면 false다. */
    public boolean isOwnedBy(Long userId) {
        return user != null && user.getId().equals(userId);
    }
}
