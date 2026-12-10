package kr.moadream.member.domain;

/**
 * 프로필 이름. 앞뒤 공백을 빼고 1~20자다.
 */
public record MemberName(String value) {

    public static final int MAX_LENGTH = 20;

    public MemberName {
        value = value == null ? "" : value.strip();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("이름은 1~" + MAX_LENGTH + "자다");
        }
    }

    /**
     * 새로 받는 이름. 생성자 규칙에 더해 제어문자, 서로게이트, 줄·문단 구분 문자, 글자 방향 제어문자를 받지 않고,
     * 눈에 보이는 글자가 하나는 있어야 한다. 이미 저장된 이름은 생성자로 읽는다.
     */
    public static MemberName of(String value) {
        MemberName name = new MemberName(value);
        if (name.value.codePoints().anyMatch(MemberName::isForbidden)
                || name.value.codePoints().allMatch(MemberName::isBlank)) {
            throw new IllegalArgumentException("이름에 쓸 수 없는 글자가 있거나 보이는 글자가 없다");
        }
        return name;
    }

    private static boolean isForbidden(int c) {
        int type = Character.getType(c);
        return type == Character.CONTROL || type == Character.SURROGATE
                || type == Character.LINE_SEPARATOR || type == Character.PARAGRAPH_SEPARATOR
                || (c >= 0x202A && c <= 0x202E) || (c >= 0x2066 && c <= 0x2069);
    }

    /** 빈칸으로 보이는 글자. 다른 글자와 함께 있으면 받는다(이모지의 ZWJ 등). */
    private static boolean isBlank(int c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c) || Character.getType(c) == Character.FORMAT
                || c == 0x3164 || c == 0x115F || c == 0x1160 || c == 0xFFA0 || c == 0x2800;
    }
}
