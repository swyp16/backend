package kr.moadream.funding.domain;

/** 펀딩에서 요청한 회원의 역할. OWNER 는 모금 현황(D01)으로 갈 수 있다. */
public enum FundingRole {
    OWNER,
    GUEST
}
