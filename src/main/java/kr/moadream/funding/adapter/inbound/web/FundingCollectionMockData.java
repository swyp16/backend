package kr.moadream.funding.adapter.inbound.web;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import kr.moadream.common.Policy;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;
import kr.moadream.funding.domain.FundingStatus;

/**
 * 모금 현황 mock 의 고정 데이터. mock 회원이 연 펀딩(내 활동 mock 의 개설 목록, 개설 mock 이 준 펀딩)과 같은 값이다.
 * 참여 내역은 송금 알림 시각 내림차순으로 적는다.
 */
final class FundingCollectionMockData {

    /**
     * @param daysToEnd 진행 중 펀딩의 마감일까지 남은 날 수. 끝난 펀딩은 null 이고 endDate 를 쓴다
     */
    record Funding(String id, String title, FundingStatus status, Integer daysToEnd, LocalDate endDate,
            long goalAmount, int remainingExtensionCount, String participationCode,
            List<CollectionParticipationResponse> participations) {
    }

    static final Map<String, Funding> FUNDINGS = Map.of(
            "Mock0Fund001", new Funding("Mock0Fund001", "지윤 생일 선물", FundingStatus.IN_PROGRESS, 4, null,
                    189_000L, Policy.FUNDING_EXTENSION_MAX_COUNT, "MOA006", List.of(
                    row("Mock0Part001", "박서준", "2026-12-10T09:20:00Z", 30_000L, DepositStatus.PENDING),
                    row("Mock0Part002", "이하늘", "2026-12-09T13:05:00Z", 20_000L, DepositStatus.PENDING),
                    row("Mock0Part003", "최민지", "2026-12-08T02:40:00Z", 50_000L, DepositStatus.CONFIRMED),
                    row("Mock0Part004", "오세훈", "2026-12-07T11:00:00Z", 0L, DepositStatus.MESSAGE_ONLY),
                    row("Mock0Part005", "한지민", "2026-12-06T23:15:00Z", 10_000L, DepositStatus.UNPAID),
                    row("Mock0Part006", "정우성", "2026-12-05T04:30:00Z", 37_000L, DepositStatus.CONFIRMED))),
            FundingOpeningMockController.OPENED_MY_WISH_ID, new Funding(
                    FundingOpeningMockController.OPENED_MY_WISH_ID, "내 위시 · 무선 이어폰",
                    FundingStatus.IN_PROGRESS, 2, null, 159_000L, 1,
                    FundingOpeningMockController.OPENED_MY_WISH_CODE, List.of()),
            FundingOpeningMockController.OPENED_SURPRISE_ID, new Funding(
                    FundingOpeningMockController.OPENED_SURPRISE_ID, "친구 생일 선물",
                    FundingStatus.IN_PROGRESS, 10, null, 100_000L, 0,
                    FundingOpeningMockController.OPENED_SURPRISE_CODE, List.of()),
            "Mock0Fund003", new Funding("Mock0Fund003", "내 생일 위시 · 무선 헤드폰", FundingStatus.ACHIEVED, null,
                    LocalDate.of(2026, 12, 5), 389_000L, Policy.FUNDING_EXTENSION_MAX_COUNT, "MOA007", List.of(
                    row("Mock0Part007", "김도윤", "2026-12-03T08:10:00Z", 200_000L, DepositStatus.CONFIRMED),
                    row("Mock0Part008", "이서아", "2026-12-01T05:45:00Z", 189_000L, DepositStatus.CONFIRMED))),
            "Mock0Fund004", new Funding("Mock0Fund004", "동아리 선배 졸업 선물", FundingStatus.FAILED, null,
                    LocalDate.of(2026, 11, 30), 300_000L, 0, "MOA008", List.of(
                    row("Mock0Part009", "윤지호", "2026-11-29T12:30:00Z", 30_000L, DepositStatus.PENDING),
                    row("Mock0Part010", "박지호", "2026-11-20T03:00:00Z", 120_000L, DepositStatus.CONFIRMED))),
            "Mock0Fund005", new Funding("Mock0Fund005", "팀장님 출산 선물", FundingStatus.CANCELED, null,
                    LocalDate.of(2026, 11, 25), 200_000L, Policy.FUNDING_EXTENSION_MAX_COUNT, "MOA009", List.of(
                    row("Mock0Part011", "최유진", "2026-11-18T07:20:00Z", 50_000L, DepositStatus.CONFIRMED))));

    private FundingCollectionMockData() {
    }

    private static CollectionParticipationResponse row(String id, String name, String notifiedAt, long amount,
            DepositStatus status) {
        return new CollectionParticipationResponse(id, name, Instant.parse(notifiedAt), amount, status);
    }
}
