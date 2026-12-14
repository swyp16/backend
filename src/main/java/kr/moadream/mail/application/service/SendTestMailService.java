package kr.moadream.mail.application.service;

import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import kr.moadream.common.CommonConfig;
import kr.moadream.mail.application.port.inbound.SendTestMailUseCase;
import kr.moadream.mail.application.port.outbound.MailSenderPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.stereotype.Service;

/** 결과를 바로 알려 줘야 해서 {@link MailDispatcher}를 거치지 않고 그 자리에서 보낸다. */
@Service
class SendTestMailService implements SendTestMailUseCase {

    static final String SUBJECT = "[모아드림] 메일 발송 테스트";
    private static final Logger log = LoggerFactory.getLogger(SendTestMailService.class);
    private static final DateTimeFormatter SENT_AT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int DETAIL_MAX_LENGTH = 300;

    private final MailTemplateRenderer renderer;
    private final MailSenderPort sender;
    private final Clock clock;

    SendTestMailService(MailTemplateRenderer renderer, MailSenderPort sender, Clock clock) {
        this.renderer = renderer;
        this.sender = sender;
        this.clock = clock;
    }

    @Override
    public Result sendTest(String to) {
        String sentAt = SENT_AT.format(Instant.now(clock).atZone(CommonConfig.KST));
        String html = renderer.render("test", Map.of("sentAt", sentAt));
        try {
            return new Result(sender.send(to, SUBJECT, html) ? Outcome.SENT : Outcome.SKIPPED, null, null);
        } catch (RuntimeException e) {
            Throwable cause = NestedExceptionUtils.getMostSpecificCause(e);
            String error = cause == e ? name(e) : name(e) + "(" + name(cause) + ")";
            log.warn("테스트 메일을 보내지 못했습니다. error={}", error);
            return new Result(Outcome.FAILED, error, detail(cause.getMessage(), to));
        }
    }

    private static String name(Throwable throwable) {
        return throwable.getClass().getSimpleName();
    }

    /** 응답에만 싣고 로그에는 남기지 않는다. 받는 주소는 가린다. */
    private static String detail(String message, String to) {
        if (message == null) {
            return null;
        }
        String masked = message.replace(to, "***").strip();
        return masked.length() <= DETAIL_MAX_LENGTH ? masked : masked.substring(0, DETAIL_MAX_LENGTH);
    }
}
