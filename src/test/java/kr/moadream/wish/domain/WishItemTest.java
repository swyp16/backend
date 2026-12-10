package kr.moadream.wish.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WishItemTest {

    private static WishItem withName(String name) {
        return WishItem.add("member000001", name, 1_000L, null, null, null);
    }

    private static WishItem withPrice(long price) {
        return WishItem.add("member000001", "상품", price, null, null, null);
    }

    private static WishItem withStoreName(String storeName) {
        return WishItem.add("member000001", "상품", 1_000L, storeName, null, null);
    }

    private static WishItem withUrl(String url) {
        return WishItem.add("member000001", "상품", 1_000L, null, url, null);
    }

    @Test
    void 앞뒤_공백을_뺀다() {
        WishItem item = WishItem.add("member000001", "  상품  ", 1_000L, " 매장 ", " https://shop.test/1 ",
                " products/a.jpg ");

        assertThat(item.name()).isEqualTo("상품");
        assertThat(item.storeName()).isEqualTo("매장");
        assertThat(item.url()).isEqualTo("https://shop.test/1");
        assertThat(item.imageKey()).isEqualTo("products/a.jpg");
    }

    @Test
    void 상품명은_1자에서_100자다() {
        assertThat(withName("가".repeat(100)).name()).hasSize(100);
        assertThatThrownBy(() -> withName("가".repeat(101))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> withName("  ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> withName(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 가격은_1원에서_10억원이다() {
        assertThat(withPrice(1L).price()).isEqualTo(1L);
        assertThat(withPrice(1_000_000_000L).price()).isEqualTo(1_000_000_000L);
        assertThatThrownBy(() -> withPrice(0L)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> withPrice(1_000_000_001L)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 매장_이름은_50자까지다() {
        assertThat(withStoreName("가".repeat(50)).storeName()).hasSize(50);
        assertThatThrownBy(() -> withStoreName("가".repeat(51))).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://shop.test/1", "https://shop.test/1", "HTTPS://shop.test/1", "https://쇼핑.한국/상품",
        "https://shop.test:8443/p?id=1&q=@a#review", "https://shop.test?x=1", "http://[::1]:8080/a"})
    void 링크는_http와_https를_받는다(String url) {
        assertThatCode(() -> withUrl(url)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ftp://shop.test/1", "javascript:alert(1)", "shop.test/1", "https://", "https:///x",
        "https://?q", "http://#x", "https://shop .test/1", "https://naver.com@evil.example/x", "http://@",
        "http://:80", "https://user:pw@shop.test/1", "https://evil.example\\naver.com", "https://shop.test/a\\b",
        "https://shop.test/\u202Egpj", "https://shop\u200E.test/1", "https://shop.test/\u2066a", "https://shop.test/\u061C"})
    void http가_아니거나_호스트가_없는_링크는_거절한다(String url) {
        assertThatThrownBy(() -> withUrl(url)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 링크는_2048자까지다() {
        String prefix = "https://shop.test/";
        assertThat(withUrl(prefix + "a".repeat(2048 - prefix.length())).url()).hasSize(2048);
        assertThatThrownBy(() -> withUrl(prefix + "a".repeat(2049 - prefix.length())))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 비어_있는_선택값은_null이다() {
        WishItem item = WishItem.add("member000001", "상품", 1_000L, " ", "", "  ");

        assertThat(item.storeName()).isNull();
        assertThat(item.url()).isNull();
        assertThat(item.imageKey()).isNull();
    }

    @Test
    void 회원_ID가_없으면_거절한다() {
        assertThatThrownBy(() -> WishItem.add(" ", "상품", 1_000L, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 바꿔도_ID_회원_매장_이름_담은_시각은_그대로다() {
        Instant createdAt = Instant.parse("2026-12-01T00:00:00Z");
        WishItem item = new WishItem("item00000001", "member000001", "상품", 1_000L, "매장", null, null, createdAt);

        WishItem changed = item.change("새 상품", 2_000L, "https://shop.test/2", "products/b.jpg");

        assertThat(changed).isEqualTo(new WishItem("item00000001", "member000001", "새 상품", 2_000L, "매장",
                "https://shop.test/2", "products/b.jpg", createdAt));
    }

    @Test
    void 담은_회원인지_확인한다() {
        WishItem item = withName("상품");

        assertThat(item.isOwnedBy("member000001")).isTrue();
        assertThat(item.isOwnedBy("member000002")).isFalse();
    }
}
