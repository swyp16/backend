package kr.moadream.product.application.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import kr.moadream.common.Policy;
import kr.moadream.image.application.port.inbound.GetImageUrlQuery;
import kr.moadream.image.application.port.inbound.StoreImageUseCase;
import kr.moadream.product.application.port.inbound.LookupProductUseCase;
import kr.moadream.product.application.port.inbound.ProductLookupResult;
import kr.moadream.product.application.port.outbound.ProductSourcePort;
import kr.moadream.product.application.port.outbound.ShopImagePort;
import kr.moadream.product.domain.ShopProduct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 기다리는 시간({@code app.item-lookup.wait}, 기본 {@link Policy#PRODUCT_LOOKUP_WAIT_SECONDS}초)을 넘기면 직접 입력으로
 * 넘기고, 조회는 뒤에서 끝까지 돌려 결과를 링크별로 하루 동안 캐시한다. 같은 링크의 조회가 이미 돌고 있으면 그 결과를 같이 기다린다.
 * 조회가 {@code app.item-lookup.give-up}(2분)이 지나도 끝나지 않으면 버리고, 그 링크는 다음 요청에서 다시 조회한다.
 * 버린 조회의 결과는 캐시에 넣지 않는다.
 * 대표 이미지는 이미지 저장소에 복사한다.
 */
@Service
class ProductLookupService implements LookupProductUseCase {

    private static final Logger log = LoggerFactory.getLogger(ProductLookupService.class);
    private static final String IMAGE_FOLDER = "products";
    private static final Duration CACHE_TTL = Duration.ofDays(1);
    // ponytail: 인스턴스별 메모리 캐시다. 하루 조회 링크가 이 수를 넘으면 비운다. 여러 인스턴스로 늘리면 공용 캐시로 바꾼다
    private static final int CACHE_MAX = 10_000;

    private final ProductSourcePort source;
    private final ShopImagePort shopImages;
    private final StoreImageUseCase storeImage;
    private final GetImageUrlQuery imageUrl;
    private final Clock clock;
    private final Duration wait;
    private final Duration giveUp;
    private final ConcurrentHashMap<String, Cached> cache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CompletableFuture<Optional<Found>>> running = new ConcurrentHashMap<>();

    ProductLookupService(ProductSourcePort source, ShopImagePort shopImages, StoreImageUseCase storeImage,
            GetImageUrlQuery imageUrl, Clock clock,
            @Value("${app.item-lookup.wait:" + Policy.PRODUCT_LOOKUP_WAIT_SECONDS + "s}") Duration wait,
            @Value("${app.item-lookup.give-up:2m}") Duration giveUp) {
        this.source = source;
        this.shopImages = shopImages;
        this.storeImage = storeImage;
        this.imageUrl = imageUrl;
        this.clock = clock;
        this.wait = wait;
        this.giveUp = giveUp;
    }

    @Override
    public ProductLookupResult lookup(String rawUrl) {
        String url = rawUrl.strip();
        Optional<Found> cached = cached(url);
        if (cached.isPresent()) {
            return result(cached.get());
        }
        CompletableFuture<Optional<Found>> mine = new CompletableFuture<>();
        CompletableFuture<Optional<Found>> current = running.putIfAbsent(url, mine);
        if (current == null) {
            // 캐시를 본 뒤 앞 조회가 끝났을 수 있다. 앞 조회는 캐시에 넣은 다음 running 에서 빠진다
            cached = cached(url);
            if (cached.isPresent()) {
                // 그 사이 이 조회에 합류한 요청이 있을 수 있으니 캐시 값으로 끝내 준다
                mine.complete(cached);
                running.remove(url, mine);
                return result(cached.get());
            }
            current = mine;
            mine.whenComplete((r, e) -> running.remove(url, mine));
            CompletableFuture.delayedExecutor(giveUp.toMillis(), TimeUnit.MILLISECONDS).execute(() -> abandon(mine));
            Thread.ofVirtual().name("product-lookup").start(() -> fetch(url, mine));
        }
        try {
            return current.get(wait.toMillis(), TimeUnit.MILLISECONDS).map(this::result)
                    .orElse(ProductLookupResult.MANUAL);
        } catch (TimeoutException e) {
            log.info("상품 조회가 {}초를 넘어 직접 입력으로 넘긴다: {}", wait.toSeconds(), url);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
            log.warn("상품 조회 실패: {}", url, e.getCause());
        }
        return ProductLookupResult.MANUAL;
    }

    private void fetch(String url, CompletableFuture<Optional<Found>> result) {
        Optional<Found> found;
        try {
            found = source.fetch(url).map(p -> new Found(p, copyImage(p.imageUrl())));
        } catch (RuntimeException e) {
            synchronized (result) {
                result.completeExceptionally(e);
            }
            return;
        }
        // 포기된 조회는 캐시에 쓰지 않는다. 캐시에 넣은 다음 완료해야 lookup 의 캐시 재확인이 맞는다
        synchronized (result) {
            if (!result.isDone()) {
                found.ifPresent(f -> remember(url, f));
                result.complete(found);
            }
        }
    }

    private void abandon(CompletableFuture<Optional<Found>> result) {
        synchronized (result) {
            result.completeExceptionally(new TimeoutException("상품 조회가 " + giveUp.toSeconds() + "초를 넘어 포기한다"));
        }
    }

    /** 실패하면 이미지 없이 불러온다. */
    private String copyImage(String sourceUrl) {
        if (sourceUrl == null) {
            return null;
        }
        try {
            return shopImages.download(sourceUrl, StoreImageUseCase.MAX_BYTES)
                    .map(image -> storeImage.store(IMAGE_FOLDER, image.contentType(), image.content()))
                    .orElse(null);
        } catch (RuntimeException e) {
            log.warn("상품 이미지를 저장하지 못했다: {} ({})", sourceUrl, e.toString());
            return null;
        }
    }

    private Optional<Found> cached(String url) {
        Cached c = cache.get(url);
        return c != null && Instant.now(clock).isBefore(c.expiresAt()) ? Optional.of(c.found()) : Optional.empty();
    }

    private void remember(String url, Found found) {
        Instant now = Instant.now(clock);
        if (cache.size() >= CACHE_MAX) {
            cache.values().removeIf(c -> !now.isBefore(c.expiresAt()));
            if (cache.size() >= CACHE_MAX) {
                cache.clear();
            }
        }
        cache.put(url, new Cached(found, now.plus(CACHE_TTL)));
    }

    private ProductLookupResult result(Found f) {
        ShopProduct p = f.product();
        return new ProductLookupResult(true, p.name(), p.price(), p.storeName(), f.imageKey(),
                f.imageKey() == null ? null : imageUrl.url(f.imageKey()), p.url());
    }

    private record Found(ShopProduct product, String imageKey) {
    }

    private record Cached(Found found, Instant expiresAt) {
    }
}
