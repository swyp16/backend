package kr.moadream.funding.adapter.inbound.web;

import java.time.Instant;
import java.util.List;
import kr.moadream.common.NotFoundException;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/**
 * mock-gift-token-001 은 선물 공개 mock 의 같은 토큰(메시지 3개), 002 는 메시지가 없는 빈 화면(F04-E)이다.
 * 준비 중 토큰(wait)을 포함한 그 밖의 토큰은 열 수 없어 404 다. 읽음은 저장하지 않고 항상 false 로 준다.
 */
@RestController
@Profile("mock")
class FundingCongratsMockController implements FundingCongratsApi {

    private static final String WITH_MESSAGES = "mock-gift-token-001";
    private static final String WITHOUT_MESSAGES = "mock-gift-token-002";

    private static final List<CongratsMessageResponse> MESSAGES = List.of(
            new CongratsMessageResponse("Mock0Msg0003", "박지훈", "서연아 생일 축하해! 카메라로 예쁜 사진 많이 찍자",
                    "THEME_3", Instant.parse("2026-12-04T09:10:00Z"), false),
            new CongratsMessageResponse("Mock0Msg0002", "탈퇴한 사용자", "항상 응원할게. 생일 축하해",
                    "THEME_2", Instant.parse("2026-12-03T14:30:00Z"), false),
            new CongratsMessageResponse("Mock0Msg0001", "최민호", "갖고 싶던 거 꼭 받길 바라!",
                    "THEME_1", Instant.parse("2026-12-03T05:20:00Z"), false));

    @Override
    public CongratsSummaryResponse summary(String giftToken) {
        if (messagesOf(giftToken).isEmpty()) {
            return new CongratsSummaryResponse(0, List.of());
        }
        return new CongratsSummaryResponse(MESSAGES.size(),
                MESSAGES.stream().map(CongratsMessageResponse::authorName).distinct().toList());
    }

    @Override
    public PageResponse<CongratsMessageResponse> list(String giftToken, String memberId, PageQuery query) {
        List<CongratsMessageResponse> all = messagesOf(giftToken);
        int from = (int) Math.min(query.offset(), all.size());
        int to = Math.min(from + query.size(), all.size());
        return PageResponse.of(all.subList(from, to), query, all.size());
    }

    @Override
    public void markRead(String giftToken, String messageId, String memberId) {
        if (!WITH_MESSAGES.equals(giftToken) || MESSAGES.stream().noneMatch(m -> m.id().equals(messageId))) {
            throw new NotFoundException();
        }
    }

    private static List<CongratsMessageResponse> messagesOf(String giftToken) {
        return switch (giftToken) {
            case WITH_MESSAGES -> MESSAGES;
            case WITHOUT_MESSAGES -> List.of();
            default -> throw new NotFoundException();
        };
    }
}
