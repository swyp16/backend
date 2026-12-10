package kr.moadream.member.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verifyNoInteractions;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.AdminMember;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.Search;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.Status;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.StatusCounts;
import kr.moadream.member.application.port.inbound.WithdrawMemberUseCase;
import kr.moadream.member.domain.SocialProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(MemberAdminController.class)
class MemberAdminControllerTest {

    private static final String MEMBERS = "/v1/admin/members";
    private static final String COUNTS = MEMBERS + "/counts";
    private static final PageQuery FIRST_PAGE = new PageQuery(0, 20);
    private static final AdminMember YUNA = new AdminMember("aB3dE5fG7hJ9", SocialProvider.KAKAO, "김유나",
            "yuna@kakao.com", Instant.parse("2026-12-02T01:00:00Z"), Instant.parse("2026-12-02T01:00:00Z"), null);
    private static final AdminMember WITHDRAWN = new AdminMember("Zx8Yw7Vu6Ts5", SocialProvider.GOOGLE, "탈퇴한 사용자",
            null, Instant.parse("2026-12-01T09:30:00.123456Z"), Instant.parse("2026-12-01T09:30:00.123456Z"),
            Instant.parse("2026-12-03T02:00:00Z"));

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    ReadAdminMemberUseCase readMembers;

    @MockitoBean
    WithdrawMemberUseCase withdrawMember;

    @Test
    void 목록_파라미터가_없거나_비면_조건_없이_첫_페이지_20명을_찾는다() {
        givenEmptyPage();

        assertThat(mvc.get().uri(MEMBERS)).hasStatusOk();
        assertThat(mvc.get().uri(MEMBERS + "?q=&provider=&status=&page=&size=")).hasStatusOk();

        then(readMembers).should(times(2)).search(new Search("", null), null, FIRST_PAGE);
    }

    @Test
    void 목록의_모든_파라미터를_조건과_페이지로_넘긴다() {
        givenEmptyPage();
        String q = "가".repeat(98);

        // 앞뒤 공백은 전각 공백(U+3000)까지 뺀다.
        assertThat(mvc.get().uri(MEMBERS + "?q={q}&provider=NAVER&status=WITHDRAWN&page=3&size=100",
                "\u3000" + q + " ")).hasStatusOk();

        then(readMembers).should().search(new Search(q, SocialProvider.NAVER), Status.WITHDRAWN, new PageQuery(3, 100));
    }

    @ParameterizedTest
    @ValueSource(strings = {"sort=OLDEST", "sort=newest", "sort=createdAt,asc"})
    void 목록의_정렬_파라미터는_무시한다(String query) {
        givenEmptyPage();

        assertThat(mvc.get().uri(MEMBERS + "?" + query)).hasStatusOk();

        then(readMembers).should().search(new Search("", null), null, FIRST_PAGE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"provider=FOO", "provider=kakao", "status=FOO", "status=active", "page=-1", "page=abc",
        "page=99999999999", "size=0", "size=101", "size=abc", "size=1.5"})
    void 목록의_잘못된_파라미터는_찾지_않고_400이다(String query) {
        expectBadRequest(MEMBERS + "?" + query);

        verifyNoInteractions(readMembers);
    }

    @Test
    void 건수는_검색어와_가입_경로만_넘기고_상태와_페이지는_무시한다() {
        given(readMembers.countByStatus(any())).willReturn(new StatusCounts(0, 0));

        assertThat(mvc.get().uri(COUNTS)).hasStatusOk();
        assertThat(mvc.get().uri(COUNTS + "?q=&provider=")).hasStatusOk();
        assertThat(mvc.get().uri(COUNTS + "?status=FOO&page=-1&size=0&sort=FOO")).hasStatusOk();
        assertThat(mvc.get().uri(COUNTS + "?q={q}&provider=KAKAO&status=WITHDRAWN", " 유나 ")).hasStatusOk();

        then(readMembers).should(times(3)).countByStatus(new Search("", null));
        then(readMembers).should().countByStatus(new Search("유나", SocialProvider.KAKAO));
        then(readMembers).shouldHaveNoMoreInteractions();
    }

    @ParameterizedTest
    @ValueSource(strings = {"provider=FOO", "provider=kakao"})
    void 건수의_잘못된_가입_경로는_세지_않고_400이다(String query) {
        expectBadRequest(COUNTS + "?" + query);

        verifyNoInteractions(readMembers);
    }

    @ParameterizedTest
    @ValueSource(strings = {MEMBERS, COUNTS})
    void 검색어가_100자를_넘으면_찾지_않고_400이다(String path) {
        expectBadRequest(mvc.get().uri(path + "?q={q}", "가".repeat(101)));
        expectBadRequest(mvc.get().uri(path + "?q={q}", " ".repeat(101)));

        verifyNoInteractions(readMembers);
    }

