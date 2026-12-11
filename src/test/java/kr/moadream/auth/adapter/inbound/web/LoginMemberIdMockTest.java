package kr.moadream.auth.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;

import kr.moadream.TestcontainersConfiguration;
import kr.moadream.auth.adapter.inbound.web.AuthFlowTest.LoginMemberIdEcho;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest(properties = "app.admin.secret-key=mock-profile-test-key")
@AutoConfigureMockMvc
@ActiveProfiles("mock")
@Import({TestcontainersConfiguration.class, LoginMemberIdEcho.class})
class LoginMemberIdMockTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void mock에서는_로그인하지_않아도_회원_ID가_null이다() {
        for (String path : new String[] {LoginMemberIdEcho.OPTIONAL, LoginMemberIdEcho.REQUIRED}) {
            assertThat(mvc.get().uri(path))
                    .hasStatusOk()
                    .bodyJson().extractingPath("$.memberId").isNull();
        }
    }
}
