package kr.moadream.product.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import kr.moadream.common.Policy;
import kr.moadream.product.application.port.inbound.ProductLookupResult;

/**
 * 상품 정보 불러오기 결과. {@code MANUAL}이면 나머지는 모두 null 이고 직접 입력(B02-3)으로 넘긴다.
 *
 * @param price 가격(원)
 * @param storeName 매장 이름. 모르면 null
 * @param imageKey 저장한 대표 이미지. 상품을 담을 때 그대로 보낸다. 이미지를 못 가져왔으면 null
 * @param imageUrl imageKey 의 주소. 화면 표시용
 * @param url 상품 주소(추적 파라미터를 뺀 것)
 */
public record ProductLookupResponse(
        Result result,
        String name,
        Long price,
        String storeName,
        String imageKey,
        String imageUrl,
        String url) {

    static final ProductLookupResponse MANUAL = from(ProductLookupResult.MANUAL);

    static ProductLookupResponse from(ProductLookupResult r) {
        return new ProductLookupResponse(r.found() ? Result.FOUND : Result.MANUAL, r.name(), r.price(), r.storeName(),
                r.imageKey(), r.imageUrl(), r.url());
    }

    @Schema(description = "FOUND: 불러옴, MANUAL: 직접 입력으로 넘긴다(지원하지 않는 링크, 없는 상품, 조회 실패, "
            + Policy.PRODUCT_LOOKUP_WAIT_SECONDS + "초 초과)")
    public enum Result {
        FOUND,
        MANUAL
    }
}
