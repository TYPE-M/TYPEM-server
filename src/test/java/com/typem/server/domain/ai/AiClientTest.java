package com.typem.server.domain.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import com.typem.server.domain.ai.dto.AiAnswer;
import com.typem.server.domain.ai.dto.AiMajor;
import com.typem.server.domain.ai.dto.AiQuestionRequest;
import com.typem.server.domain.ai.dto.AiReasonRequest;
import com.typem.server.domain.ai.service.AiClient;
import com.typem.server.global.config.AppProperties;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** 가짜 AI 서버를 띄워 실제 HTTP로 확인한다. */
@ExtendWith(OutputCaptureExtension.class)
class AiClientTest {

    private static final AiMajor MAJOR = new AiMajor("backend", "백엔드", "규칙을 설계합니다.");
    private static final List<AiAnswer> ANSWERS =
            List.of(new AiAnswer(null, "성향 문항", 4), new AiAnswer("백엔드", "전공 문항", 5));
    private static final AiQuestionRequest QUESTION =
            new AiQuestionRequest(MAJOR, ANSWERS, List.of("전공 문항"), null);
    private static final AiReasonRequest REASON = new AiReasonRequest(MAJOR, ANSWERS);

    private final List<String> requests = new ArrayList<>();
    private HttpServer server;
    private int status = 200;
    private String body = "{}";

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext(
                "/",
                exchange -> {
                    requests.add(
                            exchange.getRequestURI().getPath()
                                    + " "
                                    + exchange.getRequestHeaders().getFirst("X-API-Key")
                                    + " "
                                    + new String(
                                            exchange.getRequestBody().readAllBytes(),
                                            StandardCharsets.UTF_8));
                    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add("Content-Type", "application/json");
                    exchange.sendResponseHeaders(status, bytes.length);
                    exchange.getResponseBody().write(bytes);
                    exchange.close();
                });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    @DisplayName("AI 서버의 형식대로 보내고 문장을 받는다")
    void success() {
        body = "{\"text\": \"나는 규칙을 정하는 것이 좋다.\"}";
        assertThat(client().writeQuestion(QUESTION)).contains("나는 규칙을 정하는 것이 좋다.");
        body = "{\"reason\": \"잘 어울려요.\"}";
        assertThat(client().writeReason(REASON)).contains("잘 어울려요.");

        String answers =
                "\"answers\":[{\"majorName\":null,\"text\":\"성향 문항\",\"answer\":4},"
                        + "{\"majorName\":\"백엔드\",\"text\":\"전공 문항\",\"answer\":5}]";
        String major =
                "\"major\":{\"id\":\"backend\",\"name\":\"백엔드\",\"description\":\"규칙을 설계합니다.\"}";
        assertThat(requests)
                .containsExactly(
                        "/v1/questions my-key {%s,%s,\"askedTexts\":[\"전공 문항\"]}"
                                .formatted(major, answers),
                        "/v1/reasons my-key {%s,%s}".formatted(major, answers));
    }

    @Test
    @DisplayName("점수가 비슷한 전공이 있으면 rivalMajor로 보낸다")
    void rivalMajor() {
        AiMajor rival = new AiMajor("devops", "데브옵스", "자동화합니다.");
        client().writeQuestion(new AiQuestionRequest(MAJOR, ANSWERS, List.of(), rival));

        assertThat(requests.getFirst())
                .endsWith(
                        "\"askedTexts\":[],\"rivalMajor\":{\"id\":\"devops\",\"name\":\"데브옵스\","
                                + "\"description\":\"자동화합니다.\"}}");
    }

    @ParameterizedTest
    @ValueSource(ints = {401, 422, 500, 503})
    @DisplayName("AI 서버가 실패하면 빈 값을 주고, 키와 답변은 로그에 남기지 않는다")
    void failure(int failedStatus, CapturedOutput output) {
        status = failedStatus;
        body = "{\"code\": \"AI_UNAVAILABLE\"}";

        assertThat(client().writeQuestion(QUESTION)).isEmpty();
        assertThat(client().writeReason(REASON)).isEmpty();
        assertThat(output)
                .contains("status=" + failedStatus)
                .doesNotContain("my-key")
                .doesNotContain("전공 문항");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{}", "{\"text\": \" \"}", "not json"})
    @DisplayName("이상한 응답이면 빈 값을 준다")
    void strangeResponse(String response) {
        body = response;
        assertThat(client().writeQuestion(QUESTION)).isEmpty();
    }

    @Test
    @DisplayName("DB에 들어가지 않는 긴 문장은 쓰지 않는다")
    void tooLong() {
        body = "{\"text\": \"%s\"}".formatted("가".repeat(256));
        assertThat(client().writeQuestion(QUESTION)).isEmpty();
    }

    @Test
    @DisplayName("AI 서버가 꺼져 있으면 빈 값을 준다")
    void serverDown() {
        AiClient client = client();
        server.stop(0);
        assertThat(client.writeQuestion(QUESTION)).isEmpty();
    }

    @Test
    @DisplayName("주소나 키가 비어 있으면 AI를 쓰지 않는다")
    void disabled() {
        for (AppProperties.Ai properties :
                List.of(
                        new AppProperties.Ai("", "my-key"),
                        new AppProperties.Ai(url(), ""),
                        new AppProperties.Ai(null, null))) {
            AiClient client = client(properties);
            assertThat(client.isEnabled()).isFalse();
            assertThat(client.writeQuestion(QUESTION)).isEmpty();
        }
        assertThat(requests).isEmpty();
    }

    private AiClient client() {
        return client(new AppProperties.Ai(url(), "my-key"));
    }

    private String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private static AiClient client(AppProperties.Ai properties) {
        return new AiClient(new AppProperties("http://localhost:3000", null, null, properties));
    }
}
