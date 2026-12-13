package kr.moadream.funding.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(FundingAdminMockController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("mock")
class FundingAdminMockControllerTest {

    private static final String SUMMARY = """
            "id": "Mock0Fund001", "type": "SURPRISE", "status": "IN_PROGRESS", "recipientName": "지윤",
            "ownerId": "Mock0Member1", "goalAmount": 189000, "endDate": "2026-12-24",
            "openedAt": "2026-12-03T02:00:00.000000Z\"""";

    @Autowired
    MockMvcTester mvc;

    @Test
    void mock_프로필은_첫_페이지에만_펀딩_하나가_있는_것처럼_응답한다() {
        assertThat(mvc.get().uri("/v1/admin/fundings?q=아무거나&status=CANCELED"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {"items": [{%s}], "page": 0, "size": 20, "totalCount": 1, "hasNext": false}"""
                        .formatted(SUMMARY));
        assertThat(mvc.get().uri("/v1/admin/fundings?page=1"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {"items": [], "page": 1, "size": 20, "totalCount": 1, "hasNext": false}""");
    }

    @Test
    void 상세는_ID와_관계없이_같은_펀딩이고_계좌와_예금주는_가려져_있다() {
        assertThat(mvc.get().uri("/v1/admin/fundings/{id}", "anything"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {%s, "extensionCount": 0, "canceledAt": null, "participationCode": "MOA006",
                         "bankCode": "004", "maskedAccountNumber": "******7890", "maskedHolderName": "김**",
                         "items": [
                           {"name": "무선 헤드폰", "price": 159000, "storeName": "모아스토어",
                            "url": "https://example.com/products/headphone"},
                           {"name": "헤드폰 케이스", "price": 30000, "storeName": null, "url": null}]}"""
                        .formatted(SUMMARY));
    }

    @Test
    void 파라미터_검증은_실제_서버와_같다() {
        assertThat(mvc.get().uri("/v1/admin/fundings?status=in_progress")).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(mvc.get().uri("/v1/admin/fundings?size=101")).hasStatus(HttpStatus.BAD_REQUEST);
    }
}
