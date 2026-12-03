package kr.moadream.wish;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willAnswer;

import java.util.Map;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.member.application.port.in.JoinMemberUseCase;
import kr.moadream.wish.application.port.in.WishItemCommand;
import kr.moadream.wish.application.port.in.WishItemNotFoundException;
import kr.moadream.wish.application.port.in.WishItemView;
import kr.moadream.wish.application.port.in.WishlistUseCase;
import kr.moadream.wish.application.port.out.WishItemPort;
import kr.moadream.wish.domain.WishItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * 서비스부터 DB 까지 거쳐 담기·수정·삭제가 실제로 반영되는지 본다.
 * 읽은 뒤 다른 요청이 행을 지운 경우는 같은 트랜잭션에서 행을 먼저 지워 만든다.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class WishlistFlowTest {

    @Autowired
    WishlistUseCase wishlist;

    @Autowired
    JoinMemberUseCase joinMember;

    @Autowired
    JdbcTemplate jdbc;

    @MockitoSpyBean
    WishItemPort wishItems;

    String member;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM wish_items");
        member = joinMember.join("KAKAO", "wish-flow", null, "유나");
    }

    @Test
    void 담고_고치고_지우면_DB에_반영된다() {
        WishItemView added = wishlist.add(member, new WishItemCommand("헤드폰", 389_000L, "사운드랩",
                "https://shop.test/1", "products/a.jpg"));
        assertThat(row(added.id())).containsEntry("name", "헤드폰").containsEntry("price", 389_000L)
                .containsEntry("member_id", member);

        wishlist.change(member, added.id(), new WishItemCommand("머플러", 89_000L, null, null, null));
        assertThat(row(added.id())).containsEntry("name", "머플러").containsEntry("price", 89_000L)
                .containsEntry("store_name", null).containsEntry("image_key", null);

        wishlist.remove(member, added.id());
        assertThat(count(added.id())).isZero();
    }

    @Test
    void 지우는_사이에_행이_없어지면_404다() {
        String id = wishlist.add(member, new WishItemCommand("헤드폰", 1_000L, null, null, null)).id();
        willAnswer(invocation -> {
            deleteRow(invocation.getArgument(0));
            return invocation.callRealMethod();
        }).given(wishItems).deleteById(any());

        assertThatThrownBy(() -> wishlist.remove(member, id)).isInstanceOf(WishItemNotFoundException.class);
    }

    @Test
    void 고치는_사이에_행이_없어지면_404다() {
        String id = wishlist.add(member, new WishItemCommand("헤드폰", 1_000L, null, null, null)).id();
        willAnswer(invocation -> {
            WishItem item = invocation.getArgument(0);
            deleteRow(item.id());
            return invocation.callRealMethod();
        }).given(wishItems).save(any());

        assertThatThrownBy(() -> wishlist.change(member, id, new WishItemCommand("머플러", 2_000L, null, null, null)))
                .isInstanceOf(WishItemNotFoundException.class);
    }

    private void deleteRow(String id) {
        jdbc.update("DELETE FROM wish_items WHERE id = ?", id);
    }

    private Map<String, Object> row(String id) {
        return jdbc.queryForMap("SELECT member_id, name, price, store_name, image_key FROM wish_items WHERE id = ?", id);
    }

    private int count(String id) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM wish_items WHERE id = ?", Integer.class, id);
    }
}
