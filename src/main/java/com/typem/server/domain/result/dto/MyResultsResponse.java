package com.typem.server.domain.result.dto;

import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.result.dto.ResultResponse.TopMajor;
import com.typem.server.domain.result.entity.Result;
import java.time.LocalDateTime;
import java.util.List;

public record MyResultsResponse(List<MyResult> results) {

    public record MyResult(
            String resultId, Track type, List<TopMajor> top, LocalDateTime createdAt) {}

    public static MyResultsResponse from(List<Result> results) {
        return new MyResultsResponse(
                results.stream()
                        .map(ResultResponse::from)
                        .map(result ->
                                new MyResult(
                                        result.resultId(),
                                        result.type(),
                                        result.top(),
                                        result.createdAt()))
                        .toList());
    }
}
