package kr.moadream.funding.adapter.outbound.persistence;

import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import kr.moadream.common.CommonConfig;
import kr.moadream.common.crypto.EncryptedStringConverter;
import kr.moadream.common.persistence.BaseEntity;
import kr.moadream.funding.application.port.inbound.FundingParticipationUseCase.TransferGuide;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Result;
import kr.moadream.funding.application.port.inbound.ReadAdminFundingUseCase.Item;
import kr.moadream.funding.application.port.outbound.AdminFundingPort;
import kr.moadream.funding.application.port.outbound.FundingCancellationPort.Target;
import kr.moadream.funding.application.port.outbound.FundingExtensionPort;
import kr.moadream.funding.application.port.outbound.FundingOpeningPort.Draft;
import kr.moadream.funding.application.port.outbound.FundingOpeningPort.Opened;
import kr.moadream.funding.application.port.outbound.FundingParticipationPort;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;

@Entity
@Table(name = "fundings")
class FundingJpaEntity extends BaseEntity {

    private String ownerId;
    private String lookupId;
    private String requestFingerprint;
    @Enumerated(EnumType.STRING)
    private FundingType type;
    @Enumerated(EnumType.STRING)
    private FundingStatus status;
    private String recipientName;
    private long goalAmount;
    private LocalDate endDate;
    private Instant deadlineAt;
    private String bankCode;
    @Convert(converter = EncryptedStringConverter.class)
    private String accountNumber;
    @Convert(converter = EncryptedStringConverter.class)
    private String holderName;
    private String participationCode;
    private String giftToken;
    private Instant canceledAt;
    private int extensionCount;

    protected FundingJpaEntity() {
    }

    FundingJpaEntity(Draft draft) {
        ownerId = draft.ownerId();
        lookupId = draft.lookupId();
        requestFingerprint = draft.requestFingerprint();
        type = draft.type();
        status = FundingStatus.IN_PROGRESS;
        recipientName = draft.recipientName();
        goalAmount = draft.goalAmount();
        endDate = draft.endDate();
        deadlineAt = draft.deadlineAt();
        bankCode = draft.account().bankCode();
        accountNumber = draft.account().accountNumber();
        holderName = draft.account().holderName();
        participationCode = draft.participationCode();
        giftToken = draft.giftToken();
    }

    Opened opened() {
        return new Opened(requestFingerprint, result());
    }

    Result result() {
        return new Result(getId(), participationCode, recipientName);
    }

    FundingParticipationPort.Target participationTarget() {
        return new FundingParticipationPort.Target(ownerId, recipientName, status, goalAmount, deadlineAt);
    }

    String bankCode() {
        return bankCode;
    }

    TransferGuide transferGuide(String bankName, long amount) {
        return new TransferGuide(bankCode, bankName, accountNumber, holderName, amount);
    }

    Target cancellationTarget() {
        return new Target(ownerId, status, goalAmount, deadlineAt, canceledAt);
    }

    void cancel(Instant now) {
        status = FundingStatus.CANCELED;
        canceledAt = now;
    }

    FundingExtensionPort.Target extensionTarget() {
        return new FundingExtensionPort.Target(ownerId, status, goalAmount, endDate, deadlineAt, extensionCount,
                getCreatedAt().atZone(CommonConfig.KST).toLocalDate());
    }

    void extend(LocalDate newEndDate, Instant newDeadlineAt) {
        endDate = newEndDate;
        deadlineAt = newDeadlineAt;
        extensionCount++;
    }

    AdminFundingPort.StoredDetail adminDetail(List<Item> items) {
        return new AdminFundingPort.StoredDetail(
                new AdminFundingPort.Stored(getId(), type, status, recipientName, ownerId, goalAmount, endDate,
                        deadlineAt, getCreatedAt()),
                extensionCount, canceledAt, participationCode, bankCode, accountNumber, holderName, items);
    }
}
