package kr.moadream.funding.adapter.outbound.apick;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import kr.moadream.funding.application.port.outbound.AccountHolderPort.Outcome;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 에이픽 대신 로컬 HTTP 서버를 띄워 요청 형식과 응답 해석을 확인한다. 실제 에이픽은 부르지 않는다.
 */
class ApickAccountHolderAdapterTest {

    private static final String ACCOUNT = "12345678901234";

    private HttpServer server;
    private ApickAccountHolderAdapter adapter;
    private int status = 200;
    private String body = "";
    private final AtomicReference<String> authorization = new AtomicReference<>();
    private final AtomicReference<String> contentType = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/rest/account_realname", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        adapter = new ApickAccountHolderAdapter("http://127.0.0.1:" + server.getAddress().getPort(), "test-key");
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void 인증키와_계좌를_multipart_폼으로_보내고_예금주를_받는다() {
        respond(200, """
                {"data": {"은행코드": "004", "은행명": "국민", "계좌번호": "12345678901234", "계좌실명": "홍길동", "success": 1},
                 "api": {"success": true, "cost": 60, "ms": 841, "pl_id": 224}}""");

        Outcome outcome = adapter.lookup("004", ACCOUNT);

        assertThat(outcome).isEqualTo(Outcome.verified("홍길동"));
        assertThat(authorization.get()).isEqualTo("Bearer test-key");
        assertThat(contentType.get()).startsWith("multipart/form-data");
        assertThat(requestBody.get())
                .containsPattern("name=\"account_num\"[\\s\\S]*?\\r\\n\\r\\n" + ACCOUNT)
                .containsPattern("name=\"bank_code\"[\\s\\S]*?\\r\\n\\r\\n004");
    }

    @Test
    void 없는_계좌는_계좌_없음이다() {
        respond(400, error("존재하지 않거나 잘못된 형식의 계좌번호입니다. (error_code: BANK_ACCOUNT_INVALID)"));

        assertThat(adapter.lookup("004", ACCOUNT)).isEqualTo(Outcome.notFound());
    }

    @Test
    void 입금을_받을_수_없는_계좌는_계좌_없음이다() {
        respond(424, error("해당 계좌는 은행에서 입금을 받을 수 없는 상태입니다. (error_code: BANK_ACCOUNT_RESTRICTED)"));

        assertThat(adapter.lookup("004", ACCOUNT)).isEqualTo(Outcome.notFound());
    }

    @Test
    void 오류_코드가_별도_항목으로_와도_읽는다() {
        respond(424, """
                {"data": {"error": "입금을 받을 수 없는 상태입니다.", "error_code": "BANK_ACCOUNT_RESTRICTED", "success": 0},
                 "api": {"success": true, "cost": 0}}""");

        assertThat(adapter.lookup("004", ACCOUNT)).isEqualTo(Outcome.notFound());
    }

    @Test
    void 은행_점검과_일시_실패는_조회_불가다() {
        respond(424, error("은행 점검 또는 이용 가능 시간 때문에 처리되지 않았습니다. (error_code: BANK_UNAVAILABLE)"));
        assertThat(adapter.lookup("004", ACCOUNT)).isEqualTo(Outcome.unavailable());

        respond(424, error("알 수 없는 이유로 금융정보를 불러오지 못했습니다. (error_code: BANK_LOOKUP_FAILED)"));
        assertThat(adapter.lookup("004", ACCOUNT)).isEqualTo(Outcome.unavailable());

        respond(408, error("시간이 초과되었습니다."));
        assertThat(adapter.lookup("004", ACCOUNT)).isEqualTo(Outcome.unavailable());
    }

    @Test
    void 인증_실패와_서버_오류는_조회_불가다() {
        respond(401, "{\"api\": {\"success\": false}}");
        assertThat(adapter.lookup("004", ACCOUNT)).isEqualTo(Outcome.unavailable());

        respond(502, "<html>Bad Gateway</html>");
        assertThat(adapter.lookup("004", ACCOUNT)).isEqualTo(Outcome.unavailable());
    }

    @Test
    void 상태가_200이어도_성공_표시가_없으면_확인으로_보지_않는다() {
        respond(200, "{\"data\": {\"계좌실명\": \"홍길동\", \"success\": 0}, \"api\": {\"success\": true, \"cost\": 0}}");
        assertThat(adapter.lookup("004", ACCOUNT)).isEqualTo(Outcome.unavailable());

        respond(200, "{\"data\": {\"계좌실명\": \"홍길동\", \"success\": 1}, \"api\": {\"success\": false}}");
        assertThat(adapter.lookup("004", ACCOUNT)).isEqualTo(Outcome.unavailable());

        respond(200, "{\"data\": {\"계좌실명\": \"\", \"success\": 1}, \"api\": {\"success\": true}}");
        assertThat(adapter.lookup("004", ACCOUNT)).isEqualTo(Outcome.unavailable());
    }

    @Test
    void 연결하지_못하면_조회_불가다() {
        server.stop(0);

        assertThat(adapter.lookup("004", ACCOUNT)).isEqualTo(Outcome.unavailable());
    }

    @Test
    void 인증키가_없으면_만들지_못한다() {
        assertThatThrownBy(() -> new ApickAccountHolderAdapter("http://127.0.0.1:1", " "))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void 주소가_https가_아니면_만들지_못한다() {
        assertThatThrownBy(() -> new ApickAccountHolderAdapter("http://apick.app", "test-key"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new ApickAccountHolderAdapter("apick.app", "test-key"))
                .isInstanceOf(IllegalStateException.class);

        assertThat(new ApickAccountHolderAdapter("https://apick.app", "test-key")).isNotNull();
    }

    @Test
    void JSON이_아닌_400은_에이픽의_답이_아니므로_조회_불가다() {
        respond(400, "<html><body>Bad Request</body></html>");

        assertThat(adapter.lookup("004", ACCOUNT)).isEqualTo(Outcome.unavailable());
    }

    private void respond(int status, String body) {
        this.status = status;
        this.body = body;
    }

    private static String error(String message) {
        return "{\"data\": {\"error\": \"" + message + "\", \"success\": 0}, \"api\": {\"success\": true, \"cost\": 0, \"ms\": 5}}";
    }
}
