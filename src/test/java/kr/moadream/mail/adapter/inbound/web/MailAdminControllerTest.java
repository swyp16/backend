package kr.moadream.mail.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import kr.moadream.mail.application.port.inbound.SendTestMailUseCase;
import kr.moadream.mail.application.port.inbound.SendTestMailUseCase.Outcome;
import kr.moadream.mail.application.port.inbound.SendTestMailUseCase.Result;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(MailAdminController.class)
@AutoConfigureMockMvc(addFilters = false)
class MailAdminControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    SendTestMailUseCase testMail;

    @Test
    void 보낸_결과를_준다() {
        given(testMail.sendTest("team@example.com")).willReturn(new Result(Outcome.SENT, null, null));

        assertThat(post("{\"to\": \"team@example.com\"}")).hasStatusOk().bodyJson()
                .isStrictlyEqualTo("{\"result\": \"SENT\", \"error\": null, \"detail\": null}");
    }

    @Test
    void 실패해도_200이고_result로_나눈다() {
        given(testMail.sendTest(any())).willReturn(
                new Result(Outcome.FAILED, "MailAuthenticationException", "535 Authentication credentials invalid"));

        assertThat(post("{\"to\": \"team@example.com\"}")).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                {"result": "FAILED", "error": "MailAuthenticationException",
                 "detail": "535 Authentication credentials invalid"}""");
    }

    @Test
    void 주소가_없거나_형식이_틀리면_400이고_보내지_않는다() {
        for (String body : new String[] {"{}", "{\"to\": \"\"}", "{\"to\": \"not-an-address\"}",
            "{\"to\": \"" + "a".repeat(320) + "@example.com\"}"}) {
            assertThat(post(body)).hasStatus(HttpStatus.BAD_REQUEST).bodyJson()
                    .extractingPath("$.code").isEqualTo("BAD_REQUEST");
        }
        verifyNoInteractions(testMail);
    }

    private MockMvcTester.MockMvcRequestBuilder post(String body) {
        return mvc.post().uri("/v1/admin/mails/test").contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
