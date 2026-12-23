package com.typem.server.domain.user.entity;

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

/** 사용자. DataGSM 계정 하나에 하나만 만든다. */
@Getter
@Entity
@Table(name = "users")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false, unique = true)
    private Long datagsmAccountId;

    /** DataGSM에 학생, 선생님 정보가 없는 계정은 null이다. */
    @Column(length = 50)
    private String name;

    /** 학생이 아니면 null이다. */
    private Integer grade;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Role role;

    private User(Long datagsmAccountId, String name, Integer grade) {
        this.datagsmAccountId = datagsmAccountId;
        this.name = name;
        this.grade = grade;
        this.role = Role.USER;
    }

    public static User create(Long datagsmAccountId, String name, Integer grade) {
        return new User(datagsmAccountId, name, grade);
    }

    public void updateProfile(String name, Integer grade) {
        this.name = name;
        this.grade = grade;
    }
}
