package kr.moadream.mail.application.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.Map;
import kr.moadream.mail.application.port.inbound.Mail;
import kr.moadream.mail.application.port.outbound.MailSenderPort;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;

class MailDispatcherTest {

    private final MailSenderPort sender = mock(MailSenderPort.class);
    private final MailDispatcher dispatcher = new MailDispatcher(new MailTemplateRenderer(), sender);

    @Test
    void 템플릿에_값을_넣어_보낸다() {
        dispatcher.dispatch(mail("jiyun@example.com", Map.of("name", "지윤", "link", "https://moadream.kr")));

        verify(sender).send(eq("jiyun@example.com"), eq("제목"), contains("지윤님, 안녕하세요."));
    }

    @Test
    void 메일_주소가_없으면_보내지_않는다() {
        dispatcher.dispatch(mail(null, Map.of("name", "지윤", "link", "x")));
        dispatcher.dispatch(mail(" ", Map.of("name", "지윤", "link", "x")));

        verifyNoInteractions(sender);
    }

    @Test
    void 발송이_실패해도_예외를_던지지_않는다() {
        willThrow(new MailSendException("smtp down")).given(sender).send(any(), any(), any());

        assertThatCode(() -> dispatcher.dispatch(mail("jiyun@example.com", Map.of("name", "지윤", "link", "x"))))
                .doesNotThrowAnyException();
    }

    @Test
    void 템플릿_값이_빠져도_예외를_던지지_않고_보내지_않는다() {
        assertThatCode(() -> dispatcher.dispatch(mail("jiyun@example.com", Map.of("name", "지윤"))))
                .doesNotThrowAnyException();

        verifyNoInteractions(sender);
    }

    private static Mail mail(String to, Map<String, String> values) {
        return new Mail("Member000001", to, "제목", "test-sample", values);
    }
}
