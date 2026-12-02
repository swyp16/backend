package kr.moadream.image.domain;

import java.util.regex.Pattern;

/**
 * 저장소 안의 이미지 위치. {@code products/ab12.jpg}처럼 소문자·숫자·{@code -}로 된 상대 경로다.
 * DB 에는 이 값만 저장하고, 화면에 줄 주소는 저장소가 만든다.
 */
public record ImageKey(String value) {

    private static final Pattern FORMAT = Pattern.compile("[a-z0-9-]+(/[a-z0-9-]+)*\\.[a-z0-9]+");

    public ImageKey {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("쓸 수 없는 이미지 key: " + value);
        }
    }
}
