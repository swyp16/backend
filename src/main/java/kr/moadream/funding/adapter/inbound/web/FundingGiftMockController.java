package kr.moadream.funding.adapter.inbound.web;

import java.util.List;
import kr.moadream.common.NotFoundException;
import kr.moadream.funding.adapter.inbound.web.FundingGiftResponse.GiftItem;
import kr.moadream.funding.adapter.inbound.web.FundingGiftResponse.GiftResult;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/**
 * 정해진 토큰으로 화면 분기를 보여 준다. 001 은 내 활동 받은 선물 mock 의 Mock0Fund010(상품 2개),
 * 002 는 Mock0Fund003(내 위시 펀딩)과 같은 선물이다.
 */
@RestController
@Profile("mock")
class FundingGiftMockController implements FundingGiftApi {

    private static final String IMAGE_BASE = "https://example.com/images/products/";

    @Override
    public FundingGiftResponse reveal(String giftToken) {
        return switch (giftToken) {
            case "mock-gift-token-001" -> new FundingGiftResponse(GiftResult.REVEALED, "이서연", 10,
                    new GiftItem("35mm 자동 필름 카메라", "예시몰", IMAGE_BASE + "mock-fund-010.jpg"),
                    List.of("필름 3롤 세트"), "김유나");
            case "mock-gift-token-002" -> new FundingGiftResponse(GiftResult.REVEALED, "김유나", 7,
                    new GiftItem("노이즈캔슬링 무선 헤드폰", "예시몰", null),
                    List.of(), "김유나");
            case "mock-gift-token-wait" -> new FundingGiftResponse(GiftResult.NOT_READY, null, 0,
                    null, List.of(), null);
            default -> throw new NotFoundException();
        };
    }
}
