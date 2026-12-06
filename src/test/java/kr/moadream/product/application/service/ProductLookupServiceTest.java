package kr.moadream.product.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.Supplier;
import kr.moadream.image.application.port.inbound.GetImageUrlQuery;
import kr.moadream.image.application.port.inbound.StoreImageUseCase;
import kr.moadream.product.application.port.inbound.ProductLookupResult;
import kr.moadream.product.application.port.outbound.ProductSourcePort;
import kr.moadream.product.application.port.outbound.ShopImagePort;
import kr.moadream.product.application.port.outbound.ShopImagePort.ShopImage;
import kr.moadream.product.domain.ShopProduct;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ProductLookupServiceTest {

    private static final String URL = "https://smartstore.naver.com/s/products/1";
    private static final ShopProduct PRODUCT =
            new ShopProduct("상품", 38_000L, "건웍스", "https://shop.test/a.jpg", URL);
    private static final Duration LONG_WAIT = Duration.ofSeconds(2);
    private static final Duration LONG_GIVE_UP = Duration.ofMinutes(2);

    private final ConcurrentHashMap<String, AtomicInteger> sourceCalls = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> fetchedUrls = new ConcurrentHashMap<>();
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-01T00:00:00Z"));

    private ShopImagePort shopImages = (url, max) -> Optional.of(new ShopImage("image/jpeg", new byte[] {1, 2, 3}));
    private StoreImageUseCase storeImage = (folder, contentType, content) -> "products/abc.jpg";
    private GetImageUrlQuery imageUrl = key -> "https://img.test/" + key;
    private final CountDownLatch release = new CountDownLatch(1);

    @AfterEach
    void 막아둔_조회를_푼다() {
        release.countDown();
    }

    @Test
    void 불러오면_상품과_이미지를_준다() {
        byte[] content = {1, 2, 3};
        AtomicReference<String> downloadedUrl = new AtomicReference<>();
        AtomicLong downloadedMax = new AtomicLong();
        AtomicReference<String> storedFolder = new AtomicReference<>();
        AtomicReference<String> storedContentType = new AtomicReference<>();
        AtomicReference<byte[]> storedContent = new AtomicReference<>();
        AtomicReference<String> requestedKey = new AtomicReference<>();
        shopImages = (url, max) -> {
            downloadedUrl.set(url);
            downloadedMax.set(max);
            return Optional.of(new ShopImage("image/png", content));
        };
        storeImage = (folder, contentType, bytes) -> {
            storedFolder.set(folder);
            storedContentType.set(contentType);
            storedContent.set(bytes);
            return "products/abc.jpg";
        };
        imageUrl = key -> {
            requestedKey.set(key);
            return "https://img.test/" + key;
        };
        ProductLookupService service = service(source(() -> Optional.of(PRODUCT)), LONG_WAIT, LONG_GIVE_UP);

        ProductLookupResult result = service.lookup("  " + URL + "  ");

        assertThat(result).isEqualTo(new ProductLookupResult(true, "상품", 38_000L, "건웍스", "products/abc.jpg",
                "https://img.test/products/abc.jpg", URL));
        assertThat(fetchedUrls.keySet()).containsExactly(URL);
        assertThat(downloadedUrl.get()).isEqualTo(PRODUCT.imageUrl());
        assertThat(downloadedMax.get()).isEqualTo(StoreImageUseCase.MAX_BYTES);
        assertThat(storedFolder.get()).isEqualTo("products");
        assertThat(storedContentType.get()).isEqualTo("image/png");
        assertThat(storedContent.get()).isSameAs(content);
        assertThat(requestedKey.get()).isEqualTo("products/abc.jpg");
    }

    @Test
    void 상품이_없으면_직접_입력이다() {
        ProductLookupService service = service(source(Optional::empty), LONG_WAIT, LONG_GIVE_UP);

        assertThat(service.lookup(URL)).isEqualTo(ProductLookupResult.MANUAL);
    }

    @Test
    void 이미지를_못_받으면_이미지_없이_불러온다() {
        shopImages = (url, max) -> Optional.empty();

        assertImageless(PRODUCT);
    }

    @Test
    void 이미지를_저장하지_못하면_이미지_없이_불러온다() {
        storeImage = (folder, contentType, content) -> {
            throw new IllegalArgumentException("형식이 맞지 않는다");
        };

        assertImageless(PRODUCT);
    }

    @Test
    void 상품에_이미지_주소가_없으면_이미지_없이_불러온다() {
        assertImageless(new ShopProduct("상품", 38_000L, "건웍스", null, URL));
    }

    @Test
    void 오래_걸리면_직접_입력으로_넘기고_뒤에서_끝낸다() throws InterruptedException {
        ProductLookupService service = service(source(() -> {
            sleep(300);
            return Optional.of(PRODUCT);
        }), Duration.ofMillis(50), LONG_GIVE_UP);

        assertThat(service.lookup(URL)).isEqualTo(ProductLookupResult.MANUAL);

        ProductLookupResult result = pollUntil(service, r -> r.found());
        assertThat(result.found()).isTrue();
        assertThat(result.name()).isEqualTo("상품");
        assertThat(calls()).isEqualTo(1);
    }

    @Test
    void 같은_링크를_동시에_조회하면_한_번만_불러온다() throws Exception {
        ProductLookupService service = service(source(() -> {
            sleep(200);
            return Optional.of(PRODUCT);
        }), LONG_WAIT, LONG_GIVE_UP);

        List<ProductLookupResult> results = new ArrayList<>();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<ProductLookupResult>> futures = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                futures.add(executor.submit(() -> service.lookup(URL)));
            }
            for (Future<ProductLookupResult> future : futures) {
                results.add(future.get());
            }
        }

        assertThat(results).hasSize(5).allMatch(ProductLookupResult::found);
        assertThat(calls()).isEqualTo(1);
    }

    @Test
    void 하루_동안은_캐시를_쓰고_지나면_다시_불러온다() {
        ProductLookupService service = service(source(() -> Optional.of(PRODUCT)), LONG_WAIT, LONG_GIVE_UP);
        Instant start = clock.instant();

        assertThat(service.lookup(URL).found()).isTrue();
        clock.set(start.plus(Duration.ofHours(23)));
        assertThat(service.lookup(URL).found()).isTrue();
        assertThat(calls()).isEqualTo(1);

        clock.set(start.plus(Duration.ofHours(24)));
        assertThat(service.lookup(URL).found()).isTrue();
        assertThat(calls()).isEqualTo(2);
    }

    @Test
    void 조회가_끝나지_않으면_포기_시간_뒤에_다시_불러온다() {
        ProductLookupService service = service(source(() -> {
            try {
                release.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return Optional.of(PRODUCT);
        }), Duration.ofMillis(30), Duration.ofMillis(500));

        assertThat(service.lookup(URL)).isEqualTo(ProductLookupResult.MANUAL);
        long started = System.nanoTime() + Duration.ofSeconds(2).toNanos();
        while (calls() < 1 && System.nanoTime() < started) {
            sleep(5);
        }
        assertThat(calls()).isEqualTo(1);

        assertThat(service.lookup(URL)).isEqualTo(ProductLookupResult.MANUAL);
        assertThat(calls()).isEqualTo(1);

        long deadline = System.nanoTime() + Duration.ofSeconds(2).toNanos();
        while (calls() < 2 && System.nanoTime() < deadline) {
            service.lookup(URL);
            sleep(20);
        }

        assertThat(calls()).isEqualTo(2);
    }

    @Test
    void 포기한_조회가_뒤늦게_끝나도_캐시를_덮어쓰지_않는다() throws InterruptedException {
        CountDownLatch oldRelease = new CountDownLatch(1);
        CountDownLatch oldImageRequested = new CountDownLatch(1);
        AtomicInteger fetches = new AtomicInteger();
        AtomicReference<Thread> oldWorker = new AtomicReference<>();
        shopImages = (url, max) -> {
            if (url.endsWith("old.jpg")) {
                oldImageRequested.countDown();
            }
            return Optional.empty();
        };
        ProductLookupService service = service(source(() -> {
            if (fetches.incrementAndGet() == 1) {
                oldWorker.set(Thread.currentThread());
                try {
                    oldRelease.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return Optional.of(new ShopProduct("old", 1L, "건웍스", "https://shop.test/old.jpg", URL));
            }
            return Optional.of(new ShopProduct("new", 2L, "건웍스", "https://shop.test/new.jpg", URL));
        }), Duration.ofMillis(30), Duration.ofMillis(150));

        assertThat(service.lookup(URL)).isEqualTo(ProductLookupResult.MANUAL);

        // 포기 시간이 지나면 새 조회가 돌아 "new" 를 캐시에 넣는다
        ProductLookupResult fresh = pollUntil(service, r -> r.found());
        assertThat(fresh.name()).isEqualTo("new");

        // 포기한 조회가 이제 끝난다
        oldRelease.countDown();
        awaitLatch(oldImageRequested);
        Thread old = oldWorker.get();
        assertThat(old).isNotNull();
        assertThat(old.join(Duration.ofSeconds(2))).isTrue();
        assertThat(old.isAlive()).isFalse();

        assertThat(service.lookup(URL).name()).isEqualTo("new");
        assertThat(calls()).isEqualTo(2);
    }

    private static void awaitLatch(CountDownLatch latch) {
        try {
            assertThat(latch.await(2, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void assertImageless(ShopProduct product) {
        ProductLookupService service = service(source(() -> Optional.of(product)), LONG_WAIT, LONG_GIVE_UP);

        ProductLookupResult result = service.lookup(URL);

        assertThat(result.found()).isTrue();
        assertThat(result.name()).isEqualTo("상품");
        assertThat(result.imageKey()).isNull();
        assertThat(result.imageUrl()).isNull();
    }

    private ProductLookupService service(ProductSourcePort source, Duration wait, Duration giveUp) {
        return new ProductLookupService(source, shopImages, storeImage, imageUrl, clock, wait, giveUp);
    }

    private ProductSourcePort source(Supplier<Optional<ShopProduct>> answer) {
        return url -> {
            sourceCalls.computeIfAbsent(url, k -> new AtomicInteger()).incrementAndGet();
            fetchedUrls.put(url, url);
            return answer.get();
        };
    }

    private int calls() {
        AtomicInteger count = sourceCalls.get(URL);
        return count == null ? 0 : count.get();
    }

    private ProductLookupResult pollUntil(ProductLookupService service,
            Predicate<ProductLookupResult> done) {
        long deadline = System.nanoTime() + Duration.ofSeconds(2).toNanos();
        ProductLookupResult result = service.lookup(URL);
        while (!done.test(result) && System.nanoTime() < deadline) {
            sleep(20);
            result = service.lookup(URL);
        }
        return result;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static final class MutableClock extends Clock {

        private volatile Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void set(Instant now) {
            this.now = now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
