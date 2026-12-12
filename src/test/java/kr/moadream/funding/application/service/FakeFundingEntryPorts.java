package kr.moadream.funding.application.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import kr.moadream.funding.application.port.outbound.FundingAccessPort;
import kr.moadream.funding.application.port.outbound.FundingEntrySnapshot;
import kr.moadream.funding.application.port.outbound.LoadFundingEntryPort;
import kr.moadream.funding.domain.FundingParticipation;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;

/** 14-58 펀딩 저장 구조 대신 쓰는 메모리 포트. 포트 계약(코드는 대문자, 권한 부여는 멱등)을 그대로 따른다. */
final class FakeFundingEntryPorts implements LoadFundingEntryPort, FundingAccessPort {

    private final Map<String, FundingEntrySnapshot> byId = new ConcurrentHashMap<>();
    private final Map<String, String> idByCode = new ConcurrentHashMap<>();
    private final Set<String> accesses = ConcurrentHashMap.newKeySet();

    void add(FundingEntrySnapshot funding, String code) {
        byId.put(funding.id(), funding);
        idByCode.put(code, funding.id());
    }

    static FundingEntrySnapshot funding(String id, String ownerId, FundingType type, FundingStatus storedStatus,
            LocalDate endDate, FundingParticipation... participations) {
        return new FundingEntrySnapshot(id, ownerId, type, storedStatus, 100_000, endDate, List.of(participations));
    }

    @Override
    public Optional<FundingEntrySnapshot> findById(String fundingId) {
        return Optional.ofNullable(byId.get(fundingId));
    }

    @Override
    public Optional<FundingEntrySnapshot> findByParticipationCode(String code) {
        return Optional.ofNullable(idByCode.get(code)).map(byId::get);
    }

    @Override
    public boolean hasAccess(String memberId, String fundingId) {
        return accesses.contains(memberId + "/" + fundingId);
    }

    @Override
    public void grant(String memberId, String fundingId) {
        accesses.add(memberId + "/" + fundingId);
    }

    Set<String> accesses() {
        return Set.copyOf(accesses);
    }
}