    @ParameterizedTest
    @ValueSource(strings = {"%00", "%07", "a%00b", "a%09b", "a%0Ab"})
    void 검색어에_제어문자가_있으면_찾지_않고_400이다(String q) {
        expectBadRequest(MEMBERS + "?q=" + q);
        expectBadRequest(COUNTS + "?q=" + q);

        verifyNoInteractions(readMembers);
    }

    @Test
    void JSON을_받지_않는_요청은_유스케이스를_부르지_않고_406이다() {
        assertThat(mvc.get().uri(MEMBERS).accept(MediaType.APPLICATION_XML)).hasStatus(HttpStatus.NOT_ACCEPTABLE);
        assertThat(mvc.post().uri(MEMBERS + "/aB3dE5fG7hJ9/withdraw").accept(MediaType.APPLICATION_XML))
                .hasStatus(HttpStatus.NOT_ACCEPTABLE);

        verifyNoInteractions(readMembers, withdrawMember);
    }

    @Test
    void 목록은_회원_객체_한_페이지와_전체_건수와_다음_페이지_여부를_돌려준다() {
        given(readMembers.search(any(), any(), any()))
                .willReturn(PageResponse.of(List.of(YUNA, WITHDRAWN), new PageQuery(1, 2), 5));

        assertThat(mvc.get().uri(MEMBERS + "?page=1&size=2"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {
                          "items": [
                            {
                              "id": "aB3dE5fG7hJ9",
                              "provider": "KAKAO",
                              "name": "김유나",
                              "email": "yuna@kakao.com",
                              "joinedAt": "2026-12-02T01:00:00.000000Z",
                              "termsAgreedAt": "2026-12-02T01:00:00.000000Z",
                              "withdrawnAt": null
                            },
                            {
                              "id": "Zx8Yw7Vu6Ts5",
                              "provider": "GOOGLE",
                              "name": "탈퇴한 사용자",
                              "email": null,
                              "joinedAt": "2026-12-01T09:30:00.123456Z",
                              "termsAgreedAt": "2026-12-01T09:30:00.123456Z",
                              "withdrawnAt": "2026-12-03T02:00:00.000000Z"
                            }
                          ],
                          "page": 1,
                          "size": 2,
                          "totalCount": 5,
                          "hasNext": true
                        }""");
    }

    @Test
    void 마지막_페이지_뒤는_빈_목록과_전체_건수다() {
        given(readMembers.search(any(), any(), any())).willReturn(PageResponse.of(List.of(), new PageQuery(9, 20), 5));

        assertThat(mvc.get().uri(MEMBERS + "?page=9"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {"items": [], "page": 9, "size": 20, "totalCount": 5, "hasNext": false}""");
    }

    @Test
    void 건수는_counts_경로가_상세보다_먼저_잡혀_활동과_탈퇴_회원_수를_돌려준다() {
        given(readMembers.countByStatus(any())).willReturn(new StatusCounts(21, 4));

        assertThat(mvc.get().uri(COUNTS))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {"activeCount": 21, "withdrawnCount": 4}""");

        then(readMembers).should().countByStatus(new Search("", null));
        then(readMembers).shouldHaveNoMoreInteractions();
    }

    @Test
    void 상세는_회원_객체_하나를_돌려준다() {
        given(readMembers.get("Zx8Yw7Vu6Ts5")).willReturn(WITHDRAWN);

        assertThat(mvc.get().uri(MEMBERS + "/Zx8Yw7Vu6Ts5"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {
                          "id": "Zx8Yw7Vu6Ts5",
                          "provider": "GOOGLE",
                          "name": "탈퇴한 사용자",
                          "email": null,
                          "joinedAt": "2026-12-01T09:30:00.123456Z",
                          "termsAgreedAt": "2026-12-01T09:30:00.123456Z",
                          "withdrawnAt": "2026-12-03T02:00:00.000000Z"
                        }""");
    }

    @Test
    void 탈퇴는_유스케이스를_한_번_부르고_본문_없이_204다() {
        var result = mvc.post().uri(MEMBERS + "/aB3dE5fG7hJ9/withdraw").exchange();

        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result.getResponse().getContentAsByteArray()).isEmpty();
        then(withdrawMember).should().withdraw("aB3dE5fG7hJ9");
        then(withdrawMember).shouldHaveNoMoreInteractions();
    }

    private void givenEmptyPage() {
        given(readMembers.search(any(), any(), any())).willReturn(PageResponse.of(List.of(), FIRST_PAGE, 0));
    }

    private void expectBadRequest(String uri) {
        expectBadRequest(mvc.get().uri(URI.create(uri)));
    }

    private static void expectBadRequest(MockMvcTester.MockMvcRequestBuilder request) {
        assertThat(request)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().isLenientlyEqualTo("""
                        {"code": "BAD_REQUEST", "detail": "요청 값이 올바르지 않습니다."}""");
    }
}
