package kr.moadream.funding.adapter.inbound.web;

import java.time.Clock;
import java.time.LocalDate;
import kr.moadream.common.CommonConfig;
import kr.moadream.common.NotFoundException;
import kr.moadream.funding.application.port.inbound.FundingOpeningException;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Command;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Result;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class FundingOpeningMockController implements FundingOpeningApi {

    /** 새로 연 펀딩. 입장 mock(FundingEntryMockController)이 같은 ID와 코드로 개설자(OWNER) 화면을 준다. */
    static final String OPENED_MY_WISH_ID = "Mock0Fund013";
    static final String OPENED_MY_WISH_CODE = "MOA004";
    static final String OPENED_SURPRISE_ID = "Mock0Fund014";
    static final String OPENED_SURPRISE_CODE = "MOA005";

    private final Clock clock;

    FundingOpeningMockController(Clock clock) {
        this.clock = clock;
    }

    @Override
    public OpenFundingResponse open(String memberId, OpenFundingRequest request) {
        if ("MockOpenFail".equals(request.lookupId())) {
            throw FundingOpeningException.failed();
        }
        if (!"V1StGXR8Z5jd".equals(request.lookupId())) {
            throw new NotFoundException();
        }
        Command command = request.toCommand();
        command.validateShape();
        command.validateSchedule(LocalDate.now(clock.withZone(CommonConfig.KST)));
        return switch (request.type()) {
            case MY_WISH -> OpenFundingResponse.from(new Result(OPENED_MY_WISH_ID, OPENED_MY_WISH_CODE, "김유나"));
            case SURPRISE -> {
                command.resolveGoalAmount(command.items());
                yield OpenFundingResponse.from(new Result(OPENED_SURPRISE_ID, OPENED_SURPRISE_CODE,
                        request.recipientName().strip()));
            }
        };
    }
}
