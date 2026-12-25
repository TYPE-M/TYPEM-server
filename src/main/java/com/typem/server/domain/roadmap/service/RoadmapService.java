package com.typem.server.domain.roadmap.service;

import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.repository.MajorRepository;
import com.typem.server.domain.roadmap.dto.RoadmapResponse;
import com.typem.server.domain.roadmap.repository.RoadmapStageRepository;
import com.typem.server.global.exception.BusinessException;
import com.typem.server.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoadmapService {

    private final MajorRepository majorRepository;
    private final RoadmapStageRepository roadmapStageRepository;

    /** 로드맵 내용이 아직 없는 전공은 빈 단계 목록을 준다. */
    public RoadmapResponse getRoadmap(String majorId) {
        Major major =
                majorRepository
                        .findById(majorId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.MAJOR_NOT_FOUND));
        return RoadmapResponse.of(
                major.getId(),
                major.getRoadmapVersion(),
                roadmapStageRepository.findAllWithItemsByMajorId(major.getId()));
    }
}
