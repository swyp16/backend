package kr.moadream.product.adapter.inbound.web;

import kr.moadream.product.adapter.inbound.web.ProductLookupResponse.Result;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** 네이버·무신사 링크면 정해진 상품을, 그 밖은 MANUAL 을 준다. 이미지는 없다. */
@RestController
@Profile("mock")
class ProductLookupMockController implements ProductLookupApi {

    @Override
    public ProductLookupResponse lookup(String url) {
        if (!url.matches("https?://(m\\.|www\\.)?(smartstore\\.naver|brand\\.naver|musinsa)\\.com/.*")) {
            return ProductLookupResponse.MANUAL;
        }
        return new ProductLookupResponse(Result.FOUND, "노이즈캔슬링 무선 헤드폰", 389_000L, "사운드랩", null, null, url);
    }
}
