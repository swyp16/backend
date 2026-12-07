package kr.moadream.funding.domain;

import java.util.Objects;

/**
 * 예금주를 확인한 계좌. 펀딩을 열 때 이 기록에서 계좌와 예금주를 가져온다. 예금주는 조회한 값만 쓰고 사용자가 고칠 수 없다.
 *
 * @param memberId      조회한 회원
 * @param bankCode      은행 코드 3자리(금융결제원)
 * @param accountNumber 계좌번호. 숫자만 8~16자리
 * @param holderName    조회된 예금주 이름
 */
public record AccountHolderLookup(String memberId, String bankCode, String accountNumber, String holderName) {

    public AccountHolderLookup {
        Objects.requireNonNull(memberId, "memberId");
        if (bankCode == null || !bankCode.matches("[0-9]{3}")) {
            throw new IllegalArgumentException("은행 코드는 숫자 3자리입니다.");
        }
        if (accountNumber == null || !accountNumber.matches("[0-9]{8,16}")) {
            throw new IllegalArgumentException("계좌번호는 숫자 8~16자리입니다.");
        }
        if (holderName == null || holderName.isBlank() || holderName.length() > 50) {
            throw new IllegalArgumentException("예금주 이름은 1~50자입니다.");
        }
    }

    /** 계좌번호와 예금주 이름은 로그에 남기지 않는다. */
    @Override
    public String toString() {
        return "AccountHolderLookup[memberId=" + memberId + ", bankCode=" + bankCode
                + ", accountNumber=***, holderName=***]";
    }
}
