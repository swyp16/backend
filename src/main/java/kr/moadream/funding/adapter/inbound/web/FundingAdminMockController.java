package kr.moadream.funding.adapter.inbound.web;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** 필터와 ID에 관계없이 mock 회원이 연 Mock0Fund001 하나만 있는 것처럼 응답한다. */
@RestController
@Profile("mock")
class FundingAdminMockController implements FundingAdminApi {

    private static final Instant OPENED_AT = Instant.parse("2026-12-03T02:00:00Z");
    private static final LocalDate END_DATE = LocalDate.of(2026, 12, 24);
    private static final FundingAdminSummaryResponse SUMMARY = new FundingAdminSummaryResponse("Mock0Fund001",
            FundingType.SURPRISE, FundingStatus.IN_PROGRESS, "지윤", "Mock0Member1", 189_000L, END_DATE, OPENED_AT);
    private static final List<FundingAdminDetailResponse.Item> ITEMS = List.of(
            new FundingAdminDetailResponse.Item("무선 헤드폰", 159_000L, "모아스토어",
                    "https://example.com/products/headphone"),
            new FundingAdminDetailResponse.Item("헤드폰 케이스", 30_000L, null, null));
    private static final FundingAdminDetailResponse DETAIL = new FundingAdminDetailResponse("Mock0Fund001",
            FundingType.SURPRISE, FundingStatus.IN_PROGRESS, "지윤", "Mock0Member1", 189_000L, END_DATE, OPENED_AT,
            0, null, "MOA006", "004", "******7890", "김**", ITEMS);

    @Override
    public PageResponse<FundingAdminSummaryResponse> search(PageQuery query, String q, FundingStatus status,
            FundingType type, String ownerId) {
        return PageResponse.of(query.page() == 0 ? List.of(SUMMARY) : List.of(), query, 1);
    }

    @Override
    public FundingAdminDetailResponse get(String id) {
        return DETAIL;
    }
}
