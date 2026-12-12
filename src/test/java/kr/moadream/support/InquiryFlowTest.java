package kr.moadream.support;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.Cookie;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.auth.application.port.outbound.AccessTokenPort;
import kr.moadream.common.Policy;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import kr.moadream.member.application.port.inbound.WithdrawMemberUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class InquiryFlowTest {

    private static final String PATH = "/v1/support/inquiries";
    private static final Instant AGREED_AT = Instant.parse("2026-12-01T00:00:00Z");

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JoinMemberUseCase joinMember;

    @Autowired
    WithdrawMemberUseCase withdrawMember;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JsonMapper json;

    @Autowired
    AccessTokenPort accessTokens;

    @Autowired
    Clock clock;

    String member;

    Cookie accessToken;

    @BeforeEach
    void setUp() {
        jdbc.update("TRUNCATE TABLE members CASCADE");
        member = joinMember.join("KAKAO", "inquiry-owner", null, "유나", AGREED_AT);
        login(member);
    }

    @Test
    void 로그인하지_않으면_모든_문의_API가_401이다() {
        String detail = PATH + "/Missing00001";
        assertThat(mvc.get().uri(PATH)).hasStatus(401).bodyJson()
                .extractingPath("$.code").isEqualTo("UNAUTHORIZED");
        assertThat(mvc.get().uri(detail)).hasStatus(401);
        assertThat(mvc.delete().uri(detail)).hasStatus(401);
        assertThat(mvc.post().uri(PATH).contentType(MediaType.APPLICATION_JSON)
                .content(request("문의 제목", "문의 내용"))).hasStatus(401);
    }

    @Test
    void 탈퇴하면_만료_전_토큰으로도_문의에_접근할_수_없다() {
        String id = create("탈퇴 전 문의", "문의 내용");
        withdrawMember.withdraw(member);

        assertThat(get(PATH)).hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("MEMBER_NOT_FOUND");
        assertThat(get(PATH + "/" + id)).hasStatus(404).bodyJson()
                .extractingPath("$.code").isEqualTo("MEMBER_NOT_FOUND");
        assertThat(delete(PATH + "/" + id)).hasStatus(404).bodyJson()
                .extractingPath("$.code").isEqualTo("MEMBER_NOT_FOUND");
        assertThat(post(request("탈퇴 후 문의", "문의 내용"))).hasStatus(404).bodyJson()
                .extractingPath("$.code").isEqualTo("MEMBER_NOT_FOUND");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM inquiries WHERE member_id = ?", Long.class, member))
                .isEqualTo(1L);
    }

    @Test
    void 내_문의_등록_목록_상세_삭제() {
        assertThat(get(PATH)).hasStatusOk().bodyJson()
                .extractingPath("$.items").isEqualTo(List.of());

        String id = create("송금 확인 요청", "입금 내역을 확인해 주세요.");
        String other = joinMember.join("KAKAO", "inquiry-other", null, "민수", AGREED_AT);
        login(other);
        create("다른 회원의 문의", "펀딩 문의입니다.");
        login(member);

        var page = assertThat(get(PATH + "?size=1")).hasStatusOk().bodyJson();
        page.extractingPath("$.totalCount").isEqualTo(1);
        page.extractingPath("$.items[0].id").isEqualTo(id);
        page.extractingPath("$.items[0].category").isEqualTo("TRANSFER");
        page.extractingPath("$.items[0].title").isEqualTo("송금 확인 요청");
        page.extractingPath("$.items[0].createdAt").isNotNull();
        page.extractingPath("$.items[0].status").isEqualTo("WAITING");
        page.doesNotHavePath("$.items[0].content");
        assertThat(get(PATH + "?page=1&size=1")).hasStatusOk().bodyJson()
                .extractingPath("$.items").isEqualTo(List.of());

        var detail = assertThat(get(PATH + "/" + id)).hasStatusOk().bodyJson();
        detail.extractingPath("$.content").isEqualTo("입금 내역을 확인해 주세요.");
        detail.extractingPath("$.answer").isNull();
        detail.extractingPath("$.answeredAt").isNull();

        assertThat(delete(PATH + "/" + id)).hasStatus(204);
        assertThat(get(PATH + "/" + id)).hasStatus(404);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM inquiries WHERE id = ?", Long.class, id)).isZero();
    }

    @Test
    void 타인의_답변_완료_문의와_없는_문의의_응답이_같다() throws Exception {
        String id = create("내 문의", "문의 내용");
        markAnswered(id);
        login(joinMember.join("KAKAO", "inquiry-other", null, "민수", AGREED_AT));

        String missing = PATH + "/Missing00001";
        List<String> expected = response(get(missing).exchange());
        assertThat(expected.get(0)).isEqualTo("404");
        assertThat(expected.get(1)).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(json.readTree(expected.get(2)).get("code").asString()).isEqualTo("NOT_FOUND");
        assertThat(response(get(PATH + "/" + id).exchange())).isEqualTo(expected);
        assertThat(response(delete(missing).exchange())).isEqualTo(expected);
        assertThat(response(delete(PATH + "/" + id).exchange())).isEqualTo(expected);
    }

    @Test
    void 내용_최대_길이까지_등록되고_한_자_초과하면_거절된다() {
        String content = "가".repeat(Policy.INQUIRY_MAX_LENGTH);
        String id = create("경계값 문의", content);
        assertThat(get(PATH + "/" + id)).hasStatusOk().bodyJson()
                .extractingPath("$.content").isEqualTo(content);

        assertThat(post(request("길이 초과", content + "가"))).hasStatus(400).bodyJson()
                .extractingPath("$.code").isEqualTo("BAD_REQUEST");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM inquiries", Long.class)).isEqualTo(1L);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        """
        {"title":"문의","content":"내용"}
        """,
        """
        {"category":"UNKNOWN","title":"문의","content":"내용"}
        """,
        """
        {"category":0,"title":"문의","content":"내용"}
        """,
        """
        {"category":"OTHER","title":" ","content":"내용"}
        """,
        """
        {"category":"OTHER","title":"문의","content":" "}
        """
    })
    void 잘못된_등록_요청은_400이다(String body) {
        assertThat(post(body)).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
    }

    @Test
    void 답변_완료_문의는_답변과_시각을_제공하고_삭제할_수_없다() {
        String id = create("답변 요청", "문의 내용");
        markAnswered(id);

        assertThat(get(PATH)).hasStatusOk().bodyJson()
                .extractingPath("$.items[0].status").isEqualTo("ANSWERED");
        var detail = assertThat(get(PATH + "/" + id)).hasStatusOk().bodyJson();
        detail.extractingPath("$.status").isEqualTo("ANSWERED");
        detail.extractingPath("$.answer").isEqualTo("확인했습니다.");
        detail.extractingPath("$.answeredAt").isEqualTo("2026-12-02T01:23:45.000000Z");
        assertThat(delete(PATH + "/" + id)).hasStatus(409).bodyJson()
                .extractingPath("$.code").isEqualTo("INQUIRY_ALREADY_ANSWERED");
        assertThat(get(PATH + "/" + id)).hasStatusOk();
    }

    private void markAnswered(String id) {
        jdbc.update("UPDATE inquiries SET answer = ?, answered_at = ?::timestamptz WHERE id = ?",
                "확인했습니다.", "2026-12-02T01:23:45Z", id);
    }

    private String create(String title, String content) {
        MvcTestResult result = post(request(title, content));
        assertThat(result).hasStatus(201);
        return json.readTree(result.getResponse().getContentAsByteArray()).get("id").asString();
    }

    private String request(String title, String content) {
        return json.writeValueAsString(Map.of("category", "TRANSFER", "title", title, "content", content));
    }

    private MvcTestResult post(String body) {
        return mvc.post().uri(PATH).cookie(accessToken).contentType(MediaType.APPLICATION_JSON)
                .content(body).exchange();
    }

    private static List<String> response(MvcTestResult result) throws Exception {
        return List.of(String.valueOf(result.getResponse().getStatus()), result.getResponse().getContentType(),
                result.getResponse().getContentAsString());
    }

    private MockMvcRequestBuilder get(String path) {
        return mvc.get().uri(path).cookie(accessToken);
    }

    private MockMvcRequestBuilder delete(String path) {
        return mvc.delete().uri(path).cookie(accessToken);
    }

    private void login(String memberId) {
        Instant now = Instant.now(clock);
        accessToken = new Cookie("AT", accessTokens.issue(memberId, now, now.plusSeconds(60)));
    }
}
