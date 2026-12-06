package kr.moadream.product.application.port.outbound;

import java.util.Optional;

public interface ShopImagePort {

    /**
     * 쇼핑몰 이미지 서버에서 이미지를 받는다. 받지 않는 주소이거나 실패하면 빈 값이다.
     * 본문은 {@code maxBytes + 1}바이트까지만 읽는다(넘었는지는 받는 쪽이 판단한다).
     */
    Optional<ShopImage> download(String imageUrl, int maxBytes);

    record ShopImage(String contentType, byte[] content) {
    }
}
