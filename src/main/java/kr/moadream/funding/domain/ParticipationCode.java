package kr.moadream.funding.domain;

import java.util.Locale;
import java.util.Optional;
import kr.moadream.common.Policy;

/** 참여코드 입력값. 앞뒤 공백을 빼고 대문자로 바꾼 뒤 형식을 본다(Policy.PARTICIPATION_CODE_PATTERN). */
public final class ParticipationCode {

    private ParticipationCode() {
    }

    /** 형식에 맞으면 대문자로 바꾼 코드, 아니면 빈 값이다. */
    public static Optional<String> normalize(String input) {
        if (input == null) {
            return Optional.empty();
        }
        String code = input.strip().toUpperCase(Locale.ROOT);
        return code.matches(Policy.PARTICIPATION_CODE_PATTERN) ? Optional.of(code) : Optional.empty();
    }
}
