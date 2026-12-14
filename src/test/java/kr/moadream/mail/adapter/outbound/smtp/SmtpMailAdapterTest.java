package kr.moadream.mail.adapter.outbound.smtp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.javamail.JavaMailSender;

class SmtpMailAdapterTest {

    private final JavaMailSender sender = mock(JavaMailSender.class);

    @Test
    void 보내는_사람과_받는_사람_제목_본문을_채워_보낸다() throws Exception {
        given(sender.createMimeMessage()).willReturn(new MimeMessage(Session.getInstance(new Properties())));

        adapter(false, List.of()).send("jiyun@example.com", "기간이 연장됐어요", "<p>본문</p>");

        ArgumentCaptor<MimeMessage> sent = ArgumentCaptor.forClass(MimeMessage.class);
        verify(sender).send(sent.capture());
        MimeMessage message = sent.getValue();
        InternetAddress from = (InternetAddress) message.getFrom()[0];
        assertThat(from.getAddress()).isEqualTo("no-reply@moadream.kr");
        assertThat(from.getPersonal()).isEqualTo("모아드림");
        assertThat(message.getRecipients(Message.RecipientType.TO)).extracting(Object::toString)
                .containsExactly("jiyun@example.com");
        assertThat(message.getSubject()).isEqualTo("기간이 연장됐어요");
        assertThat(message.getDataHandler().getContentType()).startsWith("text/html").contains("UTF-8");
        assertThat(message.getContent()).isEqualTo("<p>본문</p>");
    }

    @Test
    void 받는_사람을_제한하면_허용한_주소로만_보낸다() {
        given(sender.createMimeMessage()).willReturn(new MimeMessage(Session.getInstance(new Properties())));
        SmtpMailAdapter adapter = adapter(true, List.of(" Team@Example.com "));

        adapter.send("member@example.com", "제목", "<p>본문</p>");
        verify(sender, never()).send(any(MimeMessage.class));

        adapter.send("team@example.com", "제목", "<p>본문</p>");
        verify(sender).send(any(MimeMessage.class));
    }

    @Test
    void 제한했는데_허용한_주소가_없으면_아무에게도_보내지_않는다() {
        adapter(true, List.of()).send("member@example.com", "제목", "<p>본문</p>");

        verify(sender, never()).send(any(MimeMessage.class));
    }

    private SmtpMailAdapter adapter(boolean restrict, List<String> allowed) {
        return new SmtpMailAdapter(sender, "no-reply@moadream.kr", "모아드림", restrict, allowed, "test-key");
    }
}
