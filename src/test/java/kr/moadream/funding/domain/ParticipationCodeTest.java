package kr.moadream.funding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ParticipationCodeTest {

    @ParameterizedTest
    @CsvSource({"AB12CD,AB12CD", "ab12cd,AB12CD", "' aB12cD ',AB12CD", "000000,000000"})
    void 영문_숫자_6자리는_대문자로_바꾼다(String input, String expected) {
        assertThat(ParticipationCode.normalize(input)).hasValue(expected);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "AB12C", "AB12CDE", "AB-12C", "AB 12C", "가나다라마바", "ＡＢ１２ＣＤ"})
    void 형식이_틀리면_빈_값이다(String input) {
        assertThat(ParticipationCode.normalize(input)).isEmpty();
    }
}
