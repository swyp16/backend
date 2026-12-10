package kr.moadream.member.adapter.inbound.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {MemberController.class, MemberMockController.class})
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("mock")
class MemberMockControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void mock도_실제와_같은_이름_규칙으로_답한다() throws Exception {
        mvc.perform(patch("/v1/members/me").contentType(MediaType.APPLICATION_JSON).content("{\"name\": \" 유나킴 \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("유나킴"));
        mvc.perform(patch("/v1/members/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\\u3164\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.detail").value("쓸 수 없는 이름입니다."));
        mvc.perform(patch("/v1/members/me").contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("요청 값이 올바르지 않습니다."));
    }
}
