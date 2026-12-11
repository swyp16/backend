package kr.moadream.terms.adapter.inbound.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.handler;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import kr.moadream.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.admin.secret-key=mock-profile-test-key")
@AutoConfigureMockMvc
@ActiveProfiles("mock")
@Import(TestcontainersConfiguration.class)
class TermsMockApplicationTest {

    private static final String BODY = "{\"type\":\"PRIVACY_POLICY\",\"content\":\"본문\",\"effectiveDate\":\"2026-12-20\"}";

    @Autowired
    MockMvc mvc;

    @Test
    void mock_프로필도_약관_등록에_관리자_키를_요구한다() throws Exception {
        mvc.perform(post("/v1/admin/terms").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/v1/admin/terms").header("X-Backoffice-Secret-Key", "mock-profile-test-key")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(handler().handlerType(TermsAdminMockController.class))
                .andExpect(jsonPath("$.version").value(1));
    }

    @Test
    void mock_약관_조회는_고정_목록을_주고_없는_종류는_404다() throws Exception {
        mvc.perform(get("/v1/terms")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3));
        mvc.perform(get("/v1/terms/REFUND_POLICY")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TERMS_NOT_FOUND"));
    }

    @Test
    void mock_약관_버전_목록과_단건은_관리자_키를_요구하고_고정_응답을_준다() throws Exception {
        mvc.perform(get("/v1/admin/terms?type=PRIVACY_POLICY")).andExpect(status().isUnauthorized());
        mvc.perform(get("/v1/admin/terms?type=PRIVACY_POLICY").header("X-Backoffice-Secret-Key", "mock-profile-test-key"))
                .andExpect(status().isOk())
                .andExpect(handler().handlerType(TermsAdminMockController.class))
                .andExpect(jsonPath("$.items[0].type").value("PRIVACY_POLICY"))
                .andExpect(jsonPath("$.items[0].active").value(true))
                .andExpect(jsonPath("$.items[0].content").doesNotExist())
                .andExpect(jsonPath("$.totalCount").value(1));
        mvc.perform(get("/v1/admin/terms?type=PRIVACY_POLICY&page=1")
                        .header("X-Backoffice-Secret-Key", "mock-profile-test-key"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        mvc.perform(get("/v1/admin/terms").header("X-Backoffice-Secret-Key", "mock-profile-test-key"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        mvc.perform(get("/v1/admin/terms/000000000001").header("X-Backoffice-Secret-Key", "mock-profile-test-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("000000000001"))
                .andExpect(jsonPath("$.content").isNotEmpty())
                .andExpect(jsonPath("$.createdAt").value("2026-12-01T01:00:00.000000Z"));
    }
}
