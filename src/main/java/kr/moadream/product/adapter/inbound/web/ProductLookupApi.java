package kr.moadream.product.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import kr.moadream.common.Policy;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "상품")
@RequestMapping("/v1/products")
public interface ProductLookupApi {

    @Operation(summary = "상품 정보 불러오기",
            description = "상품 링크로 상품명·가격·매장 이름·대표 이미지를 불러온다(B02-1, C01). 항상 200 이다. "
                    + "지원 쇼핑몰은 네이버 스마트스토어·브랜드스토어와 무신사다. 그 밖의 링크나 실패, "
                    + Policy.PRODUCT_LOOKUP_WAIT_SECONDS + "초 초과는 result=MANUAL 이다. "
                    + "첫 조회는 10초 안팎 걸린다. "
                    + "mock 서버는 네이버 스마트스토어·브랜드스토어·무신사 링크면 정해진 상품(이미지 없음)을, 그 밖의 링크면 MANUAL 을 준다.")
    @GetMapping("/lookup")
    ProductLookupResponse lookup(
            @Parameter(description = "상품 링크") @RequestParam @NotBlank @Size(max = 2048) String url);
}
