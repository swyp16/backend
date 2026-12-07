package kr.moadream.funding.domain;

/**
 * 예금주 조회 결과.
 */
public enum AccountHolderResult {

    /** 예금주를 확인했다. */
    VERIFIED,

    /** 계좌가 없거나 입금을 받을 수 없는 계좌다(C03-E). */
    NOT_FOUND,

    /** 은행 점검, 연결 오류 등으로 지금은 조회할 수 없다(C03-V2). */
    UNAVAILABLE
}
