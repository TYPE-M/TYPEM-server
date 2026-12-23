package com.typem.server.domain.major.service;

import com.typem.server.domain.major.dto.MajorDetailResponse;
import com.typem.server.domain.major.dto.MajorListResponse;
import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.major.repository.MajorRepository;
import com.typem.server.global.exception.BusinessException;
import com.typem.server.global.exception.ErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MajorService {

    private final MajorRepository majorRepository;

    /** track이 null이면 전체 전공을 준다. */
    public MajorListResponse getMajors(Track track) {
        List<Major> majors =
                track == null
                        ? majorRepository.findAllByOrderBySortOrderAsc()
                        : majorRepository.findAllByTrackOrderBySortOrderAsc(track);
        return MajorListResponse.from(majors);
    }

    public MajorDetailResponse getMajor(String majorId) {
        return majorRepository
                .findById(majorId)
                .map(MajorDetailResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.MAJOR_NOT_FOUND));
    }
}
