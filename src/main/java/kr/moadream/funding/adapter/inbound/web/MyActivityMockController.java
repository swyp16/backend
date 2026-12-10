package kr.moadream.funding.adapter.inbound.web;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import kr.moadream.common.CommonConfig;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.funding.adapter.inbound.web.ParticipatedFundingResponse.DepositStatus;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/**
 * 탭마다 카드 상태가 고루 보이게 고정된 목록을 page·size 로 잘라 준다. 진행 중 펀딩의 마감일은 오늘(KST)에서 며칠 뒤이고,
 * 끝난 펀딩과 도착일은 고정된 과거 날짜다. Mock0Fund001, Mock0Fund002 는 홈 요약 mock 과 같은 펀딩이다.
 */
@RestController
@Profile("mock")
class MyActivityMockController implements MyActivityApi {

    private static final String IMAGE_BASE = "https://example.com/images/products/";

    private final Clock clock;

    MyActivityMockController(Clock clock) {
        this.clock = clock;
    }

    @Override
    public PageResponse<OpenedFundingResponse> listOpened(String memberId, PageQuery query) {
        return page(query, List.of(
                new OpenedFundingResponse("Mock0Fund001", "지윤 생일 선물", IMAGE_BASE + "mock-fund-001.jpg",
                        FundingCardStatus.IN_PROGRESS, daysFromToday(4), 189_000L, 87_000L),
                new OpenedFundingResponse("Mock0Fund003", "내 생일 위시 · 무선 헤드폰", null,
                        FundingCardStatus.ACHIEVED, LocalDate.of(2026, 12, 5), 389_000L, 389_000L),
                new OpenedFundingResponse("Mock0Fund004", "동아리 선배 졸업 선물", null,
                        FundingCardStatus.FAILED, LocalDate.of(2026, 11, 30), 300_000L, 120_000L),
                new OpenedFundingResponse("Mock0Fund005", "팀장님 출산 선물", null,
                        FundingCardStatus.CANCELED, LocalDate.of(2026, 11, 25), 200_000L, 50_000L)));
    }

    @Override
    public PageResponse<ParticipatedFundingResponse> listParticipated(String memberId, PageQuery query) {
        return page(query, List.of(
                new ParticipatedFundingResponse("Mock0Fund002", "민호의 캠핑 의자", IMAGE_BASE + "mock-fund-002.jpg",
                        FundingCardStatus.IN_PROGRESS, daysFromToday(8), 120_000L, 86_000L,
                        30_000L, DepositStatus.PENDING),
                new ParticipatedFundingResponse("Mock0Fund006", "수아 졸업 선물", null,
                        FundingCardStatus.ACHIEVED, LocalDate.of(2026, 12, 8), 150_000L, 150_000L,
                        20_000L, DepositStatus.CONFIRMED),
                new ParticipatedFundingResponse("Mock0Fund007", "현우 집들이 선물", null,
                        FundingCardStatus.IN_PROGRESS, daysFromToday(2), 200_000L, 80_000L,
                        15_000L, DepositStatus.UNPAID),
                new ParticipatedFundingResponse("Mock0Fund008", "서연 생일 축하", null,
                        FundingCardStatus.IN_PROGRESS, daysFromToday(0), 100_000L, 62_000L,
                        null, DepositStatus.MESSAGE_ONLY),
                new ParticipatedFundingResponse("Mock0Fund009", "지훈 취업 축하 선물", null,
                        FundingCardStatus.FAILED, LocalDate.of(2026, 11, 28), 200_000L, 70_000L,
                        10_000L, DepositStatus.CONFIRMED)));
    }

    @Override
    public PageResponse<ReceivedGiftResponse> listReceived(String memberId, PageQuery query) {
        return page(query, List.of(
                new ReceivedGiftResponse("Mock0Fund003", Instant.parse("2026-12-06T03:00:00Z"),
                        "노이즈캔슬링 무선 헤드폰", null, 1, 7),
                new ReceivedGiftResponse("Mock0Fund010", Instant.parse("2026-11-22T03:00:00Z"),
                        "35mm 자동 필름 카메라", IMAGE_BASE + "mock-fund-010.jpg", 2, 10),
                new ReceivedGiftResponse("Mock0Fund011", Instant.parse("2026-10-03T03:00:00Z"),
                        "무드 조명 스탠드", null, 1, 5)));
    }

    private static <T> PageResponse<T> page(PageQuery query, List<T> all) {
        return PageResponse.of(all.stream().skip(query.offset()).limit(query.size()).toList(), query, all.size());
    }

    private LocalDate daysFromToday(int days) {
        return LocalDate.now(clock.withZone(CommonConfig.KST)).plusDays(days);
    }
}
