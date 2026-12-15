package kr.moadream.funding.application.port.inbound;

import java.time.Instant;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public final class FundingParticipationException extends ErrorResponseException {

    private FundingParticipationException(String code, String detail) {
        super(HttpStatus.CONFLICT);
        getBody().setProperty("code", code);
        getBody().setDetail(detail);
    }

    public static FundingParticipationException ownFunding() {
        return new FundingParticipationException("OWN_FUNDING_PARTICIPATION_NOT_ALLOWED",
                "개설자는 자신의 펀딩에 참여할 수 없습니다.");
    }

    public static FundingParticipationException closed() {
        return new FundingParticipationException("FUNDING_PARTICIPATION_NOT_ALLOWED", "참여할 수 없는 펀딩입니다.");
    }

    public static FundingParticipationException exceedsLimit(long availableAmount) {
        FundingParticipationException error = new FundingParticipationException("PARTICIPATION_AMOUNT_EXCEEDED",
                "추가 참여 가능 금액을 초과했습니다.");
        error.getBody().setProperty("availableAmount", availableAmount);
        return error;
    }

    public static FundingParticipationException alreadyNotified(String participationId, Instant notifiedAt,
            long notifiedAmount, DepositStatus depositStatus) {
        FundingParticipationException error = new FundingParticipationException("PARTICIPATION_ALREADY_NOTIFIED",
                "송금 알림을 이미 보냈습니다.");
        error.getBody().setProperty("participationId", participationId);
        error.getBody().setProperty("notifiedAt", notifiedAt);
        error.getBody().setProperty("notifiedAmount", notifiedAmount);
        error.getBody().setProperty("depositStatus", depositStatus);
        return error;
    }

    public static FundingParticipationException renotificationNotAllowed() {
        return new FundingParticipationException("PARTICIPATION_RENOTIFICATION_NOT_ALLOWED",
                "미입금 처리된 참여는 다시 알릴 수 없습니다.");
    }
}
