package kr.moadream.funding.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import kr.moadream.funding.application.port.inbound.AccountHolderLookupView;
import kr.moadream.funding.application.port.inbound.AccountLookupInProgressException;
import kr.moadream.funding.application.port.inbound.AccountLookupLimitExceededException;
import kr.moadream.funding.application.port.inbound.LookupAccountHolderUseCase;
import kr.moadream.funding.domain.AccountHolderResult;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(controllers = AccountHolderController.class)
@AutoConfigureMockMvc(addFilters = false)
class AccountHolderControllerTest {

    private static final String ACCOUNT = "12345678901234";

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    LookupAccountHolderUseCase accountHolder;

    @BeforeEach
    void login() {
        // 필터를 끄므로 로그인한 회원을 직접 넣는다. 실제로는 액세스 토큰의 회원 ID 가 principal 이다.
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated("member000001", null, List.of()));
    }

    @AfterEach
    void logout() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void 확인되면_예금주와_조회_기록_ID를_준다() {
        given(accountHolder.lookup("member000001", "004", ACCOUNT))
                .willReturn(new AccountHolderLookupView(AccountHolderResult.VERIFIED, "홍길동", "V1StGXR8Z5jd"));

        MvcTestResult result = post("{\"bankCode\": \"004\", \"accountNumber\": \"" + ACCOUNT + "\"}");

        assertThat(result).hasStatusOk().bodyJson()
                .isLenientlyEqualTo("{\"result\": \"VERIFIED\", \"holderName\": \"홍길동\", \"lookupId\": \"V1StGXR8Z5jd\"}");
    }

    @Test
    void 계좌_없음도_200이다() {
        given(accountHolder.lookup("member000001", "004", ACCOUNT))
                .willReturn(new AccountHolderLookupView(AccountHolderResult.NOT_FOUND, null, null));

        MvcTestResult result = post("{\"bankCode\": \"004\", \"accountNumber\": \"" + ACCOUNT + "\"}");

        assertThat(result).hasStatusOk().bodyJson().extractingPath("$.result").isEqualTo("NOT_FOUND");
    }

    @Test
    void 조회_중이면_409다() {
        given(accountHolder.lookup("member000001", "004", ACCOUNT)).willThrow(new AccountLookupInProgressException());

        MvcTestResult result = post("{\"bankCode\": \"004\", \"accountNumber\": \"" + ACCOUNT + "\"}");

        assertThat(result).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("ACCOUNT_LOOKUP_IN_PROGRESS");
    }

    @Test
    void 하루_횟수를_넘으면_429다() {
        given(accountHolder.lookup("member000001", "004", ACCOUNT))
                .willThrow(new AccountLookupLimitExceededException());

        MvcTestResult result = post("{\"bankCode\": \"004\", \"accountNumber\": \"" + ACCOUNT + "\"}");

        assertThat(result).hasStatus(429).bodyJson().extractingPath("$.code")
                .isEqualTo("ACCOUNT_LOOKUP_LIMIT_EXCEEDED");
    }

    @Test
    void 형식이_틀리면_조회하지_않고_400이며_응답에_계좌번호가_없다() {
        for (String body : new String[] {
            "{\"bankCode\": \"004\", \"accountNumber\": \"123-456-789012\"}",
            "{\"bankCode\": \"004\", \"accountNumber\": \"1234567\"}",
            "{\"bankCode\": \"국민\", \"accountNumber\": \"" + ACCOUNT + "\"}",
            "{\"bankCode\": \"004\"}",
            "{\"accountNumber\": \"" + ACCOUNT + "\"}"}) {
            MvcTestResult result = post(body);

            assertThat(result).as(body).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
            assertThat(result).bodyText().doesNotContain("456");
        }
        verifyNoInteractions(accountHolder);
    }

    @Test
    void 요청과_응답의_toString에_계좌번호와_예금주가_없다() {
        assertThat(new AccountHolderRequest("004", ACCOUNT).toString()).doesNotContain(ACCOUNT);
        assertThat(new AccountHolderResponse(AccountHolderResult.VERIFIED, "홍길동", "V1StGXR8Z5jd").toString())
                .doesNotContain("홍길동");
    }

    private MvcTestResult post(String body) {
        return mvc.post().uri("/v1/fundings/account-holder")
                .contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }
}
