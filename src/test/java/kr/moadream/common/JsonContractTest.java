package kr.moadream.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.json.JsonMapper;

/** coding-rules.md "JSON 규약"을 고정한다. */
@JsonTest
class JsonContractTest {

    enum Status {
        WAITING;

        @Override
        public String toString() {
            return "입금 전";
        }
    }

    record Sample(String fundingId, long targetAmount, Status status, Instant closedAt, LocalDate endDate,
            String memo) {
    }

    @Autowired
    JsonMapper mapper;

    @Test
    void 응답_규약() {
        Sample sample = new Sample("abc", 9_000_000_000L, Status.WAITING,
                Instant.parse("2026-12-20T03:00:00.123456789Z"), LocalDate.parse("2026-12-20"), null);

        assertThat(mapper.writeValueAsString(sample)).isEqualTo("""
                {"fundingId":"abc","targetAmount":9000000000,"status":"WAITING",\
                "closedAt":"2026-12-20T03:00:00.123456Z","endDate":"2026-12-20","memo":null}""");
    }

    @Test
    void 시각은_소수점_6자리로_고정한다() {
        assertThat(mapper.writeValueAsString(Instant.parse("2026-12-20T03:00:00Z")))
                .isEqualTo("\"2026-12-20T03:00:00.000000Z\"");
    }

    @Test
    void 요청의_시각은_오프셋이_있으면_받고_모르는_필드는_무시한다() {
        Sample sample = mapper.readValue("""
                {"fundingId":"abc","targetAmount":1000,"status":"WAITING",\
                "closedAt":"2026-12-20T12:00:00+09:00","endDate":"2026-12-20","unknown":1}""", Sample.class);

        assertThat(sample.closedAt()).isEqualTo(Instant.parse("2026-12-20T03:00:00Z"));
        assertThat(sample.memo()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"2026-12-20T12:00:00\"", "1734663600", "1734663600.5", "\"1734663600\"", "\"\"",
        "[2026,12,20]"})
    void 요청의_시각은_오프셋이_있는_ISO_8601_문자열만_받는다(String closedAt) {
        assertRejected("{\"targetAmount\":0,\"closedAt\":" + closedAt + "}", "closedAt");
    }

    @Test
    void 요청의_시각이_null이면_null이다() {
        assertThat(mapper.readValue("{\"targetAmount\":0,\"closedAt\":null}", Sample.class).closedAt()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"입금 전\"", "0", "\"0\""})
    void 요청의_enum은_이름만_받는다(String status) {
        assertRejected("{\"targetAmount\":0,\"status\":" + status + "}", "status");
    }

    // 다른 필드 때문이 아니라 검사하려는 필드에서 실패했는지 본다.
    private void assertRejected(String json, String field) {
        assertThatThrownBy(() -> mapper.readValue(json, Sample.class))
                .isInstanceOfSatisfying(DatabindException.class,
                        e -> assertThat(e.getPath()).last().extracting(ref -> ref.getPropertyName()).isEqualTo(field));
    }
}
