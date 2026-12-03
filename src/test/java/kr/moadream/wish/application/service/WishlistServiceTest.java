package kr.moadream.wish.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import kr.moadream.wish.application.port.in.WishItemCommand;
import kr.moadream.wish.application.port.in.WishItemNotFoundException;
import kr.moadream.wish.application.port.in.WishItemView;
import kr.moadream.wish.application.port.out.WishItemPort;
import kr.moadream.wish.domain.WishItem;
import org.junit.jupiter.api.Test;

class WishlistServiceTest {

    private static final String ME = "member000001";
    private static final String OTHER = "member000002";
    private static final Instant CREATED_AT = Instant.parse("2026-12-01T00:00:00Z");

    private final FakeWishItems wishItems = new FakeWishItems();
    private final WishlistService service = new WishlistService(wishItems, key -> "https://img.test/" + key);

    @Test
    void 담으면_ID와_담은_시각과_이미지_주소를_준다() {
        WishItemView view = service.add(ME,
                new WishItemCommand(" 상품 ", 38_000L, "매장", "https://shop.test/1", "products/a.jpg"));

        assertThat(view).isEqualTo(new WishItemView("item00000001", "상품", 38_000L, "매장", "https://shop.test/1",
                "products/a.jpg", "https://img.test/products/a.jpg", CREATED_AT));
        assertThat(wishItems.rows.get("item00000001").memberId()).isEqualTo(ME);
    }

    @Test
    void 사진이_없으면_이미지_주소도_없다() {
        WishItemView view = service.add(ME, new WishItemCommand("상품", 1_000L, null, null, null));

        assertThat(view.imageKey()).isNull();
        assertThat(view.imageUrl()).isNull();
    }

    @Test
    void 목록은_포트가_준_순서대로_준다() {
        String first = service.add(ME, new WishItemCommand("먼저", 1_000L, null, null, null)).id();
        String second = service.add(ME, new WishItemCommand("나중", 2_000L, null, null, "products/b.jpg")).id();
        service.add(OTHER, new WishItemCommand("남의 것", 3_000L, null, null, null));

        List<WishItemView> list = service.list(ME);

        assertThat(list).extracting(WishItemView::id).containsExactly(second, first);
        assertThat(list.get(0).imageUrl()).isEqualTo("https://img.test/products/b.jpg");
    }

    @Test
    void 고치면_내용만_바뀐다() {
        String id = service.add(ME, new WishItemCommand("상품", 1_000L, "매장", null, "products/a.jpg")).id();

        WishItemView view = service.change(ME, id,
                new WishItemCommand("새 상품", 2_000L, null, "https://shop.test/2", null));

        assertThat(view).isEqualTo(new WishItemView(id, "새 상품", 2_000L, null, "https://shop.test/2", null, null,
                CREATED_AT));
        assertThat(wishItems.rows.get(id).name()).isEqualTo("새 상품");
    }

    @Test
    void 지우면_목록에서_빠진다() {
        String id = service.add(ME, new WishItemCommand("상품", 1_000L, null, null, null)).id();

        service.remove(ME, id);

        assertThat(service.list(ME)).isEmpty();
    }

    @Test
    void 다른_회원의_상품은_고치거나_지울_수_없다() {
        String id = service.add(OTHER, new WishItemCommand("남의 것", 1_000L, null, null, null)).id();
        WishItemCommand command = new WishItemCommand("바꿈", 2_000L, null, null, null);

        assertThatThrownBy(() -> service.change(ME, id, command)).isInstanceOf(WishItemNotFoundException.class);
        assertThatThrownBy(() -> service.remove(ME, id)).isInstanceOf(WishItemNotFoundException.class);
        assertThat(wishItems.rows.get(id).name()).isEqualTo("남의 것");
    }

    @Test
    void 없는_상품은_404다() {
        WishItemCommand command = new WishItemCommand("상품", 1_000L, null, null, null);

        assertThatThrownBy(() -> service.change(ME, "missing00001", command))
                .isInstanceOf(WishItemNotFoundException.class)
                .satisfies(e -> assertThat(((WishItemNotFoundException) e).getStatusCode().value()).isEqualTo(404));
        assertThatThrownBy(() -> service.remove(ME, "missing00001")).isInstanceOf(WishItemNotFoundException.class);
    }

    /** 저장 순서의 역순으로 목록을 준다. */
    private static final class FakeWishItems implements WishItemPort {

        private final Map<String, WishItem> rows = new LinkedHashMap<>();

        @Override
        public List<WishItem> findAllByMemberId(String memberId) {
            List<WishItem> mine = new ArrayList<>(rows.values().stream().filter(i -> i.isOwnedBy(memberId)).toList());
            return mine.reversed();
        }

        @Override
        public Optional<WishItem> findById(String id) {
            return Optional.ofNullable(rows.get(id));
        }

        @Override
        public WishItem save(WishItem item) {
            WishItem saved = item.id() != null ? item
                    : new WishItem("item%08d".formatted(rows.size() + 1), item.memberId(), item.name(), item.price(),
                            item.storeName(), item.url(), item.imageKey(), CREATED_AT);
            rows.put(saved.id(), saved);
            return saved;
        }

        @Override
        public void deleteById(String id) {
            rows.remove(id);
        }
    }
}
