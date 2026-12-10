package kr.moadream.member.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(MemberAdminMockController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("mock")
class MemberAdminMockControllerTest {

    private static final String YUNA = """
            {"id": "Mock0Member1", "provider": "KAKAO", "name": "김유나", "email": "yuna@example.com",
             "joinedAt": "2026-12-02T01:00:00.000000Z", "termsAgreedAt": "2026-12-02T01:00:00.000000Z",
             "withdrawnAt": null}""";

    @Autowired
    MockMvcTester mvc;

    @Test
    void mock_프로필은_첫_페이지에만_회원_한_명이_있는_것처럼_응답한다() {
        assertThat(mvc.get().uri("/v1/admin/members?q=아무거나&status=WITHDRAWN"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {"items": [%s], "page": 0, "size": 20, "totalCount": 1, "hasNext": false}""".formatted(YUNA));
        assertThat(mvc.get().uri("/v1/admin/members?page=1"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {"items": [], "page": 1, "size": 20, "totalCount": 1, "hasNext": false}""");
        assertThat(mvc.get().uri("/v1/admin/members/counts"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {"activeCount": 1, "withdrawnCount": 0}""");
        assertThat(mvc.get().uri("/v1/admin/members/{id}", "anyMemberId1"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo(YUNA);

        MvcTestResult withdraw = mvc.post().uri("/v1/admin/members/{id}/withdraw", "Mock0Member1").exchange();
        assertThat(withdraw).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(withdraw.getResponse().getContentAsByteArray()).isEmpty();
    }
}
