package kr.moadream.wish;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willAnswer;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.common.NotFoundException;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import kr.moadream.member.application.port.inbound.WithdrawMemberUseCase;
import kr.moadream.wish.application.port.inbound.WishItemCommand;
import kr.moadream.wish.application.port.inbound.WishItemView;
import kr.moadream.wish.application.port.inbound.WishlistUseCase;
import kr.moadream.wish.application.port.outbound.WishItemPort;
import kr.moadream.wish.domain.WishItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * 서비스부터 DB 까지 거쳐 담기·수정·삭제가 실제로 반영되는지 본다.
 * 읽은 뒤 다른 요청이 행을 지운 경우는 같은 트랜잭션에서 행을 먼저 지워 만든다.
 */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@Import(TestcontainersConfiguration.class)
class WishlistFlowTest {

    static final Instant AGREED_AT = Instant.parse("2026-12-01T00:00:00Z");

    @Autowired
    MockMvcTester mvc;

    @Autowired
    WishlistUseCase wishlist;

    @Autowired
    JoinMemberUseCase joinMember;

    @Autowired
    WithdrawMemberUseCase withdrawMember;

    @Autowired
    JdbcTemplate jdbc;

    @MockitoSpyBean
    WishItemPort wishItems;

    String member;

    @BeforeEach
    void setUp() {
        jdbc.update("TRUNCATE TABLE members CASCADE");
        member = joinMember.join("KAKAO", "wish-flow", null, "유나", AGREED_AT);
    }

    @Test
    void 담고_고치고_지우면_DB에_반영된다() {
        WishItemView added = wishlist.add(member, new WishItemCommand("헤드폰", 389_000L, "사운드랩",
                "https://shop.test/1", "products/a.jpg"));
        assertThat(row(added.id())).containsEntry("name", "헤드폰").containsEntry("price", 389_000L)
                .containsEntry("member_id", member);

        wishlist.change(member, added.id(), new WishItemCommand("머플러", 89_000L, null, null, null));
        assertThat(row(added.id())).containsEntry("name", "머플러").containsEntry("price", 89_000L)
                .containsEntry("store_name", "사운드랩").containsEntry("image_key", null);

        wishlist.remove(member, added.id());
        assertThat(count(added.id())).isZero();
    }

    @Test
    void 화면_값만_보내_고쳐도_매장_이름이_남는다() {
        String id = wishlist.add(member, new WishItemCommand("헤드폰", 1_000L, "사운드랩", null, null)).id();
        login(member);

        assertThat(mvc.put().uri("/v1/wish/items/" + id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"새 헤드폰\",\"price\":2000,\"url\":\"https://shop.test/1\"}"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.storeName").isEqualTo("사운드랩");
        assertThat(row(id)).containsEntry("name", "새 헤드폰").containsEntry("store_name", "사운드랩");
    }

    @Test
    void 탈퇴한_회원은_담거나_고칠_수_없다() {
        String id = wishlist.add(member, new WishItemCommand("헤드폰", 1_000L, null, null, null)).id();
        withdrawMember.withdraw(member);
        login(member);

        assertThat(mvc.post().uri("/v1/wish/items").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"머플러\",\"price\":2000}"))
                .hasStatus(404)
                .bodyJson().extractingPath("$.code").isEqualTo("MEMBER_NOT_FOUND");
        assertThat(mvc.put().uri("/v1/wish/items/" + id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"바꿈\",\"price\":2000}"))
                .hasStatus(404)
                .bodyJson().extractingPath("$.code").isEqualTo("MEMBER_NOT_FOUND");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM wish_items", Integer.class)).isEqualTo(1);
        assertThat(row(id)).containsEntry("name", "헤드폰").containsEntry("price", 1_000L);
    }

    @Test
    void 남의_상품과_없는_상품은_같은_응답이다() throws Exception {
        String others = wishlist.add(joinMember.join("KAKAO", "wish-flow-other", null, "민호", AGREED_AT),
                new WishItemCommand("남의 것", 1_000L, null, null, null)).id();
        login(member);
        String body = "{\"name\":\"바꿈\",\"price\":2000}";

        List<String> putOthers = response(mvc.put().uri("/v1/wish/items/" + others)
                .contentType(MediaType.APPLICATION_JSON).content(body).exchange());
        List<String> putMissing = response(mvc.put().uri("/v1/wish/items/Wish99999999")
                .contentType(MediaType.APPLICATION_JSON).content(body).exchange());
        List<String> deleteOthers = response(mvc.delete().uri("/v1/wish/items/" + others).exchange());
        List<String> deleteMissing = response(mvc.delete().uri("/v1/wish/items/Wish99999999").exchange());

        assertThat(putOthers).isEqualTo(putMissing);
        assertThat(deleteOthers).isEqualTo(deleteMissing).isEqualTo(putMissing);
        assertThat(putMissing.get(0)).isEqualTo("404");
        assertThat(putMissing.get(1)).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(JsonMapper.builder().build().readTree(putMissing.get(2)).get("code").asString())
                .isEqualTo("NOT_FOUND");
        assertThat(row(others)).containsEntry("name", "남의 것");
    }

    @Test
    void 지우는_사이에_행이_없어지면_404다() {
        String id = wishlist.add(member, new WishItemCommand("헤드폰", 1_000L, null, null, null)).id();
        willAnswer(invocation -> {
            deleteRow(invocation.getArgument(0));
            return invocation.callRealMethod();
        }).given(wishItems).deleteById(any());

        assertThatThrownBy(() -> wishlist.remove(member, id)).isInstanceOf(NotFoundException.class);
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
                .isInstanceOf(NotFoundException.class);
    }

    /** 상태, Content-Type, 본문. */
    private static List<String> response(MvcTestResult result) throws Exception {
        return List.of(String.valueOf(result.getResponse().getStatus()), result.getResponse().getContentType(),
                result.getResponse().getContentAsString());
    }

    private static void login(String memberId) {
        TestSecurityContextHolder.setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(memberId, null, List.of()));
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
