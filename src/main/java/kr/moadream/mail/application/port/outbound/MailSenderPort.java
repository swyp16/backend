package kr.moadream.mail.application.port.outbound;

public interface MailSenderPort {

    /**
     * HTML 메일 한 통을 보낸다. 보내지 못하면 {@link RuntimeException}을 던진다.
     *
     * @param to 받는 주소 하나
     * @return 메일 서버에 넘겼으면 true, 설정 때문에 보내지 않았으면 false
     */
    boolean send(String to, String subject, String html);
}
