package kr.moadream.home.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(controllers = {HomeController.class, HomeMockController.class})
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("mock")
class HomeMockControllerTest {

    @Autowired
    MockMvcTester mvc;

    /** UTC 로는 12/10 이지만 KST 로는 12/11 00:30 이다. */
    @TestBean
    Clock clock;

    static Clock clock() {
        return Clock.fixed(Instant.parse("2026-12-10T15:30:00Z"), ZoneOffset.UTC);
    }

    @Test
    void mock은_내가_연_펀딩과_참여한_펀딩_하나씩과_위시_3개를_준다() {
        assertThat(mvc.get().uri("/v1/home/summary"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {"fundings":[
                          {"id":"Mock0Fund001","role":"OPENER","title":"지윤 생일 선물","goalAmount":189000,
                           "confirmedAmount":87000,"pendingAmount":30000,"endDate":"2026-12-15",
                           "imageUrl":"https://example.com/images/products/mock-fund-001.jpg"},
                          {"id":"Mock0Fund002","role":"PARTICIPANT","title":"민호의 캠핑 의자","goalAmount":120000,
                           "confirmedAmount":86000,"pendingAmount":30000,"endDate":"2026-12-19",
                           "imageUrl":"https://example.com/images/products/mock-fund-002.jpg"}],
                         "wishItems":[
                          {"id":"Mock0Wish002","name":"노이즈캔슬링 무선 헤드폰","price":389000,"imageUrl":null},
                          {"id":"Mock0Wish004","name":"핸드드립 커피 입문 세트","price":68000,"imageUrl":null},
                          {"id":"Mock0Wish005","name":"워싱 리넨 침구 세트","price":149000,"imageUrl":null}]}""");
    }
}
