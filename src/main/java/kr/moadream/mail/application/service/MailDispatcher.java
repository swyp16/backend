package kr.moadream.mail.application.service;

import kr.moadream.mail.application.port.inbound.Mail;
import kr.moadream.mail.application.port.outbound.MailSenderPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 커밋된 뒤 다른 스레드에서 메일을 보낸다. 롤백된 요청의 메일이 나가거나 SMTP 를 기다리느라 요청이 붙잡히지 않는다.
 * 실패하면 로그만 남기고 다시 보내지 않는다. 로그에는 메일 주소와 본문 대신 회원 ID와 템플릿 이름을 남긴다.
 */
@Component
class MailDispatcher {

    private static final Logger log = LoggerFactory.getLogger(MailDispatcher.class);

    private final MailTemplateRenderer renderer;
    private final MailSenderPort sender;

    MailDispatcher(MailTemplateRenderer renderer, MailSenderPort sender) {
        this.renderer = renderer;
        this.sender = sender;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void dispatch(Mail mail) {
        if (mail.to() == null || mail.to().isBlank()) {
            log.info("메일 주소가 없어 보내지 않았습니다. template={} memberId={}", mail.template(), mail.memberId());
            return;
        }
        try {
            sender.send(mail.to(), mail.subject(), renderer.render(mail.template(), mail.values()));
        } catch (RuntimeException e) {
            // 예외 메시지에는 받는 주소가 들어갈 수 있어 종류만 남긴다.
            log.warn("메일을 보내지 못했습니다. template={} memberId={} error={}",
                    mail.template(), mail.memberId(), e.getClass().getSimpleName());
        }
    }
}
