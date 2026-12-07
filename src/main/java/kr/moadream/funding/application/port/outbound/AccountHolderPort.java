package kr.moadream.funding.application.port.outbound;

import kr.moadream.funding.domain.AccountHolderResult;

/**
 * 은행·계좌번호로 예금주를 조회한다. 실패도 예외가 아니라 결과로 돌려준다.
 */
public interface AccountHolderPort {

    Outcome lookup(String bankCode, String accountNumber);

    /**
     * @param holderName {@link AccountHolderResult#VERIFIED}일 때만 있다
     */
    record Outcome(AccountHolderResult result, String holderName) {

        public static Outcome verified(String holderName) {
            return new Outcome(AccountHolderResult.VERIFIED, holderName);
        }

        public static Outcome notFound() {
            return new Outcome(AccountHolderResult.NOT_FOUND, null);
        }

        public static Outcome unavailable() {
            return new Outcome(AccountHolderResult.UNAVAILABLE, null);
        }

        /** 예금주 이름은 로그에 남기지 않는다. */
        @Override
        public String toString() {
            return "Outcome[result=" + result + ", holderName=" + (holderName == null ? "null" : "***") + "]";
        }
    }
}
