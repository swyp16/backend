package kr.moadream.funding.application.port.outbound;

import java.util.Optional;
import kr.moadream.funding.domain.FundingType;

/** 펀딩 입장에 필요한 저장 데이터를 조회한다. */
public interface LoadFundingEntryPort {

    Optional<FundingEntrySnapshot> findById(String fundingId);

    Optional<AccessTarget> findAccessTarget(String fundingId);

    /** code 는 대문자로 바꾼 6자리다. 참여코드는 펀딩마다 하나이고 겹치지 않는다(unique). */
    Optional<FundingEntrySnapshot> findByParticipationCode(String code);

    record AccessTarget(String id, String ownerId, FundingType type) {
    }
}
