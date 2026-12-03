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
}
