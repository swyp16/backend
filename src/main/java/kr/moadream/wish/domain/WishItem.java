package kr.moadream.wish.domain;

import java.time.Instant;
import java.util.regex.Pattern;

/**
 * 위시리스트에 담은 상품. 회원마다 위시리스트가 하나 있다.
 * 상품명은 앞뒤 공백을 빼고 1~100자, 가격은 1원~10억 원이다.
 * 매장 이름, 상품 링크(http·https 뒤에 호스트, userinfo 없음), 이미지 key 는 선택이고 비어 있으면 null 이다.
 *
 * @param id 저장하기 전에는 null
 * @param createdAt 담은 시각. 저장하기 전에는 null
 */
public record WishItem(
        String id,
        String memberId,
        String name,
        long price,
        String storeName,
        String url,
        String imageKey,
        Instant createdAt) {

    public static final int NAME_MAX_LENGTH = 100;
    public static final long MAX_PRICE = 1_000_000_000L;
    public static final int STORE_NAME_MAX_LENGTH = 50;
    public static final int URL_MAX_LENGTH = 2048;
    public static final int IMAGE_KEY_MAX_LENGTH = 255;

    /** 링크 어디에도 올 수 없는 글자: 공백, 제어 문자, 짝 없는 서로게이트, 백슬래시, 글자 방향을 바꾸는 문자. */
    private static final String URL_FORBIDDEN = "\\s\\p{Cc}\\p{Cs}\\p{Z}\\\\\\u200E\\u200F\\u061C\\u202A-\\u202E\\u2066-\\u2069";

    /**
     * http·https 주소. 호스트 자리(첫 {@code / ? #} 앞)는 비어 있지 않고 {@code :}로 시작하지 않으며 {@code @}가 없다.
     * {@link #URL_FORBIDDEN} 글자는 어디에도 없다(브라우저는 백슬래시를 {@code /}로 읽어 호스트가 달라진다).
     */
    public static final String URL_REGEX = "(?i)https?://[^/?#@:" + URL_FORBIDDEN + "][^/?#@" + URL_FORBIDDEN + "]*"
            + "(?:[/?#][^" + URL_FORBIDDEN + "]*)?";

    private static final Pattern HTTP_URL = Pattern.compile(URL_REGEX);

    public WishItem {
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("회원 ID가 없다");
        }
        name = name == null ? "" : name.strip();
        if (name.isEmpty() || name.length() > NAME_MAX_LENGTH) {
            throw new IllegalArgumentException("상품명은 1~" + NAME_MAX_LENGTH + "자다");
        }
        if (price < 1 || price > MAX_PRICE) {
            throw new IllegalArgumentException("가격은 1~" + MAX_PRICE + "원이다");
        }
        storeName = blankToNull(storeName);
        if (storeName != null && storeName.length() > STORE_NAME_MAX_LENGTH) {
            throw new IllegalArgumentException("매장 이름은 " + STORE_NAME_MAX_LENGTH + "자 이하다");
        }
        url = blankToNull(url);
        if (url != null && (url.length() > URL_MAX_LENGTH || !HTTP_URL.matcher(url).matches())) {
            throw new IllegalArgumentException("상품 링크는 " + URL_MAX_LENGTH + "자 이하의 http·https 주소다");
        }
        imageKey = blankToNull(imageKey);
        if (imageKey != null && imageKey.length() > IMAGE_KEY_MAX_LENGTH) {
            throw new IllegalArgumentException("이미지 key 는 " + IMAGE_KEY_MAX_LENGTH + "자 이하다");
        }
    }

    /** 새로 담는 상품. ID와 담은 시각은 저장할 때 정해진다. */
    public static WishItem add(String memberId, String name, long price, String storeName, String url,
            String imageKey) {
        return new WishItem(null, memberId, name, price, storeName, url, imageKey, null);
    }

    /** 상품명·가격·링크·사진을 모두 바꾼다. ID, 회원, 매장 이름, 담은 시각은 그대로다. */
    public WishItem change(String name, long price, String url, String imageKey) {
        return new WishItem(id, memberId, name, price, storeName, url, imageKey, createdAt);
    }

    public boolean isOwnedBy(String memberId) {
        return this.memberId.equals(memberId);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
