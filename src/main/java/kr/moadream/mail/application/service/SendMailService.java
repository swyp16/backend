package kr.moadream.mail.application.service;

import kr.moadream.mail.application.port.inbound.Mail;
import kr.moadream.mail.application.port.inbound.SendMailUseCase;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/** 발송 요청을 이벤트로 넘긴다. 실제 발송은 {@link MailDispatcher}가 커밋 뒤에 한다. */
@Service
class SendMailService implements SendMailUseCase {

    private final ApplicationEventPublisher events;

    SendMailService(ApplicationEventPublisher events) {
        this.events = events;
    }

    @Override
    public void send(Mail mail) {
        events.publishEvent(mail);
    }
}
