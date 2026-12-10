package kr.moadream.wish.adapter.outbound.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import kr.moadream.wish.application.port.outbound.WishItemPort;
import kr.moadream.wish.domain.WishItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.convention.TestBean;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class WishItemPersistenceAdapterTest {

    private static final MutableClock CLOCK = new MutableClock();
    private static final Instant T0 = Instant.parse("2026-12-03T00:00:00Z");

    @TestBean
    Clock clock;

    @Autowired
    WishItemPort port;

    @Autowired
    JoinMemberUseCase joinMember;

    @Autowired
    JdbcTemplate jdbc;

    String yuna;
    String minho;

    static Clock clock() {
        return CLOCK;
    }

    @BeforeEach
    void setUp() {
        CLOCK.now = T0;
        jdbc.update("TRUNCATE TABLE members CASCADE");
        yuna = joinMember.join("KAKAO", "wish-1", null, "유나", T0);
        minho = joinMember.join("NAVER", "wish-2", null, "민호", T0);
    }

    @Test
    void 저장하면_ID와_담은_시각이_채워진다() {
        WishItem saved = port.save(WishItem.add(yuna, " 무선 헤드폰 ", 389_000L, "사운드랩",
                "https://smartstore.naver.com/s/products/1", "products/a.jpg"));

        assertThat(saved.id()).matches("[0-9A-Za-z]{12}");
        assertThat(saved.createdAt()).isEqualTo(T0);
        assertThat(port.findById(saved.id())).contains(saved);
        assertThat(saved.name()).isEqualTo("무선 헤드폰");
    }

    @Test
    void 목록은_최근에_담은_것부터이고_다른_회원_상품은_빠진다() {
        WishItem first = port.save(WishItem.add(yuna, "첫째", 1_000L, null, null, null));
        CLOCK.now = T0.plusSeconds(1);
        WishItem second = port.save(WishItem.add(yuna, "둘째", 2_000L, null, null, null));
        port.save(WishItem.add(minho, "남의 것", 3_000L, null, null, null));

        assertThat(port.findPageByMemberId(yuna, new PageQuery(0, 20))).extracting(WishItem::id)
                .containsExactly(second.id(), first.id());
        assertThat(port.countByMemberId(yuna)).isEqualTo(2);
    }

    @Test
    void 목록은_한_페이지만_읽고_시각이_같으면_ID_역순이다() {
        for (int i = 0; i < 5; i++) {
            port.save(WishItem.add(yuna, "상품" + i, 1_000L, null, null, null));
        }
        List<String> expected = jdbc.queryForList(
                "SELECT id FROM wish_items WHERE member_id = ? ORDER BY id DESC", String.class, yuna);

        assertThat(port.findPageByMemberId(yuna, new PageQuery(0, 2))).extracting(WishItem::id)
                .containsExactlyElementsOf(expected.subList(0, 2));
        assertThat(port.findPageByMemberId(yuna, new PageQuery(1, 2))).extracting(WishItem::id)
                .containsExactlyElementsOf(expected.subList(2, 4));
        assertThat(port.findPageByMemberId(yuna, new PageQuery(2, 2))).extracting(WishItem::id)
                .containsExactlyElementsOf(expected.subList(4, 5));
        assertThat(port.findPageByMemberId(yuna, new PageQuery(3, 2))).isEmpty();
        assertThat(port.findPageByMemberId(yuna, new PageQuery(0, 2)).getFirst())
                .isEqualTo(port.findById(expected.getFirst()).orElseThrow());
    }

    @Test
    void 고쳐도_ID와_담은_시각은_그대로다() {
        WishItem saved = port.save(
                WishItem.add(yuna, "처음", 1_000L, "매장", "https://a.example/1", "products/a.jpg"));
        CLOCK.now = T0.plusSeconds(60);

        WishItem changed = port.save(saved.change("다음", 2_000L, null, null));

        assertThat(changed.id()).isEqualTo(saved.id());
        assertThat(changed.createdAt()).isEqualTo(T0);
        assertThat(port.findById(saved.id())).contains(
                new WishItem(saved.id(), yuna, "다음", 2_000L, "매장", null, null, T0));
        assertThat(jdbc.queryForObject("SELECT updated_at FROM wish_items WHERE id = ?", OffsetDateTime.class,
                saved.id()).toInstant()).isEqualTo(T0.plusSeconds(60));
    }

    @Test
    void 없는_ID를_고치면_예외다() {
        WishItem ghost = new WishItem("NoSuchItem12", yuna, "없음", 1_000L, null, null, null, T0);

        assertThatThrownBy(() -> port.save(ghost)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void 지우면_찾을_수_없다() {
        WishItem saved = port.save(WishItem.add(yuna, "지울 것", 1_000L, null, null, null));

        port.deleteById(saved.id());

        assertThat(port.findById(saved.id())).isEmpty();
        assertThat(port.countByMemberId(yuna)).isZero();
    }

    static final class MutableClock extends Clock {

        Instant now;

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
