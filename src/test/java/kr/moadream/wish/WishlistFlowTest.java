package kr.moadream.wish;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willAnswer;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.common.NotFoundException;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import kr.moadream.member.application.port.inbound.MemberNotFoundException;
import kr.moadream.member.application.port.inbound.WithdrawMemberUseCase;
import kr.moadream.wish.application.port.inbound.WishItemCommand;
import kr.moadream.wish.application.port.inbound.WishItemView;
import kr.moadream.wish.application.port.inbound.WishlistUseCase;
import kr.moadream.wish.application.port.outbound.WishItemPort;
import kr.moadream.wish.domain.WishItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.stubbing.Answer;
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
import org.springframework.transaction.support.TransactionTemplate;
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

    @Autowired
    TransactionTemplate transaction;

    @MockitoSpyBean
    WishItemPort wishItems;

    String member;

    final CountDownLatch paused = new CountDownLatch(1);
    final CountDownLatch resume = new CountDownLatch(1);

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
    void 탈퇴한_회원은_담거나_고치거나_지울_수_없다() {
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
        assertThat(mvc.delete().uri("/v1/wish/items/" + id))
                .hasStatus(404)
                .bodyJson().extractingPath("$.code").isEqualTo("MEMBER_NOT_FOUND");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM wish_items", Integer.class)).isZero();
    }

    @Test
    void 탈퇴하면_그_회원의_상품만_모두_지운다() {
        String byAdmin = joinMember.join("KAKAO", "wish-flow-admin", null, "민수", AGREED_AT);
        String other = joinMember.join("KAKAO", "wish-flow-other", null, "민호", AGREED_AT);
        for (String owner : List.of(member, member, byAdmin, other)) {
            wishlist.add(owner, new WishItemCommand("헤드폰", 1_000L, null, null, null));
        }

        login(member);
        assertThat(mvc.delete().uri("/v1/members/me")).hasStatus(204);
        assertThat(mvc.post().uri("/v1/admin/members/" + byAdmin + "/withdraw")).hasStatus(204);

        assertThat(countOf(member)).isZero();
        assertThat(countOf(byAdmin)).isZero();
        assertThat(countOf(other)).isEqualTo(1);
    }

    @Test
    void 상품을_지우다_실패하면_탈퇴도_취소된다() {
        String id = wishlist.add(member, new WishItemCommand("헤드폰", 1_000L, null, null, null)).id();
        willAnswer(invocation -> {
            invocation.callRealMethod();
            throw new IllegalStateException("지운 뒤 실패");
        }).given(wishItems).deleteAllOfMember(any());

        assertThatThrownBy(() -> withdrawMember.withdraw(member)).isInstanceOf(IllegalStateException.class);

        assertThat(jdbc.queryForObject("SELECT withdrawn_at FROM members WHERE id = ?", Instant.class, member)).isNull();
        assertThat(row(id)).containsEntry("name", "헤드폰");
    }

    /** 상품마다 바인드 파라미터를 쓰면 PostgreSQL 한도(65,535개)를 넘어 탈퇴가 실패한다. */
    @Test
    void 상품이_아주_많아도_탈퇴하면_모두_지운다() {
        jdbc.update("INSERT INTO wish_items (id, member_id, name, price, created_at, updated_at) "
                + "SELECT lpad(g::text, 12, '0'), ?, '상품', 1000, now(), now() FROM generate_series(1, 70000) g", member);

        withdrawMember.withdraw(member);

        assertThat(countOf(member)).isZero();
    }

    @Test
    void 담는_중에_탈퇴하면_담기가_끝날_때까지_기다렸다가_모두_지운다() throws Exception {
        willAnswer(pauseThenCall()).given(wishItems).save(any());

        assertWithdrawalWaitsFor(() -> wishlist.add(member, new WishItemCommand("헤드폰", 1_000L, null, null, null)));
    }

    @Test
    void 고치는_중에_탈퇴하면_수정이_끝날_때까지_기다렸다가_모두_지운다() throws Exception {
        String id = wishlist.add(member, new WishItemCommand("헤드폰", 1_000L, null, null, null)).id();
        willAnswer(pauseThenCall()).given(wishItems).save(any());

        assertWithdrawalWaitsFor(() -> wishlist.change(member, id, new WishItemCommand("머플러", 2_000L, null, null, null)));
    }

    @Test
    void 지우는_중에_탈퇴하면_삭제가_끝날_때까지_기다렸다가_모두_지운다() throws Exception {
        String id = wishlist.add(member, new WishItemCommand("헤드폰", 1_000L, null, null, null)).id();
        wishlist.add(member, new WishItemCommand("머플러", 2_000L, null, null, null));
        willAnswer(pauseThenCall()).given(wishItems).deleteById(any());

        assertWithdrawalWaitsFor(() -> wishlist.remove(member, id));
    }

    /** 담기가 확인만 하고 잠그지 않으면, 탈퇴가 상품을 지운 뒤에 담은 상품이 남는다. */
    @Test
    void 탈퇴하는_동안_담으면_탈퇴를_기다렸다가_404이고_상품이_남지_않는다() throws Exception {
        wishlist.add(member, new WishItemCommand("헤드폰", 1_000L, null, null, null));
        CountDownLatch withdrawn = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        try (ExecutorService threads = Executors.newFixedThreadPool(2)) {
            CompletableFuture<Void> withdrawing = CompletableFuture.runAsync(() -> transaction.executeWithoutResult(
                    s -> {
                        withdrawMember.withdraw(member);
                        withdrawn.countDown();
                        await(release);
                    }), threads);
            assertThat(withdrawn.await(30, TimeUnit.SECONDS)).isTrue();
            CompletableFuture<WishItemView> adding = CompletableFuture.supplyAsync(
                    () -> wishlist.add(member, new WishItemCommand("머플러", 2_000L, null, null, null)), threads);
            awaitMemberLockWaiter(adding);
            release.countDown();
            withdrawing.get(30, TimeUnit.SECONDS);

            assertThatThrownBy(() -> adding.get(30, TimeUnit.SECONDS))
                    .isInstanceOf(ExecutionException.class)
                    .cause()
                    .isInstanceOfSatisfying(MemberNotFoundException.class, e -> {
                        assertThat(e.getStatusCode().value()).isEqualTo(404);
                        assertThat(e.getBody().getProperties()).containsEntry("code", "MEMBER_NOT_FOUND");
                    });
        }
        assertThat(countOf(member)).isZero();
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

    /** 저장 도중 멈춰 있게 한다. resume 이 열리면 이어서 저장한다. */
    private Answer<Object> pauseThenCall() {
        return invocation -> {
            paused.countDown();
            await(resume);
            return invocation.callRealMethod();
        };
    }

    /**
     * write 가 저장 도중 멈춘 사이 탈퇴를 시작한다. write 가 회원 행을 트랜잭션 끝까지 잡고 있어야
     * 탈퇴가 그것을 기다리고, 끝난 뒤 그 회원의 상품이 남지 않는다.
     */
    private void assertWithdrawalWaitsFor(Runnable write) throws Exception {
        try (ExecutorService threads = Executors.newFixedThreadPool(2)) {
            try {
                CompletableFuture<Void> writing = CompletableFuture.runAsync(write, threads);
                assertThat(paused.await(30, TimeUnit.SECONDS)).isTrue();
                CompletableFuture<Void> withdrawing = CompletableFuture.runAsync(
                        () -> withdrawMember.withdraw(member), threads);
                awaitMemberLockWaiter(withdrawing);
                resume.countDown();
                writing.get(30, TimeUnit.SECONDS);
                withdrawing.get(30, TimeUnit.SECONDS);
            } finally {
                resume.countDown();
            }
        }
        assertThat(countOf(member)).isZero();
    }

    /**
     * waiter 가 회원 행 잠금을 기다리기 시작할 때까지 기다린다. 기다리지 않고 끝나 버리면 실패다.
     * 느린 CI 에서도 흔들리지 않게 30초까지 본다.
     */
    private void awaitMemberLockWaiter(Future<?> waiter) throws InterruptedException {
        for (int i = 0; i < 1_500 && !waiter.isDone(); i++) {
            Long waiting = jdbc.queryForObject("SELECT count(*) FROM pg_stat_activity WHERE wait_event_type = 'Lock' "
                    + "AND datname = current_database() AND query ILIKE '%from members%'", Long.class);
            if (waiting > 0) {
                return;
            }
            TimeUnit.MILLISECONDS.sleep(20);
        }
        throw new AssertionError("회원 행 잠금을 기다리지 않았다");
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(30, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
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

    private int countOf(String memberId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM wish_items WHERE member_id = ?", Integer.class, memberId);
    }

    private int count(String id) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM wish_items WHERE id = ?", Integer.class, id);
    }
}
