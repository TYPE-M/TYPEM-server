package com.typem.server.domain.admin.service;

import com.typem.server.domain.admin.dto.UpdateRoadmapRequest;
import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.repository.MajorRepository;
import com.typem.server.domain.roadmap.dto.RoadmapResponse;
import com.typem.server.domain.roadmap.entity.RoadmapItem;
import com.typem.server.domain.roadmap.entity.RoadmapStage;
import com.typem.server.domain.roadmap.repository.RoadmapCheckRepository;
import com.typem.server.domain.roadmap.repository.RoadmapItemRepository;
import com.typem.server.domain.roadmap.repository.RoadmapStageRepository;
import com.typem.server.global.exception.BusinessException;
import com.typem.server.global.exception.ErrorCode;
import jakarta.persistence.EntityManager;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AdminRoadmapService {

    private static final int NEW_ID_LENGTH = 12;

    private final MajorRepository majorRepository;
    private final RoadmapStageRepository roadmapStageRepository;
    private final RoadmapItemRepository roadmapItemRepository;
    private final RoadmapCheckRepository roadmapCheckRepository;
    private final EntityManager entityManager;

    /** 로드맵을 요청한 내용으로 바꾼다. 남아 있는 항목은 행을 그대로 두고 고쳐서 체크 기록을 유지한다. */
    public RoadmapResponse update(String majorId, UpdateRoadmapRequest request) {
        Major major =
                majorRepository
                        .findByIdForUpdate(majorId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.MAJOR_NOT_FOUND));
        // 먼저 저장한 사람이 지운 항목이 있어도 404가 아니라 충돌로 알리도록 항목보다 먼저 확인한다.
        if (request.version() != null && request.version() != major.getRoadmapVersion()) {
            throw new BusinessException(ErrorCode.EDIT_CONFLICT);
        }
        Map<String, RoadmapItem> items =
                roadmapItemRepository.findAllByMajorIdForUpdate(major.getId()).stream()
                        .collect(Collectors.toMap(RoadmapItem::getId, Function.identity()));
        Set<String> keptIds = validateItemIds(request, items.keySet());

        Map<Integer, RoadmapStage> oldStages =
                roadmapStageRepository.findAllByMajorId(major.getId()).stream()
                        .collect(
                                Collectors.toMap(
                                        RoadmapStage::getStageNumber,
                                        Function.identity(),
                                        (first, second) -> first,
                                        HashMap::new));
        int stageNumber = 1;
        for (UpdateRoadmapRequest.Stage requested : request.stages()) {
            RoadmapStage stage = oldStages.remove(stageNumber);
            if (stage == null) {
                stage = RoadmapStage.create(major, stageNumber, requested.title());
                entityManager.persist(stage);
            }
            stage.changeTitle(requested.title());
            updateItems(stage, requested.items(), items);
            stageNumber++;
        }

        removeItems(
                items.values().stream().filter(item -> !keptIds.contains(item.getId())).toList());
        // 요청보다 뒤에 있던 단계. 남길 항목은 위에서 다른 단계로 옮겼다.
        oldStages.values().forEach(entityManager::remove);

        // 단계에 담긴 항목을 DB에서 새로 읽어 응답을 만든다.
        entityManager.flush();
        majorRepository.increaseRoadmapVersion(majorId);
        entityManager.clear();
        return RoadmapResponse.of(
                majorId,
                major.getRoadmapVersion() + 1,
                roadmapStageRepository.findAllWithItemsByMajorId(majorId));
    }

    /** 요청에 있는 기존 항목의 id를 준다. 중복되거나 이 전공의 항목이 아니면 에러다. */
    private static Set<String> validateItemIds(
            UpdateRoadmapRequest request, Set<String> existingIds) {
        List<String> requestedIds =
                request.stages().stream()
                        .flatMap(stage -> stage.items().stream())
                        .map(UpdateRoadmapRequest.Item::itemId)
                        .filter(Objects::nonNull)
                        .toList();
        Set<String> uniqueIds = new HashSet<>(requestedIds);
        if (uniqueIds.size() != requestedIds.size()) {
            throw new BusinessException(ErrorCode.DUPLICATE_ROADMAP_ITEM);
        }
        if (!existingIds.containsAll(uniqueIds)) {
            throw new BusinessException(ErrorCode.ROADMAP_ITEM_NOT_FOUND);
        }
        return uniqueIds;
    }

    private void updateItems(
            RoadmapStage stage,
            List<UpdateRoadmapRequest.Item> requestedItems,
            Map<String, RoadmapItem> existingItems) {
        int sortOrder = 1;
        for (UpdateRoadmapRequest.Item requested : requestedItems) {
            boolean isNew = requested.itemId() == null;
            RoadmapItem item =
                    isNew
                            ? RoadmapItem.create(newItemId(stage.getMajor().getId()))
                            : existingItems.get(requested.itemId());
            UpdateRoadmapRequest.Resource resource = requested.resource();
            item.update(
                    stage,
                    sortOrder,
                    requested.text(),
                    resource == null ? null : resource.title(),
                    resource == null ? null : resource.url());
            if (isNew) {
                entityManager.persist(item);
            }
            sortOrder++;
        }
    }

    private void removeItems(Collection<RoadmapItem> removed) {
        if (removed.isEmpty()) {
            return;
        }
        roadmapCheckRepository.deleteAllByItems(removed);
        removed.forEach(entityManager::remove);
    }

    /** 지운 항목의 id를 다시 쓰지 않도록 번호 대신 무작위 값을 붙인다. */
    private static String newItemId(String majorId) {
        String random = UUID.randomUUID().toString().replace("-", "");
        return majorId + "-" + random.substring(0, NEW_ID_LENGTH);
    }
}
