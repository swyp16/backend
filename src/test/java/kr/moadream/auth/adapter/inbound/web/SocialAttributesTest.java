package kr.moadream.auth.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.Map;
import kr.moadream.auth.application.port.inbound.SocialProfile;
import org.junit.jupiter.api.Test;

class SocialAttributesTest {

    @Test
    void 구글_계정() {
        assertThat(SocialAttributes.parse("google", Map.of("sub", "g-1", "email", "a@gmail.com", "name", "김유나")))
                .isEqualTo(new SocialProfile("GOOGLE", "g-1", "a@gmail.com", "김유나"));
    }

    @Test
    void 카카오_계정() {
        Map<String, Object> attributes = Map.of("id", 4242L, "kakao_account",
                Map.of("email", "a@kakao.com", "profile", Map.of("nickname", "유나")));
        assertThat(SocialAttributes.parse("kakao", attributes))
                .isEqualTo(new SocialProfile("KAKAO", "4242", "a@kakao.com", "유나"));
    }

    @Test
    void 카카오_닉네임_동의가_없으면_이름과_이메일을_비운다() {
        assertThat(SocialAttributes.parse("kakao", Map.of("id", 1L, "kakao_account", Map.of())))
                .isEqualTo(new SocialProfile("KAKAO", "1", null, ""));
        assertThat(SocialAttributes.parse("kakao", Map.of("id", 1L)))
                .isEqualTo(new SocialProfile("KAKAO", "1", null, ""));
    }

    @Test
    void 네이버_계정() {
        Map<String, Object> attributes = Map.of("response", Map.of("id", "n-1", "name", "김유나", "email", "a@naver.com"));
        assertThat(SocialAttributes.parse("naver", attributes))
                .isEqualTo(new SocialProfile("NAVER", "n-1", "a@naver.com", "김유나"));
    }

    @Test
    void 네이버가_이름과_이메일을_비워_보내도_받는다() {
        assertThat(SocialAttributes.parse("naver", Map.of("response", Map.of("id", "n-1"))))
                .isEqualTo(new SocialProfile("NAVER", "n-1", null, ""));
    }

    @Test
    void 계정_ID가_없으면_받지_않는다() {
        assertThatIllegalArgumentException().isThrownBy(() -> SocialAttributes.parse("naver", Map.of("response", Map.of())));
        assertThatIllegalArgumentException().isThrownBy(() -> SocialAttributes.parse("apple", Map.of("id", 1L)));
    }

    @Test
    void 이름은_앞뒤_공백을_빼고_20자까지만_채운다() {
        String name = SocialAttributes.parse("google", Map.of("sub", "g", "name", "  " + "가".repeat(25) + " ")).name();
        assertThat(name).isEqualTo("가".repeat(20));
    }
}
