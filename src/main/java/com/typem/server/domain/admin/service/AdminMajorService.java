package com.typem.server.domain.admin.service;

import com.typem.server.domain.admin.dto.AdminMajorListResponse;
import com.typem.server.domain.admin.dto.AdminMajorResponse;
import com.typem.server.domain.admin.dto.UpdateMajorRequest;
import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.repository.MajorRepository;
import com.typem.server.global.exception.BusinessException;
import com.typem.server.global.exception.ErrorCode;
import java.time.Clock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Transactional
public class AdminMajorService {

    private final MajorRepository majorRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public AdminMajorListResponse getMajors() {
        return AdminMajorListResponse.from(majorRepository.findAllWithCoreSkills());
    }

    public AdminMajorResponse update(String majorId, UpdateMajorRequest request) {
        Major major =
                majorRepository
                        .findByIdForUpdate(majorId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.MAJOR_NOT_FOUND));
        if (request.version() != null && request.version() != major.getContentVersion()) {
            throw new BusinessException(ErrorCode.EDIT_CONFLICT);
        }
        major.updateContent(
                request.description(),
                request.detail(),
                request.coreSkills(),
                StringUtils.hasText(request.seniorAdvice()) ? request.seniorAdvice() : null,
                LocalDateTime.now(clock));
        // 응답에 저장된 수정일을 넣으려고 먼저 반영한다.
        majorRepository.flush();
        return AdminMajorResponse.from(major);
    }
}
