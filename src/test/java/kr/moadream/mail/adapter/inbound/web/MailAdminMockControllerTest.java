package kr.moadream.mail.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(MailAdminMockController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("mock")
class MailAdminMockControllerTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void mock_프로필은_보내지_않고_SKIPPED를_준다() {
        assertThat(mvc.post().uri("/v1/admin/mails/test").contentType(MediaType.APPLICATION_JSON)
                .content("{\"to\": \"team@example.com\"}")).hasStatusOk().bodyJson()
                .isStrictlyEqualTo("{\"result\": \"SKIPPED\", \"error\": null, \"detail\": null}");
    }

    @Test
    void 요청_검증은_실제_서버와_같다() {
        assertThat(mvc.post().uri("/v1/admin/mails/test").contentType(MediaType.APPLICATION_JSON)
                .content("{\"to\": \"not-an-address\"}")).hasStatus(HttpStatus.BAD_REQUEST);
    }
}
