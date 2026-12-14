package kr.moadream.mail.adapter.outbound.smtp;

import kr.moadream.mail.application.port.outbound.MailSenderPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** 로컬과 mock, 테스트에서 쓴다. 실제로 보내지 않고 보냈어야 할 메일이 있었다는 것만 로그에 남긴다. */
@Component
@ConditionalOnProperty(name = "app.mail.provider", havingValue = "log", matchIfMissing = true)
class LogOnlyMailAdapter implements MailSenderPort {

    private static final Logger log = LoggerFactory.getLogger(LogOnlyMailAdapter.class);

    @Override
    public boolean send(String to, String subject, String html) {
        log.info("메일을 실제로 보내지 않았습니다(app.mail.provider=log).");
        return false;
    }
}
