package kr.moadream.funding.application.port.inbound;

import kr.moadream.funding.domain.AccountHolderResult;

/**
 * @param holderName 확인됐을 때만 있다
 * @param lookupId   확인됐을 때만 있다. 펀딩을 열 때 이 값을 보낸다
 */
public record AccountHolderLookupView(AccountHolderResult result, String holderName, String lookupId) {

    /** 예금주 이름은 로그에 남기지 않는다. */
    @Override
    public String toString() {
        return "AccountHolderLookupView[result=" + result + ", holderName=" + (holderName == null ? "null" : "***")
                + ", lookupId=" + lookupId + "]";
    }
}
