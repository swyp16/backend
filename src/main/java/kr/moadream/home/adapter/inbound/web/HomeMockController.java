package kr.moadream.home.adapter.inbound.web;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import kr.moadream.common.CommonConfig;
import kr.moadream.home.adapter.inbound.web.HomeFundingResponse.Role;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** 내가 연 펀딩과 참여한 펀딩 하나씩(마감 D-4, D-8), 위시리스트 mock 의 최근 상품 세 개를 준다. */
@RestController
@Profile("mock")
class HomeMockController implements HomeApi {

    private final Clock clock;

    HomeMockController(Clock clock) {
        this.clock = clock;
    }

    @Override
    public HomeResponse summary(String memberId) {
        LocalDate today = LocalDate.now(clock.withZone(CommonConfig.KST));
        return new HomeResponse(
                List.of(
                        new HomeFundingResponse("Mock0Fund001", Role.OPENER, "지윤 생일 선물", 189_000L, 87_000L,
                                30_000L, today.plusDays(4), "https://example.com/images/products/mock-fund-001.jpg"),
                        new HomeFundingResponse("Mock0Fund002", Role.PARTICIPANT, "민호의 캠핑 의자", 120_000L,
                                86_000L, 30_000L, today.plusDays(8),
                                "https://example.com/images/products/mock-fund-002.jpg")),
                List.of(
                        new HomeWishItemResponse("Mock0Wish002", "노이즈캔슬링 무선 헤드폰", 389_000L, null),
                        new HomeWishItemResponse("Mock0Wish004", "핸드드립 커피 입문 세트", 68_000L, null),
                        new HomeWishItemResponse("Mock0Wish005", "워싱 리넨 침구 세트", 149_000L, null)));
    }
}
