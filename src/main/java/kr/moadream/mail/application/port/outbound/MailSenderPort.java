package kr.moadream.mail.application.port.outbound;

public interface MailSenderPort {

    /**
     * HTML 메일 한 통을 보낸다. 보내지 못하면 {@link RuntimeException}을 던진다.
     *
     * @param to 받는 주소 하나
     */
    void send(String to, String subject, String html);
}
