package kr.moadream.funding.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import java.util.List;
import kr.moadream.funding.application.port.inbound.ListBanksQuery;
import kr.moadream.funding.domain.Bank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(controllers = BankController.class)
@AutoConfigureMockMvc(addFilters = false)
class BankControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    ListBanksQuery banks;

    @Test
    void 금융기관_목록을_받은_순서대로_준다() {
        given(banks.list()).willReturn(List.of(new Bank("088", "신한은행"), new Bank("004", "KB국민은행")));

        assertThat(mvc.get().uri("/v1/fundings/banks")).hasStatusOk().bodyJson()
                .isStrictlyEqualTo("[{\"code\": \"088\", \"name\": \"신한은행\"}, {\"code\": \"004\", \"name\": \"KB국민은행\"}]");
    }

    @Test
    void mock은_고정된_목록을_준다() {
        assertThat(new BankMockController().list()).hasSize(10).contains(new BankResponse("004", "KB국민은행"));
    }
}
