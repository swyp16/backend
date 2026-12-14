package kr.moadream.funding.adapter.inbound.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import kr.moadream.TestcontainersConfiguration;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** 프론트가 Swagger 로 계약을 읽으므로 예금주 조회와 은행 목록의 응답 코드가 빠지지 않게 고정한다. */
@SpringBootTest(properties = "app.admin.secret-key=mock-profile-test-key")
@AutoConfigureMockMvc
@ActiveProfiles("mock")
@Import(TestcontainersConfiguration.class)
class AccountHolderSwaggerTest {

    private static final String LOOKUP = "$.paths['/v1/fundings/account-holder'].post.responses";
    private static final String BANKS = "$.paths['/v1/fundings/banks'].get.responses";

    @Autowired
    MockMvc mvc;

    @Test
    void 예금주_조회의_응답_코드가_노출된다() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(LOOKUP + "['200'].content['application/json'].schema['$ref']")
                        .value("#/components/schemas/AccountHolderResponse"))
                .andExpect(jsonPath(LOOKUP + "['400'].description").value(Matchers.containsString("BANK_NOT_SUPPORTED")))
                .andExpect(jsonPath(LOOKUP + "['401']").exists())
                .andExpect(jsonPath(LOOKUP + "['409'].description")
                        .value(Matchers.containsString("ACCOUNT_LOOKUP_IN_PROGRESS")))
                .andExpect(jsonPath(LOOKUP + "['429'].description")
                        .value(Matchers.containsString("ACCOUNT_LOOKUP_LIMIT_EXCEEDED")));
    }

    @Test
    void 은행_목록의_응답_코드와_배열_스키마가_노출된다() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(BANKS + "['200'].content['application/json'].schema.items['$ref']")
                        .value("#/components/schemas/BankResponse"))
                .andExpect(jsonPath(BANKS + "['401']").exists());
    }
}
