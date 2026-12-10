package kr.moadream.auth.adapter.inbound.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {AuthController.class, AuthMockController.class})
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("mock")
class AuthMockControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void mock_가입도_실제와_같은_이름_규칙으로_답한다() throws Exception {
        mvc.perform(post("/v1/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"유나\", \"termsAgreed\": true, \"privacyAgreed\": true}"))
                .andExpect(status().isOk());
        mvc.perform(post("/v1/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\\u3164\", \"termsAgreed\": true, \"privacyAgreed\": true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.detail").value("쓸 수 없는 이름입니다."));
    }
}
