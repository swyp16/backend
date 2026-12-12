package kr.moadream.funding.application.port.outbound;

/**
 * 친구 몰래 펀딩의 회원별 접근 권한. 참여 내역과 따로 남긴다. 14-58 펀딩 테이블이 생기면 구현한다(아직 구현이 없다).
 */
public interface FundingAccessPort {

    boolean hasAccess(String memberId, String fundingId);

    /** 이미 있으면 아무것도 하지 않는다. 동시에 불려도 한 행만 남는다. */
    void grant(String memberId, String fundingId);
}
