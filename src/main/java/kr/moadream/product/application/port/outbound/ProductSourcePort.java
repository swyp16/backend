package kr.moadream.product.application.port.outbound;

import java.util.Optional;
import kr.moadream.product.domain.ShopProduct;

public interface ProductSourcePort {

    /** 상품 링크로 쇼핑몰의 상품을 읽는다. 지원하지 않는 링크, 없는 상품, 실패는 빈 값이다. 1분 넘게 걸릴 수 있다. */
    Optional<ShopProduct> fetch(String url);
}
