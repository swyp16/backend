package kr.moadream.wish.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import kr.moadream.common.NotFoundException;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.member.application.port.inbound.MemberNotFoundException;
import kr.moadream.wish.application.port.inbound.WishItemCommand;
import kr.moadream.wish.application.port.inbound.WishItemView;
import kr.moadream.wish.application.port.outbound.WishItemPort;
import kr.moadream.wish.domain.WishItem;
import org.junit.jupiter.api.Test;

class WishlistServiceTest {

    private static final String ME = "member000001";
    private static final String OTHER = "member000002";
    private static final Instant CREATED_AT = Instant.parse("2026-12-01T00:00:00Z");

    private final FakeWishItems wishItems = new FakeWishItems();
    private final List<String> locked = new ArrayList<>();
    private final Set<String> withdrawn = new HashSet<>();
    private final WishlistService service = new WishlistService(wishItems, key -> "https://img.test/" + key,
            memberId -> {
                locked.add(memberId);
                return !withdrawn.contains(memberId);
            });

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

        PageResponse<WishItemView> page = service.list(ME, new PageQuery(0, 1));

        assertThat(page.items()).extracting(WishItemView::id).containsExactly(second);
        assertThat(page.items().getFirst().imageUrl()).isEqualTo("https://img.test/products/b.jpg");
        assertThat(page.totalCount()).isEqualTo(2);
        assertThat(page.hasNext()).isTrue();
        assertThat(service.list(ME, new PageQuery(1, 1)).items()).extracting(WishItemView::id).containsExactly(first);
    }

    @Test
    void 고치면_내용만_바뀌고_매장_이름은_그대로다() {
        String id = service.add(ME, new WishItemCommand("상품", 1_000L, "매장", null, "products/a.jpg")).id();

        WishItemView view = service.change(ME, id,
                new WishItemCommand("새 상품", 2_000L, "다른 매장", "https://shop.test/2", null));

        assertThat(view).isEqualTo(new WishItemView(id, "새 상품", 2_000L, "매장", "https://shop.test/2", null, null,
                CREATED_AT));
        assertThat(wishItems.rows.get(id).name()).isEqualTo("새 상품");
    }

    @Test
    void 형식이_틀린_이미지_key는_저장하지_않는다() {
        String id = service.add(ME, new WishItemCommand("상품", 1_000L, null, null, null)).id();

        assertThatThrownBy(() -> service.add(ME, new WishItemCommand("상품", 1_000L, null, null, "../a.jpg")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.change(ME, id, new WishItemCommand("상품", 1_000L, null, null, "A.JPG")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(wishItems.rows).hasSize(1);
        assertThat(wishItems.rows.get(id).imageKey()).isNull();
    }

    @Test
    void 지우면_목록에서_빠진다() {
        String id = service.add(ME, new WishItemCommand("상품", 1_000L, null, null, null)).id();

        service.remove(ME, id);

        assertThat(service.list(ME, new PageQuery(0, 20)).items()).isEmpty();
    }

    @Test
    void 다른_회원의_상품은_고치거나_지울_수_없다() {
        String id = service.add(OTHER, new WishItemCommand("남의 것", 1_000L, null, null, null)).id();
        WishItemCommand command = new WishItemCommand("바꿈", 2_000L, null, null, null);

        assertThatThrownBy(() -> service.change(ME, id, command)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.remove(ME, id)).isInstanceOf(NotFoundException.class);
        assertThat(wishItems.rows.get(id).name()).isEqualTo("남의 것");
    }

    @Test
    void 없는_상품은_404다() {
        WishItemCommand command = new WishItemCommand("상품", 1_000L, null, null, null);

        assertThatThrownBy(() -> service.change(ME, "missing00001", command))
                .isInstanceOf(NotFoundException.class)
                .satisfies(e -> assertThat(((NotFoundException) e).getStatusCode().value()).isEqualTo(404));
        assertThatThrownBy(() -> service.remove(ME, "missing00001")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void 담기_수정_삭제는_회원을_잠그고_한다() {
        String id = service.add(ME, new WishItemCommand("상품", 1_000L, null, null, null)).id();
        service.change(ME, id, new WishItemCommand("바꿈", 2_000L, null, null, null));
        service.remove(ME, id);

        assertThat(locked).containsExactly(ME, ME, ME);
    }

    @Test
    void 탈퇴한_회원은_담거나_고치거나_지울_수_없다() {
        String id = service.add(ME, new WishItemCommand("상품", 1_000L, null, null, null)).id();
        withdrawn.add(ME);
        WishItemCommand command = new WishItemCommand("바꿈", 2_000L, null, null, null);

        assertThatThrownBy(() -> service.add(ME, command))
                .isInstanceOfSatisfying(MemberNotFoundException.class, e -> {
                    assertThat(e.getStatusCode().value()).isEqualTo(404);
                    assertThat(e.getBody().getProperties()).containsEntry("code", "MEMBER_NOT_FOUND");
                });
        assertThatThrownBy(() -> service.change(ME, id, command)).isInstanceOf(MemberNotFoundException.class);
        assertThatThrownBy(() -> service.remove(ME, id)).isInstanceOf(MemberNotFoundException.class);
        assertThat(wishItems.rows).containsOnlyKeys(id);
        assertThat(wishItems.rows.get(id).name()).isEqualTo("상품");
    }

    /** 저장 순서의 역순으로 목록을 준다. */
    private static final class FakeWishItems implements WishItemPort {

        private final Map<String, WishItem> rows = new LinkedHashMap<>();

        @Override
        public List<WishItem> findPageByMemberId(String memberId, PageQuery query) {
            return mine(memberId).stream().skip(query.offset()).limit(query.size()).toList();
        }

        @Override
        public long countByMemberId(String memberId) {
            return mine(memberId).size();
        }

        private List<WishItem> mine(String memberId) {
            return new ArrayList<>(rows.values().stream().filter(i -> i.isOwnedBy(memberId)).toList()).reversed();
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

        @Override
        public void deleteAllOfMember(String memberId) {
            rows.values().removeIf(item -> item.isOwnedBy(memberId));
        }
    }
}
