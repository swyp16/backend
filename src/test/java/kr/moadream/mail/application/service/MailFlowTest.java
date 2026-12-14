package kr.moadream.mail.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import java.util.Map;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.mail.application.port.inbound.Mail;
import kr.moadream.mail.application.port.inbound.SendMailUseCase;
import kr.moadream.mail.application.port.outbound.MailSenderPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

/** 커밋된 요청의 메일만 나가는지, 부른 쪽이 발송을 기다리지 않는지 본다. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class MailFlowTest {

    private static final Mail MAIL = new Mail("Member000001", "jiyun@example.com", "제목", "test-sample",
            Map.of("name", "지윤", "link", "https://moadream.kr"));

    @Autowired
    SendMailUseCase mails;

    @Autowired
    TransactionTemplate transactions;

    @MockitoBean
    MailSenderPort sender;

    @Test
    void 커밋되면_다른_스레드에서_보낸다() {
        Thread caller = Thread.currentThread();
        Thread[] senderThread = new Thread[1];
        willAnswer(invocation -> {
            senderThread[0] = Thread.currentThread();
            return true;
        }).given(sender).send(any(), any(), any());

        transactions.executeWithoutResult(status -> mails.send(MAIL));

        verify(sender, timeout(3000)).send(eq("jiyun@example.com"), eq("제목"), contains("지윤님"));
        assertThat(senderThread[0]).isNotNull().isNotSameAs(caller);
    }

    @Test
    void 롤백되면_보내지_않는다() {
        transactions.executeWithoutResult(status -> {
            mails.send(MAIL);
            status.setRollbackOnly();
        });

        verify(sender, after(500).never()).send(any(), any(), any());
    }

    @Test
    void 트랜잭션_밖에서_부르면_바로_보낸다() {
        mails.send(MAIL);

        verify(sender, timeout(3000)).send(any(), any(), any());
    }

    @Test
    void 커밋_전에는_보내지_않는다() {
        transactions.executeWithoutResult(status -> {
            mails.send(MAIL);
            verify(sender, after(300).never()).send(any(), any(), any());
        });

        verify(sender, timeout(3000)).send(any(), any(), any());
    }
}
