package com.typem.server.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/** 에러 응답에 쓰는 코드. 기능을 만들면서 필요한 코드를 추가한다. */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "요청 값이 올바르지 않습니다."),
    QUESTION_NOT_IN_TEST(HttpStatus.BAD_REQUEST, "이 검사에서 낸 문항이 아닙니다."),
    DUPLICATE_ROADMAP_ITEM(HttpStatus.BAD_REQUEST, "같은 로드맵 항목이 두 번 들어 있습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
    INVALID_AUTH_CODE(HttpStatus.UNAUTHORIZED, "로그인 코드가 올바르지 않거나 만료되었습니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "다시 로그인해 주세요."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 대상을 찾을 수 없습니다."),
    MAJOR_NOT_FOUND(HttpStatus.NOT_FOUND, "전공을 찾을 수 없습니다."),
    TEST_NOT_FOUND(HttpStatus.NOT_FOUND, "검사를 찾을 수 없습니다."),
    RESULT_NOT_FOUND(HttpStatus.NOT_FOUND, "결과를 찾을 수 없습니다."),
    ROADMAP_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "로드맵 항목을 찾을 수 없습니다."),
    QUESTION_NOT_FOUND(HttpStatus.NOT_FOUND, "문항을 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 HTTP 메서드입니다."),
    CONFLICT(HttpStatus.CONFLICT, "지금 상태에서는 처리할 수 없는 요청입니다."),
    TYPE_ANSWER_LOCKED(HttpStatus.CONFLICT, "세부 검사가 시작되어 성향 답을 바꿀 수 없습니다."),
    TYPE_CHOICE_NOT_ALLOWED(HttpStatus.CONFLICT, "성향 검사가 동점일 때만 타입을 고를 수 있습니다."),
    MAJOR_CHOICE_NOT_ALLOWED(HttpStatus.CONFLICT, "점수가 비슷한 후보 전공만 고를 수 있습니다."),
    TEST_NOT_FINISHED(HttpStatus.CONFLICT, "아직 끝나지 않은 검사입니다."),
    TEST_ALREADY_COMPLETED(HttpStatus.CONFLICT, "결과가 나온 검사의 답은 바꿀 수 없습니다."),
    TYPE_QUESTION_LOCKED(HttpStatus.CONFLICT, "성향 문항은 비활성화하거나 삭제할 수 없습니다."),
    NOT_ENOUGH_QUESTIONS(HttpStatus.CONFLICT, "활성 문항이 모자라 비활성화하거나 삭제할 수 없습니다. 새 문항을 먼저 추가해 주세요."),
    EDIT_CONFLICT(HttpStatus.CONFLICT, "그 사이 다른 곳에서 먼저 저장했습니다. 새 내용을 불러온 뒤 다시 저장해 주세요."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 요청 형식입니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버에 문제가 발생했습니다."),
    DATAGSM_ERROR(HttpStatus.BAD_GATEWAY, "DataGSM 서버와 통신하지 못했습니다.");

    private final HttpStatus status;
    private final String message;
}
