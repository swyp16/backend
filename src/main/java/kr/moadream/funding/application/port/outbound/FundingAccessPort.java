package kr.moadream.funding.application.port.outbound;

/** 친구 몰래 펀딩의 회원별 열람 권한을 관리한다. */
public interface FundingAccessPort {

    boolean hasAccess(String memberId, String fundingId);

    /** 활성 회원 행을 잠근 트랜잭션에서 호출한다. 이미 권한이 있으면 기존 행을 유지한다. */
    void grant(String memberId, String fundingId);

    void deleteAllOfMember(String memberId);
}
