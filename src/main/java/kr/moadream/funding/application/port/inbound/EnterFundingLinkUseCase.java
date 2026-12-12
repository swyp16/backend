package kr.moadream.funding.application.port.inbound;

public interface EnterFundingLinkUseCase {

    /**
     * 공유 링크(/f/{fundingId})로 들어온 로그인 회원이 열 화면을 정한다.
     * 없는 펀딩과 볼 권한이 없는 친구 몰래 펀딩은 똑같이 CODE_REQUIRED 다.
     */
    LinkEntryView enter(String memberId, String fundingId);
}
