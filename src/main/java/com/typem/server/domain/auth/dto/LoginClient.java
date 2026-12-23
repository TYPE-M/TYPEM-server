package com.typem.server.domain.auth.dto;

/** 로그인을 시작한 웹. DataGSM에서 돌아갈 주소를 고를 때만 쓰고, 권한과는 관계없다. */
public enum LoginClient {
    STUDENT,
    ADMIN
}
