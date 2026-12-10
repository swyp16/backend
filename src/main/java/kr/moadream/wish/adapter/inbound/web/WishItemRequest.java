package kr.moadream.wish.adapter.inbound.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import kr.moadream.image.application.port.inbound.GetImageUrlQuery;
import kr.moadream.wish.application.port.inbound.WishItemCommand;
import kr.moadream.wish.domain.WishItem;

/**
 * 담거나 고칠 상품. 선택 항목(매장 이름, 링크, 사진)은 null 이나 빈 문자열이면 없음이다.
 * 매장 이름은 담을 때만 쓰고 수정에서는 무시한다.
 *
 * @param price 가격(원)
 * @param url 상품 링크. http·https
 * @param imageKey 상품 정보 불러오기나 사진 올리기에서 받은 key
 */
public record WishItemRequest(
        @NotBlank @Size(max = WishItem.NAME_MAX_LENGTH) @Pattern(regexp = NO_CONTROL) @Pattern(regexp = VISIBLE)
        String name,
        @NotNull @Min(1) @Max(WishItem.MAX_PRICE) Long price,
        @Size(max = WishItem.STORE_NAME_MAX_LENGTH) @Pattern(regexp = NO_CONTROL) String storeName,
        @Size(max = WishItem.URL_MAX_LENGTH) @Pattern(regexp = URL) String url,
        @Size(max = WishItem.IMAGE_KEY_MAX_LENGTH) @Pattern(regexp = "(" + GetImageUrlQuery.KEY_REGEX + ")?")
        String imageKey) {

    /**
     * 제어 문자(줄바꿈, NUL 등), 짝 없는 서로게이트, 글자 방향을 바꾸는 문자(U+200E, U+200F, U+061C,
     * U+202A~202E, U+2066~2069)는 받지 않는다.
     */
    static final String NO_CONTROL = "[^\\p{Cc}\\p{Cs}\\u200E\\u200F\\u061C\\u202A-\\u202E\\u2066-\\u2069]*";

    /** 공백류(U+00A0 포함)와 서식 문자(Cf)가 아닌 글자가 하나는 있다. */
    static final String VISIBLE = "(?s)[\\p{Z}\\p{Cf}]*+[^\\p{Z}\\p{Cf}].*";

    /** 비우거나, {@link WishItem#URL_REGEX} 주소. */
    static final String URL = "\\s*|" + WishItem.URL_REGEX;

    WishItemCommand toCommand() {
        return new WishItemCommand(name, price, storeName, url, imageKey);
    }
}
