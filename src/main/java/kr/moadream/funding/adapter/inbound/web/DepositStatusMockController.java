package kr.moadream.funding.adapter.inbound.web;

import java.util.List;
import kr.moadream.common.NotFoundException;
import kr.moadream.funding.adapter.inbound.web.FundingCollectionMockData.Funding;
import kr.moadream.funding.application.port.inbound.DepositStatusChangeNotAllowedException;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;
import kr.moadream.funding.domain.FundingStatus;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** 모금 현황 mock 의 참여 내역에서 한 건만 바꿨다고 보고 계산한다. 저장하지 않으므로 다음 요청은 처음 값에서 시작한다. */
@RestController
@Profile("mock")
class DepositStatusMockController implements DepositStatusApi {

    @Override
    public ChangeDepositStatusResponse change(String memberId, String fundingId, String participationId,
            ChangeDepositStatusRequest request) {
        Funding funding = FundingCollectionMockData.FUNDINGS.get(fundingId);
        if (funding == null) {
            throw new NotFoundException();
        }
        CollectionParticipationResponse target = funding.participations().stream()
                .filter(row -> row.participationId().equals(participationId))
                .findFirst().orElseThrow(NotFoundException::new);
        DepositStatus changed = DepositStatus.valueOf(request.depositStatus().name());
        if (target.depositStatus() != changed && !allowed(target.depositStatus(), changed)) {
            throw new DepositStatusChangeNotAllowedException();
        }

        List<CollectionParticipationResponse> after = funding.participations().stream()
                .map(row -> row == target ? new CollectionParticipationResponse(row.participationId(),
                        row.participantName(), row.notifiedAt(), row.notifiedAmount(), changed) : row)
                .toList();
        long confirmedAmount = sum(after, DepositStatus.CONFIRMED);
        FundingStatus status = funding.status() == FundingStatus.IN_PROGRESS
                && confirmedAmount >= funding.goalAmount() ? FundingStatus.ACHIEVED : funding.status();
        return new ChangeDepositStatusResponse(participationId, target.participantName(), changed, confirmedAmount,
                confirmedAmount * 100 / funding.goalAmount(),
                after.stream().filter(row -> row.depositStatus() == DepositStatus.PENDING).count(),
                sum(after, DepositStatus.PENDING),
                after.stream().filter(row -> row.depositStatus() == DepositStatus.CONFIRMED).count(), status);
    }

    private static boolean allowed(DepositStatus from, DepositStatus to) {
        return from == DepositStatus.PENDING || (from == DepositStatus.UNPAID && to == DepositStatus.CONFIRMED);
    }

    private static long sum(List<CollectionParticipationResponse> rows, DepositStatus status) {
        return rows.stream().filter(row -> row.depositStatus() == status)
                .mapToLong(CollectionParticipationResponse::notifiedAmount).sum();
    }
}
