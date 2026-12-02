package kr.moadream.terms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class TermsServiceTest {

    private final TermsService termsService = new TermsService();

    @Test
    void 약관_3종류를_모두_돌려준다() {
        assertThat(termsService.getAll())
                .extracting(TermsResponse::type)
                .containsExactly("TERMS_OF_SERVICE", "PRIVACY_CONSENT", "PRIVACY_POLICY");
    }

    @Test
    void 모든_약관의_제목과_본문을_파일에서_읽는다() {
        assertThat(termsService.getAll()).allSatisfy(terms -> {
            assertThat(terms.title()).isNotBlank();
            assertThat(terms.content()).isNotBlank();
        });
    }

    @Test
    void type으로_약관_하나를_찾는다() {
        TermsResponse terms = termsService.get("TERMS_OF_SERVICE");

        assertThat(terms.type()).isEqualTo("TERMS_OF_SERVICE");
        assertThat(terms.title()).isEqualTo("이용약관");
        assertThat(terms.content()).contains("제1조");
    }

    @Test
    void 없는_type이면_TermsNotFoundException을_던진다() {
        assertThatThrownBy(() -> termsService.get("ABC"))
                .isInstanceOf(TermsNotFoundException.class);
    }
}
