package kr.moadream.faq.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.faq.domain.Faq;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = "app.admin.secret-key=admin-http-test-key")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FaqAdminControllerTest {

    private static final String ADMIN = "/v1/admin/faqs";
    private static final String PUBLIC = "/v1/support/faqs";
    private static final String HEADER = "X-Backoffice-Secret-Key";
    private static final String TEST_KEY = "admin-http-test-key";
    private static final String HIDDEN_ID = "000000000042";
    private static final String FAQ = """
            {"question":"등록 질문","answer":"등록 답변"}
            """;

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void 누락되거나_틀린_키와_Bearer_토큰은_관리자_요청을_인증하지_않는다() throws Exception {
        Long before = jdbc.queryForObject("SELECT count(*) FROM faqs", Long.class);

        expectUnauthorized(get(ADMIN));
        expectUnauthorized(json(post(ADMIN), FAQ));
        expectUnauthorized(json(post(ADMIN), FAQ).header(HEADER, ""));
        expectUnauthorized(json(post(ADMIN), FAQ).header(HEADER, "wrong-test-key"));
        expectUnauthorized(json(post(ADMIN), FAQ).header(HEADER, TEST_KEY, TEST_KEY));
        expectUnauthorized(json(post(ADMIN), FAQ).header("Authorization", "Bearer member.jwt.fixture"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM faqs", Long.class)).isEqualTo(before);
        mvc.perform(get(PUBLIC)).andExpect(status().isOk());
    }

    @Test
    void 회원_세션은_관리자_인증으로_사용되지_않고_정상_키도_세션을_만들지_않는다() throws Exception {
        var member = UsernamePasswordAuthenticationToken.authenticated(
                "member-test-subject", null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(member));

        expectUnauthorized(get(ADMIN).session(session));
        var response = mvc.perform(admin(get(ADMIN))).andExpect(status().isOk()).andReturn();
        assertThat(response.getRequest().getSession(false)).isNull();
    }

    @Test
    @Transactional
    void 등록과_상세와_수정과_노출_전환이_관리자_및_공개_API에_반영된다() throws Exception {
        var result = mvc.perform(admin(json(post(ADMIN), FAQ)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.question").value("등록 질문"))
                .andExpect(jsonPath("$.answer").value("등록 답변"))
                .andExpect(jsonPath("$.displayOrder").value(0))
                .andExpect(jsonPath("$.visible").value(true))
                .andExpect(jsonPath("$.updatedAt").isString())
                .andReturn();
        String id = JsonMapper.builder().build().readTree(result.getResponse().getContentAsString())
                .get("id").stringValue();
        assertThat(id).matches("[0-9A-Za-z]{12}");
        mvc.perform(admin(get(ADMIN + "/{id}", id)))
                .andExpect(status().isOk())
                .andExpect(content().json(result.getResponse().getContentAsString(), JsonCompareMode.STRICT));
        mvc.perform(get(PUBLIC)).andExpect(content().json("[" + FAQ + "]", JsonCompareMode.STRICT));

        String updated = """
                {"question":"수정 질문","answer":"수정 답변"}
                """;
        mvc.perform(admin(json(patch(ADMIN + "/{id}", id), updated)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.question").value("수정 질문"))
                .andExpect(jsonPath("$.answer").value("수정 답변"))
                .andExpect(jsonPath("$.visible").value(true));
        mvc.perform(get(PUBLIC)).andExpect(content().json("[" + updated + "]", JsonCompareMode.STRICT));

        mvc.perform(admin(json(patch(ADMIN + "/{id}/visibility", id), "{\"visible\":false}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visible").value(false));
        expectBadRequest(patch(ADMIN + "/{id}/visibility", id), "{\"visible\":1}");
        expectBadRequest(patch(ADMIN + "/{id}/visibility", id), "{\"visible\":\"true\"}");
        mvc.perform(admin(get(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].visible").value(false));
        mvc.perform(get(PUBLIC)).andExpect(content().json("[]", JsonCompareMode.STRICT));

        mvc.perform(admin(json(patch(ADMIN + "/{id}/visibility", id), "{\"visible\":true}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visible").value(true));
        mvc.perform(get(PUBLIC)).andExpect(content().json("[" + updated + "]", JsonCompareMode.STRICT));
    }

    @Test
    void 잘못된_본문과_없는_FAQ는_공통_오류_형식으로_응답한다() throws Exception {
        String missing = "000000000099";
        Long before = jdbc.queryForObject("SELECT count(*) FROM faqs", Long.class);
        expectBadRequest(post(ADMIN), "{\"answer\":\"답변\"}");
        expectBadRequest(post(ADMIN), "{\"question\":123,\"answer\":true}");
        expectBadRequest(patch(ADMIN + "/{id}", missing), "{\"question\":\"질문\",\"answer\":\" \"}");
        expectBadRequest(patch(ADMIN + "/{id}/visibility", missing), "{}");

        expectNotFound(get(ADMIN + "/{id}", missing));
        expectNotFound(json(patch(ADMIN + "/{id}", missing), FAQ));
        expectNotFound(json(patch(ADMIN + "/{id}/visibility", missing), "{\"visible\":false}"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM faqs", Long.class)).isEqualTo(before);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "NONE", textBlock = """
            NONE                                | 201
            application/json                    | 201
            application/json;q=1                | 201
            application/json;q=0.5              | 201
            application/json;q=0                | 406
            application/xml                     | 406
            */*                                 | 201
            */*;q=0                             | 406
            application/json;q=0, */*;q=1        | 406
            application/json;q=1, */*;q=0        | 201
            application/xml, application/json;q=0.5 | 201
            application/json;profile=example;q=0, application/json;q=1 | 201
            application/json;profile=example;q=1 | 406
            """)
    @Transactional
    void 응답_JSON을_허용하는_등록_요청만_DB에_행을_남긴다(String accept, int expectedStatus) throws Exception {
        Long before = jdbc.queryForObject("SELECT count(*) FROM faqs", Long.class);
        var request = admin(json(post(ADMIN), FAQ));
        if (accept != null) {
            request.header(HttpHeaders.ACCEPT, accept);
        }

        mvc.perform(request).andExpect(status().is(expectedStatus));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM faqs", Long.class))
                .isEqualTo(before + (expectedStatus == 201 ? 1 : 0));
    }

    @Test
    @Transactional
    void JSON을_거절한_내용과_노출_변경은_DB를_변경하지_않는다() throws Exception {
        insertHiddenFaq();

        mvc.perform(admin(json(patch(ADMIN + "/{id}", HIDDEN_ID), FAQ))
                        .header(HttpHeaders.ACCEPT, "application/json;q=0"))
                .andExpect(status().isNotAcceptable());
        mvc.perform(admin(json(patch(ADMIN + "/{id}/visibility", HIDDEN_ID), "{\"visible\":true}"))
                        .header(HttpHeaders.ACCEPT, "application/json;q=0"))
                .andExpect(status().isNotAcceptable());

        assertHiddenFaqUnchanged();
    }

    @Test
    @Transactional
    void 중복_필드를_포함한_등록과_수정과_노출_변경은_DB를_변경하지_않는다() throws Exception {
        insertHiddenFaq();
        Long before = jdbc.queryForObject("SELECT count(*) FROM faqs", Long.class);
        List<String> duplicateContent = List.of(
                "{\"question\":\"첫 질문\",\"answer\":\"답변\",\"question\":\"마지막 질문\"}",
                "{\"question\":\"질문\",\"answer\":\"첫 답변\",\"answer\":\"마지막 답변\"}");

        for (String body : duplicateContent) {
            expectBadRequest(post(ADMIN), body);
            expectBadRequest(patch(ADMIN + "/{id}", HIDDEN_ID), body);
        }
        expectBadRequest(patch(ADMIN + "/{id}/visibility", HIDDEN_ID), "{\"visible\":false,\"visible\":true}");

        assertHiddenFaqUnchanged();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM faqs", Long.class)).isEqualTo(before);
        mvc.perform(get(PUBLIC)).andExpect(content().json("[]", JsonCompareMode.STRICT));
    }

    @Test
    @Transactional
    void 최대_길이를_넘는_질문이나_답변의_등록과_수정은_DB를_변경하지_않는다() throws Exception {
        insertHiddenFaq();
        Long before = jdbc.queryForObject("SELECT count(*) FROM faqs", Long.class);
        List<String> tooLong = List.of(
                faqBody("가".repeat(Faq.QUESTION_MAX_LENGTH + 1), "답변"),
                faqBody("질문", "가".repeat(Faq.ANSWER_MAX_LENGTH + 1)));

        for (String body : tooLong) {
            expectBadRequest(post(ADMIN), body);
            expectBadRequest(patch(ADMIN + "/{id}", HIDDEN_ID), body);
        }

        assertHiddenFaqUnchanged();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM faqs", Long.class)).isEqualTo(before);
    }

    @Test
    @Transactional
    void 최대_길이와_같은_질문과_답변은_등록과_수정에_그대로_저장된다() throws Exception {
        insertHiddenFaq();
        String question = "가".repeat(Faq.QUESTION_MAX_LENGTH);
        String answer = "나".repeat(Faq.ANSWER_MAX_LENGTH);
        String body = faqBody(question, answer);

        var created = mvc.perform(admin(json(post(ADMIN), body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.question").value(question))
                .andExpect(jsonPath("$.answer").value(answer))
                .andReturn();
        String id = JsonMapper.builder().build().readTree(created.getResponse().getContentAsString())
                .get("id").stringValue();
        mvc.perform(admin(json(patch(ADMIN + "/{id}", HIDDEN_ID), body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.question").value(question))
                .andExpect(jsonPath("$.answer").value(answer));

        for (String saved : List.of(id, HIDDEN_ID)) {
            assertThat(jdbc.queryForMap("SELECT question, answer FROM faqs WHERE id = ?", saved))
                    .containsEntry("question", question)
                    .containsEntry("answer", answer);
        }
    }

    private static String faqBody(String question, String answer) {
        return "{\"question\":\"" + question + "\",\"answer\":\"" + answer + "\"}";
    }

    private void insertHiddenFaq() {
        jdbc.update("""
                INSERT INTO faqs (id, created_at, updated_at, question, answer, display_order, visible)
                VALUES (?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?, ?, 0, false)
                """, HIDDEN_ID, "기존 질문", "기존 답변");
    }

    private void assertHiddenFaqUnchanged() {
        assertThat(jdbc.queryForMap("SELECT question, answer, visible FROM faqs WHERE id = ?", HIDDEN_ID))
                .containsEntry("question", "기존 질문")
                .containsEntry("answer", "기존 답변")
                .containsEntry("visible", false);
    }

    private void expectUnauthorized(MockHttpServletRequestBuilder request) throws Exception {
        mvc.perform(request)
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    private void expectBadRequest(MockHttpServletRequestBuilder request, String body) throws Exception {
        mvc.perform(admin(json(request, body)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    private void expectNotFound(MockHttpServletRequestBuilder request) throws Exception {
        mvc.perform(admin(request).accept(MediaType.APPLICATION_JSON, MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("FAQ를 찾을 수 없습니다."))
                .andExpect(jsonPath("$.code").value("FAQ_NOT_FOUND"));
    }

    private static MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder request) {
        return request.header(HEADER, TEST_KEY);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
