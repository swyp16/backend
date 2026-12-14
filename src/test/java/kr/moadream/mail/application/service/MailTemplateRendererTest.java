package kr.moadream.mail.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.Test;

class MailTemplateRendererTest {

    private final MailTemplateRenderer renderer = new MailTemplateRenderer();

    @Test
    void 자리에_값을_넣는다() {
        String html = renderer.render("test-sample", Map.of("name", "지윤", "link", "https://moadream.kr/f/abc"));

        assertThat(html).contains("<p>지윤님, 안녕하세요.</p>").contains("<a href=\"https://moadream.kr/f/abc\">");
    }

    @Test
    void 값은_HTML로_해석되지_않게_바꿔서_넣는다() {
        String html = renderer.render("test-sample",
                Map.of("name", "<script>alert(1)</script>", "link", "https://moadream.kr/?a=1&b=\"2\""));

        assertThat(html).doesNotContain("<script>").contains("&lt;script&gt;")
                .contains("href=\"https://moadream.kr/?a=1&amp;b=&quot;2&quot;\"");
    }

    @Test
    void 값에_든_달러와_역슬래시를_그대로_넣는다() {
        String html = renderer.render("test-sample", Map.of("name", "$1 \\ {{link}}", "link", "x"));

        assertThat(html).contains("<p>$1 \\ {{link}}님");
    }

    @Test
    void 템플릿이_쓰는_값이_없으면_예외다() {
        assertThatThrownBy(() -> renderer.render("test-sample", Map.of("name", "지윤")))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("test-sample.link");
    }

    @Test
    void 없는_템플릿과_경로를_벗어나는_이름은_예외다() {
        assertThatThrownBy(() -> renderer.render("no-such", Map.of())).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> renderer.render("../application", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
