package com.typem.server.domain.ai.service;

import com.typem.server.domain.ai.dto.AiQuestionRequest;
import com.typem.server.domain.ai.dto.AiReasonRequest;
import com.typem.server.global.config.AppProperties;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * AI 서버(TYPEM-ai) 호출. 실패하면 예외 대신 빈 값을 주고, 부른 쪽은 기본 문항과 기본 문구를 쓴다.
 *
 * <p>오래 걸릴 수 있으므로 트랜잭션 안에서 부르지 않는다. 답변 내용과 AI가 만든 문장은 로그에 남기지 않는다.
 */
@Slf4j
@Component
public class AiClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(1);

    /** AI 서버는 최대 6초 안에 답한다. */
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(7);

    private static final int MAX_QUESTION_LENGTH = 255;
    private static final int MAX_REASON_LENGTH = 1000;

    /** 설정이 비어 있으면 null이다. */
    private final RestClient restClient;

    private record QuestionResponse(String text) {}

    private record ReasonResponse(String reason) {}

    public AiClient(AppProperties appProperties) {
        AppProperties.Ai properties = appProperties.ai();
        if (!StringUtils.hasText(properties.url()) || !StringUtils.hasText(properties.key())) {
            log.info("AI 서버 설정이 비어 있어 기본 문항과 기본 추천 이유만 씁니다.");
            this.restClient = null;
            return;
        }
        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(
                        HttpClient.newBuilder()
                                .version(HttpClient.Version.HTTP_1_1)
                                .connectTimeout(CONNECT_TIMEOUT)
                                .build());
        requestFactory.setReadTimeout(READ_TIMEOUT);
        this.restClient =
                RestClient.builder()
                        .requestFactory(requestFactory)
                        .baseUrl(properties.url())
                        .defaultHeader("X-API-Key", properties.key())
                        .build();
    }

    public boolean isEnabled() {
        return restClient != null;
    }

    public Optional<String> writeQuestion(AiQuestionRequest request) {
        return call("/v1/questions", request, QuestionResponse.class, QuestionResponse::text)
                .filter(text -> text.length() <= MAX_QUESTION_LENGTH);
    }

    public Optional<String> writeReason(AiReasonRequest request) {
        return call("/v1/reasons", request, ReasonResponse.class, ReasonResponse::reason)
                .filter(reason -> reason.length() <= MAX_REASON_LENGTH);
    }

    private <T> Optional<String> call(
            String path, Object request, Class<T> responseType, Function<T, String> toText) {
        if (!isEnabled()) {
            return Optional.empty();
        }
        try {
            T response =
                    restClient
                            .post()
                            .uri(path)
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(request)
                            .retrieve()
                            .body(responseType);
            return Optional.ofNullable(response).map(toText).filter(StringUtils::hasText);
        } catch (RestClientResponseException e) {
            log.warn("AI 서버 {} 실패: status={}", path, e.getStatusCode().value());
        } catch (RestClientException e) {
            log.warn("AI 서버 {} 실패: {}", path, rootName(e));
        }
        return Optional.empty();
    }

    private static String rootName(RestClientException e) {
        Throwable cause = e.getCause() == null ? e : e.getCause();
        return cause.getClass().getSimpleName();
    }
}
