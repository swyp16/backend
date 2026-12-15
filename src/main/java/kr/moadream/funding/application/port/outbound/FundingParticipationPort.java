package kr.moadream.funding.application.port.outbound;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import kr.moadream.funding.application.port.inbound.FundingParticipationUseCase.TransferGuide;
import kr.moadream.funding.domain.FundingParticipation;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;
import kr.moadream.funding.domain.FundingStatus;

public interface FundingParticipationPort {

    Optional<Target> findFunding(String fundingId);

    Optional<Target> lockFunding(String fundingId);

    TransferGuide transferGuide(String fundingId, long amount);

    List<FundingParticipation> findAll(String fundingId);

    Optional<Notice> findNotice(String fundingId, String memberId);

    Optional<OwnParticipation> findOwnParticipation(String fundingId, String memberId);

    /** 호출 서비스가 회원과 펀딩을 먼저 잠근다. 메시지만 남긴 행은 기존 메시지를 보존한다. */
    Notice saveNotice(String fundingId, String memberId, long amount, String message, Instant notifiedAt);

    record Target(String ownerId, String recipientName, FundingStatus storedStatus, long goalAmount, Instant deadlineAt) {
    }

    record OwnParticipation(Notice notice, Instant createdAt, String message) {
    }

    record Notice(String id, long notifiedAmount, Instant notifiedAt, DepositStatus status, boolean messageWritten) {
    }
}
