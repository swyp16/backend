package kr.moadream.mail.application.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/**
 * {@code mail/{이름}.html}의 {@code {{이름}}} 자리에 값을 넣는다.
 * 값은 HTML 로 해석되지 않게 바꿔서 넣는다. 템플릿이 쓰는 값이 빠져 있으면 예외를 던진다.
 */
@Component
class MailTemplateRenderer {

    private static final Pattern NAME = Pattern.compile("[a-z0-9-]+");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{([A-Za-z0-9]+)}}");

    String render(String template, Map<String, String> values) {
        if (!NAME.matcher(template).matches()) {
            throw new IllegalArgumentException("메일 템플릿 이름이 올바르지 않습니다.");
        }
        return PLACEHOLDER.matcher(read(template)).replaceAll(match -> {
            String value = values.get(match.group(1));
            if (value == null) {
                throw new IllegalStateException("메일 템플릿 값이 없습니다: " + template + "." + match.group(1));
            }
            return Matcher.quoteReplacement(HtmlUtils.htmlEscape(value));
        });
    }

    private String read(String template) {
        try (InputStream in = new ClassPathResource("mail/" + template + ".html").getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("메일 템플릿을 읽지 못했습니다: " + template, e);
        }
    }
}
