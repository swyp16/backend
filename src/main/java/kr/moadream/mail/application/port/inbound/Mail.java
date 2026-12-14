package kr.moadream.mail.application.port.inbound;

import java.util.Map;
import java.util.Objects;

/**
 * 보낼 메일 한 통. 받는 사람마다 따로 만든다.
 *
 * @param memberId 받는 회원의 ID. 로그에는 메일 주소 대신 이 값을 남긴다
 * @param to       받는 주소. 없으면(null, 빈 값) 보내지 않는다
 * @param subject  제목
 * @param template 템플릿 이름. {@code src/main/resources/mail/{template}.html}을 쓴다
 * @param values   템플릿의 {@code {{이름}}} 자리에 넣을 값. HTML 로 해석되지 않게 바꿔서 넣는다
 */
public record Mail(String memberId, String to, String subject, String template, Map<String, String> values) {

    public Mail {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(template, "template");
        values = Map.copyOf(values);
    }

    /** 메일 주소와 본문에 들어갈 값은 로그에 남기지 않는다. */
    @Override
    public String toString() {
        return "Mail[memberId=" + memberId + ", template=" + template + "]";
    }
}
