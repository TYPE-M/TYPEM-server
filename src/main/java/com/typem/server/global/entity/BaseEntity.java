package com.typem.server.global.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import java.time.LocalDateTime;
import lombok.Getter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/** 생성일과 수정일을 자동으로 채운다. 엔티티는 이 클래스를 상속한다. */
@Getter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    /** 연관 컬렉션만 바뀌면 수정일이 자동으로 채워지지 않으므로, 그런 엔티티에서 부른다. */
    protected void touch(LocalDateTime now) {
        this.updatedAt = now;
    }
}
