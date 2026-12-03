package kr.moadream.wish.adapter.in.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import kr.moadream.image.application.port.in.GetImageUrlQuery;
import kr.moadream.wish.application.port.in.WishItemCommand;
import kr.moadream.wish.domain.WishItem;

/**
 * 담거나 고칠 상품. 선택 항목(매장 이름, 링크, 사진)은 null 이나 빈 문자열이면 없음이다.
 *
 * @param price 가격(원)
 * @param url 상품 링크. http·https
 * @param imageKey 상품 정보 불러오기나 사진 올리기에서 받은 key
 */
public record WishItemRequest(
        @NotBlank @Size(max = WishItem.NAME_MAX_LENGTH) @Pattern(regexp = NO_CONTROL) String name,
        @NotNull @Min(1) @Max(WishItem.MAX_PRICE) Long price,
        @Size(max = WishItem.STORE_NAME_MAX_LENGTH) @Pattern(regexp = NO_CONTROL) String storeName,
        @Size(max = WishItem.URL_MAX_LENGTH) @Pattern(regexp = URL) String url,
        @Size(max = WishItem.IMAGE_KEY_MAX_LENGTH) @Pattern(regexp = "(" + GetImageUrlQuery.KEY_REGEX + ")?")
        String imageKey) {

    /** 제어 문자(줄바꿈, NUL 등)와 짝 없는 서로게이트는 받지 않는다. */
    static final String NO_CONTROL = "[^\\p{Cc}\\p{Cs}]*";

    /** 비우거나, http·https 뒤에 호스트가 오는 공백 없는 주소. */
    static final String URL = "(?i)\\s*|https?://[^\\s/?#\\p{Cc}\\p{Cs}\\p{Z}][^\\s\\p{Cc}\\p{Cs}\\p{Z}]*";

    WishItemCommand toCommand() {
        return new WishItemCommand(name, price, storeName, url, imageKey);
    }
}
