package kr.moadream.product.adapter.outbound.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import kr.moadream.product.application.port.outbound.ShopImagePort.ShopImage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ShopImageAdapterTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 1, 2, 3};

    private final Map<String, AtomicInteger> hits = new ConcurrentHashMap<>();
    private HttpServer server;
    private ShopImageAdapter adapter;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/a.png", e -> respond(e, 200, "image/png", PNG));
        server.createContext("/big.png", e -> respond(e, 200, "image/png", new byte[100]));
        server.createContext("/page.html", e -> respond(e, 200, "text/html", PNG));
        server.createContext("/moved.png", e -> {
            count(e);
            e.getResponseHeaders().set("Location", base() + "/a.png");
            e.sendResponseHeaders(302, -1);
            e.close();
        });
        server.createContext("/stall.png", e -> stall(e, 0));
        server.createContext("/slow-stall.png", e -> stall(e, 400));
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        adapter = new ShopImageAdapter(uri -> true);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private String base() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private void count(HttpExchange e) {
        hits.computeIfAbsent(e.getRequestURI().getPath(), k -> new AtomicInteger()).incrementAndGet();
    }

    private int hitsOf(String path) {
        return hits.getOrDefault(path, new AtomicInteger()).get();
    }

    private void respond(HttpExchange e, int status, String type, byte[] bytes) throws IOException {
        count(e);
        e.getResponseHeaders().set("Content-Type", type);
        e.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            e.getResponseBody().write(bytes);
        }
        e.close();
    }

    // 헤더를 headerDelayMillis 늦게 보내고, 본문은 10바이트만 보낸 뒤 멈춘다.
    private void stall(HttpExchange e, long headerDelayMillis) throws IOException {
        try {
            Thread.sleep(headerDelayMillis);
            e.getResponseHeaders().set("Content-Type", "image/png");
            e.sendResponseHeaders(200, 1000);
            e.getResponseBody().write(new byte[10]);
            e.getResponseBody().flush();
            Thread.sleep(5000);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
        e.close();
    }

    @Test
    void 이미지를_내용_타입과_함께_받는다() {
        Optional<ShopImage> image = adapter.download(base() + "/a.png", 1024);

        assertThat(image).hasValueSatisfying(i -> {
            assertThat(i.contentType()).isEqualTo("image/png");
            assertThat(i.content()).isEqualTo(PNG);
        });
    }

    @Test
    void 요청이_200이_아니면_빈_값이다() {
        assertThat(adapter.download(base() + "/none.png", 1024)).isEmpty();
    }

    @Test
    void 리다이렉트는_따라가지_않는다() {
        assertThat(adapter.download(base() + "/moved.png", 1024)).isEmpty();
        assertThat(hitsOf("/moved.png")).isEqualTo(1);
        assertThat(hitsOf("/a.png")).isZero();
    }

    @Test
    void 이미지가_아닌_콘텐츠_타입이면_빈_값이다() {
        assertThat(adapter.download(base() + "/page.html", 1024)).isEmpty();
    }

    @Test
    void 한도를_넘는_본문은_한도_더하기_1바이트만_읽는다() {
        Optional<ShopImage> image = adapter.download(base() + "/big.png", 10);

        assertThat(image).hasValueSatisfying(i -> assertThat(i.content()).hasSize(11));
    }

    @Test
    void 본문이_멈추면_마감_안에_빈_값이다() {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();
        ShopImageAdapter shortDeadline = new ShopImageAdapter(client, uri -> true, Duration.ofMillis(300));

        long start = System.nanoTime();
        Optional<ShopImage> image = shortDeadline.download(base() + "/stall.png", 1024);
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

        assertThat(image).isEmpty();
        assertThat(elapsed).isLessThan(Duration.ofSeconds(2));
    }

    @Test
    void 헤더가_늦고_본문이_멈춰도_다운로드_전체가_마감_하나_안에_빈_값이다() {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();
        ShopImageAdapter shortDeadline = new ShopImageAdapter(client, uri -> true, Duration.ofMillis(600));

        long start = System.nanoTime();
        Optional<ShopImage> image = shortDeadline.download(base() + "/slow-stall.png", 1024);
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

        // 본문에 마감을 새로 주면 헤더 400ms + 본문 600ms로 1초 가까이 걸린다.
        assertThat(image).isEmpty();
        assertThat(elapsed).isLessThan(Duration.ofMillis(800));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://shop-phinf.pstatic.net/a.jpg",
            "https://image.msscdn.net/images/goods_img/a.jpg",
            "https://SHOP-PHINF.PSTATIC.NET:443/a.jpg"})
    void 쇼핑몰_이미지_서버_주소는_받는다(String url) {
        assertThat(ShopImageAdapter.isShopImage(URI.create(url))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://shop-phinf.pstatic.net/a.jpg",
            "https://pstatic.net.evil.com/a.jpg",
            "https://evilpstatic.net/a.jpg",
            "https://shop-phinf.pstatic.net:8443/a.jpg",
            "https://user@shop-phinf.pstatic.net/a.jpg",
            "https://169.254.169.254/latest/meta-data",
            "file:///etc/passwd"})
    void 그_밖의_주소는_받지_않는다(String url) {
        assertThat(ShopImageAdapter.isShopImage(URI.create(url))).isFalse();
    }

    @Test
    void 실제_판별로_루프백_http_주소는_요청도_보내지_않는다() {
        ShopImageAdapter real = new ShopImageAdapter(ShopImageAdapter::isShopImage);

        assertThat(real.download(base() + "/a.png", 1024)).isEmpty();
        assertThat(hits).isEmpty();
    }

    @Test
    void 깨진_주소는_예외_없이_빈_값이다() {
        assertThat(adapter.download("https://exa mple.com/a b", 1024)).isEmpty();
    }
}
