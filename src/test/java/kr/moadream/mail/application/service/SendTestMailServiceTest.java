package kr.moadream.mail.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import kr.moadream.mail.application.port.inbound.SendTestMailUseCase.Outcome;
import kr.moadream.mail.application.port.inbound.SendTestMailUseCase.Result;
import kr.moadream.mail.application.port.outbound.MailSenderPort;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;

class SendTestMailServiceTest {

    private static final String TO = "team@example.com";

    private final MailSenderPort sender = mock(MailSenderPort.class);
    private final SendTestMailService service = new SendTestMailService(new MailTemplateRenderer(), sender,
            Clock.fixed(Instant.parse("2026-12-14T15:30:00Z"), ZoneOffset.UTC));

    @Test
    void 메일_서버에_넘기면_SENT이고_본문에_보낸_시각이_KST로_들어간다() {
        given(sender.send(any(), any(), any())).willReturn(true);

        assertThat(service.sendTest(TO)).isEqualTo(new Result(Outcome.SENT, null, null));
        verify(sender).send(eq(TO), eq(SendTestMailService.SUBJECT), contains("2026-12-15 00:30:00"));
    }

    @Test
    void 설정_때문에_보내지_않으면_SKIPPED다() {
        given(sender.send(any(), any(), any())).willReturn(false);

        assertThat(service.sendTest(TO)).isEqualTo(new Result(Outcome.SKIPPED, null, null));
    }

    @Test
    void 실패하면_FAILED이고_예외_종류와_메일_서버_메시지를_준다() {
        given(sender.send(any(), any(), any())).willThrow(new MailAuthenticationException("인증 실패",
                new IllegalStateException("535 Authentication credentials invalid")));

        Result result = service.sendTest(TO);

        assertThat(result.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(result.error()).isEqualTo("MailAuthenticationException(IllegalStateException)");
        assertThat(result.detail()).isEqualTo("535 Authentication credentials invalid");
    }

    @Test
    void 실패_메시지에_든_받는_주소는_가리고_길면_자른다() {
        given(sender.send(any(), any(), any()))
                .willThrow(new MailSendException("550 rejected <" + TO + "> " + "x".repeat(400)));

        Result result = service.sendTest(TO);

        assertThat(result.error()).isEqualTo("MailSendException");
        assertThat(result.detail()).startsWith("550 rejected <***>").doesNotContain(TO).hasSize(300);
    }
}
