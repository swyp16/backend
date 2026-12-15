package kr.moadream.funding.adapter.inbound.web;

import java.util.Map;
import java.util.Objects;
import kr.moadream.common.Policy;
import kr.moadream.funding.application.port.inbound.ParticipationCodeInvalidException;
import kr.moadream.funding.application.port.inbound.ParticipationCodeLockedException;
import kr.moadream.funding.domain.CodeEntryResult;
import kr.moadream.funding.domain.FundingRole;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.LinkEntryResult;
import kr.moadream.funding.domain.ParticipationCode;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class FundingEntryMockController implements FundingEntryApi {

    private static final Map<String, FundingLinkEntryResponse> LINKS = Map.of(
            "Mock0Fund001", new FundingLinkEntryResponse("Mock0Fund001", LinkEntryResult.DETAIL,
                    FundingRole.OWNER, FundingStatus.IN_PROGRESS),
            "Mock0Fund002", new FundingLinkEntryResponse("Mock0Fund002", LinkEntryResult.DETAIL,
                    FundingRole.GUEST, FundingStatus.IN_PROGRESS),
            "Mock0Fund015", new FundingLinkEntryResponse("Mock0Fund015", LinkEntryResult.DETAIL,
                    FundingRole.GUEST, FundingStatus.IN_PROGRESS),
            "Mock0Fund012", new FundingLinkEntryResponse("Mock0Fund012", LinkEntryResult.PARTICIPATION_CLOSED,
                    FundingRole.GUEST, FundingStatus.PARTICIPATION_CLOSED),
            "Mock0Fund006", new FundingLinkEntryResponse("Mock0Fund006", LinkEntryResult.ENDED_DETAIL,
                    FundingRole.GUEST, FundingStatus.ACHIEVED),
            // 모금 현황 mock 이 공유 링크를 다시 보여 주는 끝난 펀딩이다. mock 회원이 개설자다.
            "Mock0Fund003", endedLink("Mock0Fund003", FundingStatus.ACHIEVED),
            "Mock0Fund004", endedLink("Mock0Fund004", FundingStatus.FAILED),
            "Mock0Fund005", endedLink("Mock0Fund005", FundingStatus.CANCELED),
            FundingOpeningMockController.OPENED_MY_WISH_ID,
            openedLink(FundingOpeningMockController.OPENED_MY_WISH_ID),
            FundingOpeningMockController.OPENED_SURPRISE_ID,
            openedLink(FundingOpeningMockController.OPENED_SURPRISE_ID));

    private static final Map<String, ParticipationCodeResponse> CODES = Map.of(
            // 모금 현황 mock(FundingCollectionMockController)이 다시 보여 주는 Mock0Fund001 의 참여코드다.
            "MOA006", openedCode("Mock0Fund001"),
            "MOA007", endedCode("Mock0Fund003", FundingStatus.ACHIEVED),
            "MOA008", endedCode("Mock0Fund004", FundingStatus.FAILED),
            "MOA009", endedCode("Mock0Fund005", FundingStatus.CANCELED),
            "MOA001", new ParticipationCodeResponse("Mock0Fund002", CodeEntryResult.DETAIL,
                    FundingRole.GUEST, FundingStatus.IN_PROGRESS),
            "MOA002", new ParticipationCodeResponse("Mock0Fund012", CodeEntryResult.PARTICIPATION_CLOSED,
                    FundingRole.GUEST, FundingStatus.PARTICIPATION_CLOSED),
            "MOA003", new ParticipationCodeResponse("Mock0Fund006", CodeEntryResult.CLOSED,
                    FundingRole.GUEST, FundingStatus.ACHIEVED),
            FundingOpeningMockController.OPENED_MY_WISH_CODE,
            openedCode(FundingOpeningMockController.OPENED_MY_WISH_ID),
            FundingOpeningMockController.OPENED_SURPRISE_CODE,
            openedCode(FundingOpeningMockController.OPENED_SURPRISE_ID));

    private static final String LOCKED_CODE = "LOCKED";

    /** 개설 mock 으로 막 연 펀딩. mock 회원이 개설자라 친구 몰래 펀딩도 코드 없이 상세가 열린다. */
    private static FundingLinkEntryResponse openedLink(String fundingId) {
        return new FundingLinkEntryResponse(fundingId, LinkEntryResult.DETAIL, FundingRole.OWNER,
                FundingStatus.IN_PROGRESS);
    }

    private static ParticipationCodeResponse openedCode(String fundingId) {
        return new ParticipationCodeResponse(fundingId, CodeEntryResult.DETAIL, FundingRole.OWNER,
                FundingStatus.IN_PROGRESS);
    }

    /** 내가 연 끝난 펀딩. 링크로는 종료 상세, 참여코드로는 마감 안내다. */
    private static FundingLinkEntryResponse endedLink(String fundingId, FundingStatus status) {
        return new FundingLinkEntryResponse(fundingId, LinkEntryResult.ENDED_DETAIL, FundingRole.OWNER, status);
    }

    private static ParticipationCodeResponse endedCode(String fundingId, FundingStatus status) {
        return new ParticipationCodeResponse(fundingId, CodeEntryResult.CLOSED, FundingRole.OWNER, status);
    }

    @Override
    public FundingLinkEntryResponse enterLink(String memberId, String fundingId) {
        FundingLinkEntryResponse entry = LINKS.get(fundingId);
        return entry != null ? entry
                : new FundingLinkEntryResponse(null, LinkEntryResult.CODE_REQUIRED, null, null);
    }

    @Override
    public ParticipationCodeResponse submitCode(String memberId, ParticipationCodeRequest request) {
        String code = ParticipationCode.normalize(request.code()).orElseThrow(ParticipationCodeInvalidException::new);
        if (code.equals(LOCKED_CODE)) {
            throw new ParticipationCodeLockedException(Policy.PARTICIPATION_CODE_LOCK);
        }
        ParticipationCodeResponse response = CODES.get(code);
        if (response == null
                || (request.fundingId() != null && !Objects.equals(request.fundingId(), response.fundingId()))) {
            throw new ParticipationCodeInvalidException();
        }
        return response;
    }
}
