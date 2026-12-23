package com.typem.server.domain.auth.dto;

/** DataGSM 계정에서 우리가 쓰는 정보만 담는다. 학생이 아니면 grade가 null이다. */
public record DataGsmAccount(Long id, String name, Integer grade) {}
