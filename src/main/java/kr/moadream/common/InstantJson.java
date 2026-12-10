package kr.moadream.common;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import org.springframework.boot.jackson.JacksonComponent;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

/**
 * Instant 의 JSON·파라미터 형식(coding-rules.md "JSON 규약").
 * 쓸 때는 UTC, 소수점 아래 6자리 고정(2026-12-20T03:00:00.000000Z). DB 정밀도가 마이크로초다.
 * 읽을 때는 오프셋이 있는 ISO-8601 문자열만 받는다. 숫자 타임스탬프와 빈 문자열은 거부한다.
 * 요청 본문(Jackson)과 쿼리·경로 파라미터(Spring 변환)에 같은 규칙을 건다.
 */
@JacksonComponent
class InstantJson implements WebMvcConfigurer {

    private static final DateTimeFormatter FORMAT = new DateTimeFormatterBuilder().appendInstant(6).toFormatter();

    static Instant parse(String text) {
        return OffsetDateTime.parse(text).toInstant();
    }

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, Instant.class, InstantJson::parse);
    }

    static class Serializer extends ValueSerializer<Instant> {

        @Override
        public void serialize(Instant value, JsonGenerator gen, SerializationContext ctxt) {
            gen.writeString(FORMAT.format(value));
        }
    }

    static class Deserializer extends ValueDeserializer<Instant> {

        @Override
        public Instant deserialize(JsonParser p, DeserializationContext ctxt) {
            if (!p.hasToken(JsonToken.VALUE_STRING)) {
                return (Instant) ctxt.handleUnexpectedToken(Instant.class, p);
            }
            String text = p.getString();
            try {
                return parse(text);
            } catch (DateTimeParseException e) {
                return (Instant) ctxt.handleWeirdStringValue(Instant.class, text, "오프셋이 있는 ISO-8601 시각이 아니다");
            }
        }
    }
}
