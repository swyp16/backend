package kr.moadream.product.adapter.outbound.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import kr.moadream.product.domain.ShopProduct;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ItemLookupAdapterTest {

    private static final String PRODUCT_URL = "https://shop.example.com/p/1?NaPm=a&b=c";

    private HttpServer server;
    private ItemLookupAdapter adapter;
    private volatile int status;
    private volatile String body;
    private volatile String receivedUrl;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/product", this::handle);
        server.start();
        adapter = new ItemLookupAdapter("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private void handle(HttpExchange e) throws IOException {
        for (String param : e.getRequestURI().getRawQuery().split("&")) {
            if (param.startsWith("url=")) {
                receivedUrl = URLDecoder.decode(param.substring(4), StandardCharsets.UTF_8);
            }
        }
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        e.getResponseHeaders().set("Content-Type", "application/json");
        e.sendResponseHeaders(status, bytes.length);
        e.getResponseBody().write(bytes);
        e.close();
    }

    private static String ok(String name, String price) {
        return """
                {"shop":"naver","productId":"1","name":%s,"imageUrl":"https://shop-phinf.pstatic.net/a.jpg",\
                "price":%s,"availability":"IN_STOCK","url":"https://shop.example.com/p/1","storeName":"모아샵",\
                "elapsedMs":12,"extra":"x"}""".formatted(name, price);
    }

    private Optional<ShopProduct> fetch(int status, String body) {
        this.status = status;
        this.body = body;
        return adapter.fetch(PRODUCT_URL);
    }

    @Test
    void 데몬_응답을_상품으로_옮기고_주소를_그대로_보낸다() {
        Optional<ShopProduct> product = fetch(200, ok("\"운동화\"", "39000"));

        assertThat(product).hasValueSatisfying(p -> {
            assertThat(p.name()).isEqualTo("운동화");
            assertThat(p.price()).isEqualTo(39000);
            assertThat(p.storeName()).isEqualTo("모아샵");
            assertThat(p.imageUrl()).isEqualTo("https://shop-phinf.pstatic.net/a.jpg");
            assertThat(p.url()).isEqualTo("https://shop.example.com/p/1");
        });
        assertThat(receivedUrl).isEqualTo(PRODUCT_URL);
    }

    @Test
    void 지원하지_않는_주소_400이면_빈_값이다() {
        assertThat(fetch(400, "{\"error\":\"UNSUPPORTED_URL\"}")).isEmpty();
    }

    @Test
    void 없는_상품_404이면_빈_값이다() {
        assertThat(fetch(404, "{\"error\":\"NOT_FOUND\"}")).isEmpty();
    }

    @Test
    void 데몬이_바쁜_503이면_빈_값이다() {
        assertThat(fetch(503, "{\"error\":\"BUSY\"}")).isEmpty();
    }

    @Test
    void 상품명이_비었으면_빈_값이다() {
        assertThat(fetch(200, ok("\" \"", "39000"))).isEmpty();
    }

    @Test
    void 가격이_null이면_빈_값이다() {
        assertThat(fetch(200, ok("\"운동화\"", "null"))).isEmpty();
    }

    @Test
    void 가격이_0이면_빈_값이다() {
        assertThat(fetch(200, ok("\"운동화\"", "0"))).isEmpty();
    }

    @Test
    void 데몬이_꺼져_있으면_빈_값이다() {
        server.stop(0);

        assertThat(adapter.fetch(PRODUCT_URL)).isEmpty();
    }
}
