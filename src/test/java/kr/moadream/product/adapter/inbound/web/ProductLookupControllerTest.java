package kr.moadream.product.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import kr.moadream.product.adapter.inbound.web.ProductLookupResponse.Result;
import kr.moadream.product.application.port.inbound.LookupProductUseCase;
import kr.moadream.product.application.port.inbound.ProductLookupResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(ProductLookupController.class)
class ProductLookupControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    LookupProductUseCase lookupProduct;

    @Test
    void 링크로_불러온다() {
        String url = "https://smartstore.naver.com/s/products/1?a=1&b=2";
        given(lookupProduct.lookup(url)).willReturn(new ProductLookupResult(true, "상품", 38_000L, "건웍스",
                "products/a.jpg", "https://api.test/images/products/a.jpg", "u"));

        assertThat(mvc.get().uri("/v1/products/lookup?url={url}", url))
                .hasStatusOk()
                .bodyJson().isLenientlyEqualTo("""
                        {"result":"FOUND","name":"상품","price":38000,"storeName":"건웍스","imageKey":"products/a.jpg",
                         "imageUrl":"https://api.test/images/products/a.jpg","url":"u"}""");
    }

    @Test
    void 불러오지_못하면_MANUAL이다() {
        given(lookupProduct.lookup("https://www.coupang.com/vp/products/1")).willReturn(ProductLookupResult.MANUAL);

        assertThat(mvc.get().uri("/v1/products/lookup?url={url}", "https://www.coupang.com/vp/products/1"))
                .hasStatusOk()
                .bodyJson().isLenientlyEqualTo("{\"result\":\"MANUAL\"}");
        assertThat(mvc.get().uri("/v1/products/lookup?url={url}", "https://www.coupang.com/vp/products/1"))
                .bodyJson().extractingPath("$.name").isNull();
    }

    @Test
    void 링크가_비면_400이다() {
        assertThat(mvc.get().uri("/v1/products/lookup?url= "))
                .hasStatus(400)
                .bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
    }

    @Test
    void mock은_네이버_무신사_링크만_불러온다() {
        ProductLookupMockController mock = new ProductLookupMockController();

        assertThat(mock.lookup("https://smartstore.naver.com/s/products/1").result()).isEqualTo(Result.FOUND);
        assertThat(mock.lookup("https://m.brand.naver.com/b/products/1").result()).isEqualTo(Result.FOUND);
        assertThat(mock.lookup("https://www.musinsa.com/products/1").result()).isEqualTo(Result.FOUND);
        assertThat(mock.lookup("https://www.coupang.com/vp/products/1").result()).isEqualTo(Result.MANUAL);
    }
}
