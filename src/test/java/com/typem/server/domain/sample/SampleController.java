package com.typem.server.domain.sample;

import com.typem.server.global.exception.BusinessException;
import com.typem.server.global.exception.ErrorCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 공통 설정을 확인하는 테스트용 컨트롤러. 실제 서버에는 포함되지 않는다. */
@RestController
class SampleController {

    record SampleRequest(@NotBlank String name) {}

    @GetMapping({"/majors/sample", "/admin/sample", "/users/me", "/users/me/sample"})
    String ok() {
        return "ok";
    }

    @PostMapping("/auth/logout")
    String logout() {
        return "ok";
    }

    @PostMapping("/tests/sample")
    String validate(@Valid @RequestBody SampleRequest request) {
        return request.name();
    }

    @GetMapping("/majors/business-error")
    String businessError() {
        throw new BusinessException(ErrorCode.NOT_FOUND);
    }

    @GetMapping("/majors/unexpected-error")
    String unexpectedError() {
        throw new IllegalStateException("내부 정보");
    }

    @GetMapping("/majors/denied")
    String denied() {
        throw new AccessDeniedException("denied");
    }
}
