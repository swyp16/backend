package kr.moadream.product.adapter.outbound.http;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import kr.moadream.product.application.port.outbound.ProductSourcePort;
import kr.moadream.product.domain.ShopProduct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * 상품 조회 데몬(backend-item-lookup)의 {@code GET /product}를 부른다.
 * 데몬 규칙: 연결 2초, 읽기 100초, 자동 재시도 없음.
 */
@Component
class ItemLookupAdapter implements ProductSourcePort {

    private static final Logger log = LoggerFactory.getLogger(ItemLookupAdapter.class);
    private static final int LOG_BODY_MAX = 300;

    private final RestClient rest;

    ItemLookupAdapter(@Value("${app.item-lookup.base-url:http://localhost:8090}") String baseUrl) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2))
                .build());
        factory.setReadTimeout(Duration.ofSeconds(100));
        this.rest = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Override
    public Optional<ShopProduct> fetch(String url) {
        DaemonProduct p;
        try {
            p = rest.get()
                    .uri(b -> b.path("/product").queryParam("url", "{url}").build(url))
                    .retrieve()
                    .body(DaemonProduct.class);
        } catch (RestClientResponseException e) {
            // 400 지원하지 않는 주소, 404 없는 상품은 정상 흐름이다
            String body = e.getResponseBodyAsString();
            String shortBody = body.length() > LOG_BODY_MAX ? body.substring(0, LOG_BODY_MAX) : body;
            if (e.getStatusCode().value() == 400 || e.getStatusCode().value() == 404) {
                log.info("상품 조회 실패 {} {}", e.getStatusCode().value(), shortBody);
            } else {
                log.warn("상품 조회 실패 {} {}", e.getStatusCode().value(), shortBody);
            }
            return Optional.empty();
        } catch (RestClientException e) {
            log.warn("상품 조회 데몬을 부르지 못했다: {}", e.getMessage());
            return Optional.empty();
        }
        if (p == null) {
            log.warn("상품 조회 응답 본문이 없다");
            return Optional.empty();
        }
        try {
            return Optional.of(new ShopProduct(p.name(), p.price() == null ? 0 : p.price(), p.storeName(),
                    p.imageUrl(), p.url()));
        } catch (IllegalArgumentException e) {
            log.warn("상품 조회 응답을 쓸 수 없다: {} ({})", p, e.getMessage());
            return Optional.empty();
        }
    }

    /** 데몬 응답 중 쓰는 것만. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record DaemonProduct(String name, Long price, String imageUrl, String url, String storeName) {
    }
}
