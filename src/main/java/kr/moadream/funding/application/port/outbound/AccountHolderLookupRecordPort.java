package kr.moadream.funding.application.port.outbound;

import java.time.Instant;
import kr.moadream.funding.domain.AccountHolderLookup;

/**
 * 예금주 조회 기록. 확인된 조회와 계좌 없음 조회를 남긴다. 조회 불가는 남기지 않는다.
 */
public interface AccountHolderLookupRecordPort {

    /**
     * @return 저장한 조회 기록의 ID
     */
    String saveVerified(AccountHolderLookup lookup);

    /** 계좌 없음은 횟수만 세면 되므로 계좌번호를 남기지 않는다. */
    void saveNotFound(String memberId, String bankCode);

    /** {@code since}부터 지금까지 이 회원이 남긴 조회 기록 수. */
    long countSince(String memberId, Instant since);
}
