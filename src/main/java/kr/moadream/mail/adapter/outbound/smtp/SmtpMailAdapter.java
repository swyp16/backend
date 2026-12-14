package kr.moadream.mail.adapter.outbound.smtp;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import kr.moadream.mail.application.port.outbound.MailSenderPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Resend 의 SMTP 로 보낸다(ADR 0039). 접속 정보는 {@code spring.mail}에 있고 비밀번호는 환경변수
 * {@code SPRING_MAIL_PASSWORD}로 넣는다.
 *
 * <ul>
 *   <li>{@code app.mail.restrict-recipients}가 true 면 {@code app.mail.allowed-recipients}의 주소로만 보낸다.
 *       develop 이 실제 회원에게 보내거나 하루 한도를 쓰지 않게 한다.</li>
 *   <li>비밀번호가 없어도 앱은 뜬다. 보낼 때 실패하고 로그가 남는다.</li>
 * </ul>
 */
@Component
@ConditionalOnProperty(name = "app.mail.provider", havingValue = "smtp")
class SmtpMailAdapter implements MailSenderPort {

    private static final Logger log = LoggerFactory.getLogger(SmtpMailAdapter.class);

    private final JavaMailSender sender;
    private final String fromAddress;
    private final String fromName;
    private final boolean restrictRecipients;
    private final List<String> allowedRecipients;

    SmtpMailAdapter(JavaMailSender sender,
            @Value("${app.mail.from-address}") String fromAddress,
            @Value("${app.mail.from-name}") String fromName,
            @Value("${app.mail.restrict-recipients:false}") boolean restrictRecipients,
            @Value("${app.mail.allowed-recipients:}") List<String> allowedRecipients,
            @Value("${spring.mail.password:}") String password) {
        this.sender = sender;
        this.fromAddress = fromAddress;
        this.fromName = fromName;
        this.restrictRecipients = restrictRecipients;
        this.allowedRecipients = allowedRecipients.stream().map(SmtpMailAdapter::normalize).toList();
        if (password.isBlank()) {
            log.warn("메일 비밀번호(SPRING_MAIL_PASSWORD)가 없습니다. 메일을 보내지 못합니다.");
        }
    }

    @Override
    public boolean send(String to, String subject, String html) {
        if (restrictRecipients && !allowedRecipients.contains(normalize(to))) {
            log.info("허용한 주소가 아니라 메일을 보내지 않았습니다(app.mail.restrict-recipients).");
            return false;
        }
        MimeMessage message = sender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
            helper.setFrom(new InternetAddress(fromAddress, fromName, StandardCharsets.UTF_8.name()));
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
        } catch (MessagingException | UnsupportedEncodingException e) {
            throw new MailPreparationException("메일을 만들지 못했습니다.", e);
        }
        sender.send(message);
        return true;
    }

    private static String normalize(String address) {
        return address.strip().toLowerCase(Locale.ROOT);
    }
}
