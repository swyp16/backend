package kr.moadream.faq.adapter.inbound.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.handler;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import kr.moadream.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"app.admin.secret-key=mock-profile-test-key",
        "app.cors.allowed-origins=https://front.example.com"})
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

    @Test
    void mock_프로필도_틀린_키는_거절하고_공개_FAQ_조회는_허용한다() throws Exception {
        mvc.perform(get("/v1/admin/faqs").header("X-Backoffice-Secret-Key", "wrong-test-key"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mvc.perform(get("/v1/support/faqs")).andExpect(status().isOk());
    }

    @Test
    void mock_관리자_쓰기에도_중복_키와_Accept_검증을_적용한다() throws Exception {
        mvc.perform(patch("/v1/admin/faqs/000000000001/visibility")
                        .header("X-Backoffice-Secret-Key", "mock-profile-test-key")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"visible\":false,\"visible\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        mvc.perform(post("/v1/admin/faqs")
                        .header("X-Backoffice-Secret-Key", "mock-profile-test-key")
                        .header(HttpHeaders.ACCEPT, "application/json;q=0, */*;q=1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"question\":\"질문\",\"answer\":\"답변\"}"))
                .andExpect(status().isNotAcceptable());
    }

    @Test
    void mock_프로필도_허용한_Origin에_CORS_헤더를_준다() throws Exception {
        String front = "https://front.example.com";
        mvc.perform(get("/v1/support/faqs").header(HttpHeaders.ORIGIN, front))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, front));
        mvc.perform(options("/v1/support/faqs").header(HttpHeaders.ORIGIN, front)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, front));
    }
}
