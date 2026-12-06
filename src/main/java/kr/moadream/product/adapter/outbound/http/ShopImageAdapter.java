package kr.moadream.product.adapter.outbound.http;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Predicate;
import kr.moadream.product.application.port.outbound.ShopImagePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 쇼핑몰 이미지 서버(https, {@code *.pstatic.net}, {@code *.msscdn.net})에서만 받는다. 리다이렉트는 따라가지 않는다.
 * 다운로드 전체(응답 헤더와 본문)에 마감 하나(기본 5초)를 건다.
 */
@Component
class ShopImageAdapter implements ShopImagePort {

    private static final Logger log = LoggerFactory.getLogger(ShopImageAdapter.class);
    private static final List<String> IMAGE_HOSTS = List.of(".pstatic.net", ".msscdn.net");
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final HttpClient http;
    private final Predicate<URI> allowed;
    private final Duration timeout;

    @Autowired
    ShopImageAdapter() {
        this(ShopImageAdapter::isShopImage);
    }

    ShopImageAdapter(Predicate<URI> allowed) {
        this(HttpClient.newBuilder().connectTimeout(TIMEOUT).followRedirects(HttpClient.Redirect.NEVER).build(), allowed, TIMEOUT);
    }

    ShopImageAdapter(HttpClient http, Predicate<URI> allowed, Duration timeout) {
        this.http = http;
        this.allowed = allowed;
        this.timeout = timeout;
    }

    static boolean isShopImage(URI uri) {
        String host = uri.getHost();
        return "https".equals(uri.getScheme()) && host != null && uri.getUserInfo() == null
                && (uri.getPort() == -1 || uri.getPort() == 443)
                && IMAGE_HOSTS.stream().anyMatch(host.toLowerCase(Locale.ROOT)::endsWith);
    }

    @Override
    public Optional<ShopImage> download(String imageUrl, int maxBytes) {
        long deadline = System.nanoTime() + timeout.toNanos();
        URI uri;
        try {
            uri = URI.create(imageUrl);
        } catch (IllegalArgumentException e) {
            log.warn("이미지 주소가 아니다: {}", e.getMessage());
            return Optional.empty();
        }
        try {
            if (!allowed.test(uri)) {
                log.warn("받지 않는 이미지 주소다: {}", uri);
                return Optional.empty();
            }
            HttpResponse<InputStream> response = http.send(
                    HttpRequest.newBuilder(uri).timeout(timeout).GET().build(), HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream body = response.body()) {
                String type = response.headers().firstValue("Content-Type").orElse("");
                if (response.statusCode() != 200 || !type.toLowerCase(Locale.ROOT).startsWith("image/")) {
                    log.warn("이미지를 받지 못했다 {} {}: {}", response.statusCode(), type, uri);
                    return Optional.empty();
                }
                // HttpRequest.timeout은 응답 헤더까지만 덮으므로 본문은 별도 스레드에서 읽고 마감까지 남은 시간만 기다린다.
                // 남은 시간이 0 이하면 get은 기다리지 않는다. 아직 다 못 읽었으면 곧바로 TimeoutException이다.
                FutureTask<byte[]> read = new FutureTask<>(() -> body.readNBytes(maxBytes + 1));
                Thread.ofVirtual().name("shop-image-read").start(read);
                try {
                    return Optional.of(new ShopImage(type, read.get(deadline - System.nanoTime(), TimeUnit.NANOSECONDS)));
                } catch (TimeoutException e) {
                    read.cancel(true);
                    log.warn("이미지 본문을 제때 받지 못했다: {}", uri);
                } catch (ExecutionException e) {
                    log.warn("이미지를 받지 못했다: {} ({})", uri, e.getCause().toString());
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            log.warn("이미지를 받지 못했다: {} ({})", uri, e.toString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return Optional.empty();
    }
}
