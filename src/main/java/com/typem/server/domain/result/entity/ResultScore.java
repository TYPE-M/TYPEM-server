package com.typem.server.domain.result.entity;

import com.typem.server.domain.major.entity.Major;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 결과에 담긴 전공 하나의 적합도와 순위. */
@Getter
@Embeddable
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ResultScore {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "major_id", nullable = false)
    private Major major;

    /** 적합도 0~100. */
    @Column(nullable = false)
    private int fit;

    /** 순위. 1부터 시작한다. */
    @Column(nullable = false)
    private int rankNumber;
}
