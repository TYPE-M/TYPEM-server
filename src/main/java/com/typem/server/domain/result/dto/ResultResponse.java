package com.typem.server.domain.result.dto;

import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.result.entity.Result;
import com.typem.server.domain.result.entity.ResultScore;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * 공유 링크로 누구나 보므로 사용자 정보와 testId는 넣지 않는다.
 *
 * @param reason 추천 이유. 검사한 사람인지 알 수 없으면 null이다
 */
public record ResultResponse(
        String resultId,
        Track type,
        List<TopMajor> top,
        List<Score> scores,
        String reason,
        LocalDateTime createdAt) {

    private static final int TOP_SIZE = 3;

    public record TopMajor(String majorId, String name, int fit) {}

    public record Score(String majorId, int fit) {}

    public static ResultResponse from(Result result) {
        return of(result, result.getReason());
    }

    public static ResultResponse withoutReason(Result result) {
        return of(result, null);
    }

    private static ResultResponse of(Result result, String reason) {
        List<ResultScore> ranked =
                result.getScores().stream()
                        .sorted(Comparator.comparingInt(ResultScore::getRankNumber))
                        .toList();
        return new ResultResponse(
                result.getId(),
                result.getTrack(),
                ranked.stream()
                        .limit(TOP_SIZE)
                        .map(score ->
                                new TopMajor(
                                        score.getMajor().getId(),
                                        score.getMajor().getName(),
                                        score.getFit()))
                        .toList(),
                ranked.stream()
                        .map(score -> new Score(score.getMajor().getId(), score.getFit()))
                        .toList(),
                reason,
                result.getCreatedAt());
    }
}
