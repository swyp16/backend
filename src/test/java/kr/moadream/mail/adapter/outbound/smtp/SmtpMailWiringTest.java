package kr.moadream.mail.adapter.outbound.smtp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import jakarta.mail.internet.MimeMessage;
import java.util.Arrays;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.mail.application.port.outbound.MailSenderPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** develop 과 같은 설정(smtp, 받는 사람 제한, 허용 주소 없음, 비밀번호 없음)으로 앱이 뜨는지 본다. */
@SpringBootTest(properties = {
    "app.admin.secret-key=mail-wiring-test-key",
    "app.mail.provider=smtp",
    "app.mail.restrict-recipients=true",
    "app.mail.allowed-recipients="})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SmtpMailWiringTest {

    @Autowired
    MailSenderPort port;

    @Autowired
    ApplicationContext context;

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    JavaMailSender sender;

    @Test
    void 테스트_메일_API는_관리자_키가_있어야_하고_허용한_주소가_아니면_SKIPPED다() {
        MockMvcTester.MockMvcRequestBuilder request = mvc.post().uri("/v1/admin/mails/test")
                .contentType(MediaType.APPLICATION_JSON).content("{\"to\": \"member@example.com\"}");

        assertThat(request).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(request.header("X-Backoffice-Secret-Key", "mail-wiring-test-key")).hasStatusOk().bodyJson()
                .isStrictlyEqualTo("{\"result\": \"SKIPPED\", \"error\": null, \"detail\": null}");
        verify(sender, never()).send(any(MimeMessage.class));
    }

    @Test
    void smtp_어댑터가_뜨고_허용한_주소가_없으면_보내지_않는다() {
        assertThat(port).isInstanceOf(SmtpMailAdapter.class);

        port.send("member@example.com", "제목", "<p>본문</p>");

        verify(sender, never()).send(any(MimeMessage.class));
    }

    @Test
    void 헬스_체크는_SMTP_접속을_보지_않는다() {
        assertThat(Arrays.stream(context.getBeanDefinitionNames()).map(String::toLowerCase))
                .noneMatch(name -> name.contains("mailhealth"));
    }
}
