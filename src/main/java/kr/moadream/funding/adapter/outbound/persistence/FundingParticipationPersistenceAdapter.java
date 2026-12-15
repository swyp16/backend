package kr.moadream.funding.adapter.outbound.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import kr.moadream.funding.application.port.inbound.FundingParticipationUseCase.TransferGuide;
import kr.moadream.funding.application.port.outbound.FundingParticipationPort;
import kr.moadream.funding.domain.FundingParticipation;
import org.springframework.stereotype.Repository;

@Repository
class FundingParticipationPersistenceAdapter implements FundingParticipationPort {

    private final FundingJpaRepository fundings;
    private final FundingParticipationJpaRepository participations;
    private final BankJpaRepository banks;

    FundingParticipationPersistenceAdapter(FundingJpaRepository fundings,
            FundingParticipationJpaRepository participations, BankJpaRepository banks) {
        this.fundings = fundings;
        this.participations = participations;
        this.banks = banks;
    }

    @Override
    public Optional<Target> findFunding(String fundingId) {
        return fundings.findById(fundingId).map(FundingJpaEntity::participationTarget);
    }

    @Override
    public Optional<Target> lockFunding(String fundingId) {
        return fundings.findLockedById(fundingId).map(FundingJpaEntity::participationTarget);
    }

    @Override
    public TransferGuide transferGuide(String fundingId, long amount) {
        FundingJpaEntity funding = fundings.findById(fundingId).orElseThrow();
        String bankName = banks.findByCode(funding.bankCode()).orElseThrow().toDomain().name();
        return funding.transferGuide(bankName, amount);
    }

    @Override
    public List<FundingParticipation> findAll(String fundingId) {
        return participations.findAllByFundingId(fundingId).stream()
                .map(FundingParticipationJpaEntity::progressInput)
                .toList();
    }

    @Override
    public Optional<Notice> findNotice(String fundingId, String memberId) {
        return participations.findByFundingIdAndMemberId(fundingId, memberId)
                .map(FundingParticipationJpaEntity::notice);
    }

    @Override
    public Notice saveNotice(String fundingId, String memberId, long amount, String message, Instant notifiedAt) {
        FundingParticipationJpaEntity row = participations.findByFundingIdAndMemberId(fundingId, memberId)
                .orElseGet(() -> new FundingParticipationJpaEntity(fundingId, memberId));
        row.notifyTransfer(amount, message, notifiedAt);
        return participations.saveAndFlush(row).notice();
    }
}
