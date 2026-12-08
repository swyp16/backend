package kr.moadream.funding.adapter.outbound.apick;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import kr.moadream.funding.application.port.outbound.AccountHolderPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * 에이픽(apick)의 계좌 예금주 실명 조회 {@code POST /rest/account_realname}을 부른다.
 * 명세: https://apick.app/dev_guide/account_realname
 *
 * <ul>
 *   <li>인증키는 환경변수 {@code APICK_API_KEY}로 넣는다. 없으면 앱이 뜨지 않는다.</li>
 *   <li>연결 2초, 읽기 5초. 자동 재시도는 하지 않는다. 사용자가 다시 조회한다.</li>
 *   <li>성공한 조회만 포인트가 차감된다.</li>
 *   <li>로그에는 HTTP 상태와 오류 코드만 남긴다. 계좌번호, 예금주, 응답 본문은 남기지 않는다.</li>
 * </ul>
 */
@Component
@ConditionalOnProperty(name = "app.account-holder.provider", havingValue = "apick")
class ApickAccountHolderAdapter implements AccountHolderPort {

    private static final Logger log = LoggerFactory.getLogger(ApickAccountHolderAdapter.class);
    private static final Pattern ERROR_CODE = Pattern.compile("error_code:\\s*([A-Z_]+)");
    private static final String RESTRICTED = "BANK_ACCOUNT_RESTRICTED";

    private final RestClient rest;

    ApickAccountHolderAdapter(
            @Value("${app.apick.base-url:https://apick.app}") String baseUrl,
            @Value("${app.apick.api-key:}") String apiKey) {
        if (apiKey.isBlank()) {
            throw new IllegalStateException("에이픽 인증키(APICK_API_KEY)가 없습니다.");
        }
        if (!isHttpsOrLoopback(baseUrl)) {
            throw new IllegalStateException("에이픽 주소(app.apick.base-url)는 https 여야 합니다.");
        }
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2))
                .build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.rest = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeaders(headers -> headers.setBearerAuth(apiKey.strip()))
                .build();
    }

    @Override
    public Outcome lookup(String bankCode, String accountNumber) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("account_num", accountNumber);
        form.add("bank_code", bankCode);
        try {
            return rest.post()
                    .uri("/rest/account_realname")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(form)
                    .exchange((request, response) ->
                            toOutcome(response.getStatusCode().value(), response.bodyTo(ApickResponse.class)));
        } catch (RestClientException e) {
            // 시간 초과, 연결 오류, JSON 이 아닌 응답. 메시지에 주소가 들어갈 수 있어 예외 종류만 남긴다.
            // JSON 이 아니면 상태가 400 이어도 에이픽의 답이 아니므로(중간 장비 등) 계좌 없음으로 보지 않는다.
            log.warn("에이픽 예금주 조회를 부르지 못했다: {}", e.getClass().getSimpleName());
            return Outcome.unavailable();
        }
    }

    /** 인증키와 계좌번호가 평문으로 나가지 않게 한다. 테스트용 로컬 주소만 http 를 받는다. */
    private static boolean isHttpsOrLoopback(String baseUrl) {
        try {
            URI uri = URI.create(baseUrl.strip());
            if ("https".equalsIgnoreCase(uri.getScheme())) {
                return true;
            }
            return "http".equalsIgnoreCase(uri.getScheme())
                    && ("127.0.0.1".equals(uri.getHost()) || "localhost".equals(uri.getHost()));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static Outcome toOutcome(int status, ApickResponse body) {
        ApickData data = body == null ? null : body.data();
        if (status == 200 && data != null && data.success() != null && data.success() == 1
                && data.holderName() != null && !data.holderName().isBlank()
                && (body.api() == null || !Boolean.FALSE.equals(body.api().success()))) {
            return Outcome.verified(data.holderName().strip());
        }
        String errorCode = errorCode(data);
        // 400: 그 은행에 없는 계좌, 자릿수 오류, 없는 은행 코드. 입금을 받을 수 없는 계좌(해약·거래중지)도 다시 입력받는다.
        if (status == 400 || RESTRICTED.equals(errorCode)) {
            log.info("에이픽 예금주 조회: 계좌 없음 {} {}", status, errorCode);
            return Outcome.notFound();
        }
        // 424 은행 점검·일시 실패, 408, 401·403 인증 실패, 5xx 등
        log.warn("에이픽 예금주 조회: 조회 불가 {} {}", status, errorCode);
        return Outcome.unavailable();
    }

    /** 오류 코드는 별도 항목이거나 오류 문구 안에 {@code (error_code: ...)}로 온다. */
    private static String errorCode(ApickData data) {
        if (data == null) {
            return null;
        }
        if (data.errorCode() != null) {
            return data.errorCode();
        }
        if (data.error() == null) {
            return null;
        }
        Matcher matcher = ERROR_CODE.matcher(data.error());
        return matcher.find() ? matcher.group(1) : null;
    }

    /** 응답 중 쓰는 것만. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ApickResponse(ApickData data, ApickApi api) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ApickData(
            @JsonProperty("계좌실명") String holderName,
            Integer success,
            String error,
            @JsonProperty("error_code") String errorCode) {

        @Override
        public String toString() {
            return "ApickData[success=" + success + ", errorCode=" + errorCode + "]";
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ApickApi(Boolean success) {
    }
}
