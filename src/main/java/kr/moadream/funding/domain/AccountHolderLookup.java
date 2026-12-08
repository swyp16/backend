package kr.moadream.funding.domain;

import java.util.Objects;

/**
 * 예금주를 확인한 계좌. 펀딩을 열 때 이 기록에서 계좌와 예금주를 가져온다. 예금주는 조회한 값만 쓰고 사용자가 고칠 수 없다.
 *
 * @param memberId      조회한 회원
 * @param bankCode      은행 코드 3자리(금융결제원)
 * @param accountNumber 계좌번호. 숫자만 8~16자리
 * @param holderName    조회된 예금주 이름. 50자까지
 */
public record AccountHolderLookup(String memberId, String bankCode, String accountNumber, String holderName) {

    /** 암호화한 컬럼에 들어가는 길이다(평문 UTF-8 150바이트, ADR 0026). */
    public static final int MAX_HOLDER_NAME = 50;

    public AccountHolderLookup {
        Objects.requireNonNull(memberId, "memberId");
        if (bankCode == null || !bankCode.matches("[0-9]{3}")) {
            throw new IllegalArgumentException("은행 코드는 숫자 3자리입니다.");
        }
        if (accountNumber == null || !accountNumber.matches("[0-9]{8,16}")) {
            throw new IllegalArgumentException("계좌번호는 숫자 8~16자리입니다.");
        }
        if (holderName == null || holderName.isBlank() || holderName.length() > MAX_HOLDER_NAME) {
            throw new IllegalArgumentException("예금주 이름은 1~50자입니다.");
        }
    }

    /**
     * 조회된 예금주 이름을 저장할 수 있는 길이로 맞춘다. 긴 이름은 앞 50자만 남긴다.
     * 은행도 긴 이름을 잘라서 주므로 예금주는 앞부분이 맞는지로 확인한다.
     * 두 칸을 쓰는 글자(서로게이트 쌍)가 경계에 걸리면 그 글자는 통째로 뺀다. 반쪽만 남으면 저장할 때 글자가 깨진다.
     */
    public static String fitHolderName(String holderName) {
        if (holderName.length() <= MAX_HOLDER_NAME) {
            return holderName;
        }
        int end = Character.isHighSurrogate(holderName.charAt(MAX_HOLDER_NAME - 1))
                ? MAX_HOLDER_NAME - 1 : MAX_HOLDER_NAME;
        return holderName.substring(0, end);
    }

    /** 계좌번호와 예금주 이름은 로그에 남기지 않는다. */
    @Override
    public String toString() {
        return "AccountHolderLookup[memberId=" + memberId + ", bankCode=" + bankCode
                + ", accountNumber=***, holderName=***]";
    }
}
