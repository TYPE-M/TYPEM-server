package com.typem.server.domain.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 전공 글 전체를 바꾼다. 선배 조언만 비울 수 있다.
 *
 * @param seniorAdvice TEXT 컬럼(65,535바이트)에 한글이 들어갈 수 있는 길이까지 받는다
 * @param version 고치기 시작할 때 받은 버전. null이면 비교하지 않고 저장한다
 */
public record UpdateMajorRequest(
        @NotBlank @Size(max = 500) String description,
        @NotBlank @Size(max = 1000) String detail,
        @NotNull List<@NotBlank @Size(max = 100) String> coreSkills,
        @Size(max = 21845) String seniorAdvice,
        Long version) {}
