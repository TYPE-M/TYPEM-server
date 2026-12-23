package com.typem.server.domain.roadmap.service;

import com.typem.server.domain.major.repository.MajorRepository;
import com.typem.server.domain.roadmap.dto.MyRoadmapsResponse;
import com.typem.server.domain.roadmap.dto.RoadmapCheckResponse;
import com.typem.server.domain.roadmap.dto.RoadmapProgressResponse;
import com.typem.server.domain.roadmap.entity.RoadmapCheck;
import com.typem.server.domain.roadmap.entity.RoadmapItem;
import com.typem.server.domain.roadmap.repository.RoadmapCheckRepository;
import com.typem.server.domain.roadmap.repository.RoadmapItemRepository;
import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import com.typem.server.global.exception.BusinessException;
import com.typem.server.global.exception.ErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoadmapCheckService {

    private final RoadmapCheckRepository roadmapCheckRepository;
    private final RoadmapItemRepository roadmapItemRepository;
    private final MajorRepository majorRepository;
    private final UserRepository userRepository;

    public MyRoadmapsResponse getMyRoadmaps(Long userId) {
        return new MyRoadmapsResponse(roadmapCheckRepository.findMyRoadmaps(userId));
    }

    public RoadmapProgressResponse getProgress(Long userId, String majorId) {
        validateMajor(majorId);
        List<String> checkedItemIds = roadmapCheckRepository.findCheckedItemIds(userId, majorId);
        return new RoadmapProgressResponse(
                majorId,
                checkedItemIds.size(),
                roadmapItemRepository.countByStageMajorId(majorId),
                checkedItemIds);
    }

    /** 항목을 체크하거나 해제한다. 이미 그 상태면 아무것도 바꾸지 않는다. */
    @Transactional
    public RoadmapCheckResponse check(Long userId, String majorId, String itemId, boolean done) {
        // 같은 사용자의 요청을 하나씩 처리한다. 먼저 끝난 요청의 체크를 볼 수 있도록 가장 먼저 잠근다.
        User user =
                userRepository
                        .findByIdForUpdate(userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        validateMajor(majorId);
        RoadmapItem item =
                roadmapItemRepository
                        .findByIdAndStageMajorId(itemId, majorId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ROADMAP_ITEM_NOT_FOUND));
        if (!done) {
            roadmapCheckRepository.deleteByUserIdAndItemId(userId, item.getId());
        } else if (!roadmapCheckRepository.existsByUserIdAndItemId(userId, item.getId())) {
            roadmapCheckRepository.save(RoadmapCheck.create(user, item));
        }
        return new RoadmapCheckResponse(
                majorId,
                roadmapCheckRepository.countByUserIdAndItemStageMajorId(userId, majorId),
                roadmapItemRepository.countByStageMajorId(majorId));
    }

    private void validateMajor(String majorId) {
        if (!majorRepository.existsById(majorId)) {
            throw new BusinessException(ErrorCode.MAJOR_NOT_FOUND);
        }
    }
}
