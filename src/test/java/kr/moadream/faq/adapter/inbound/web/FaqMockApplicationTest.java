package kr.moadream.faq.adapter.inbound.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.handler;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import kr.moadream.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.admin.secret-key=mock-profile-test-key")
@AutoConfigureMockMvc
@ActiveProfiles("mock")
@Import(TestcontainersConfiguration.class)
class FaqMockApplicationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void mock_프로필도_관리자_인증을_요구하고_정상_키에_mock_응답을_준다() throws Exception {
        mvc.perform(get("/v1/admin/faqs")).andExpect(status().isUnauthorized());
        mvc.perform(get("/v1/admin/faqs").header("X-Backoffice-Secret-Key", "mock-profile-test-key"))
                .andExpect(status().isOk())
                .andExpect(handler().handlerType(FaqAdminMockController.class))
                .andExpect(jsonPath("$[0].id").value("000000000001"));
    }
}
