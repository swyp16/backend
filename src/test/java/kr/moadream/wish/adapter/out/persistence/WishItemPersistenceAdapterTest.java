package kr.moadream.wish.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.member.application.port.in.JoinMemberUseCase;
import kr.moadream.wish.application.port.out.WishItemPort;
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
        jdbc.update("DELETE FROM wish_items");
        yuna = joinMember.join("KAKAO", "wish-1", null, "유나");
        minho = joinMember.join("NAVER", "wish-2", null, "민호");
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

        assertThat(port.findAllByMemberId(yuna)).extracting(WishItem::id).containsExactly(second.id(), first.id());
    }

    @Test
    void 고쳐도_ID와_담은_시각은_그대로다() {
        WishItem saved = port.save(
                WishItem.add(yuna, "처음", 1_000L, "매장", "https://a.example/1", "products/a.jpg"));
        CLOCK.now = T0.plusSeconds(60);

        WishItem changed = port.save(saved.change("다음", 2_000L, null, null, null));

        assertThat(changed.id()).isEqualTo(saved.id());
        assertThat(changed.createdAt()).isEqualTo(T0);
        assertThat(port.findById(saved.id())).contains(
                new WishItem(saved.id(), yuna, "다음", 2_000L, null, null, null, T0));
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
        assertThat(port.findAllByMemberId(yuna)).isEmpty();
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
