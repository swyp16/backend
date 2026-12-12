package kr.moadream.funding.application.port.inbound;

public interface SubmitParticipationCodeUseCase {

    /**
     * 참여코드를 확인한다. 맞히면 친구 몰래 펀딩의 접근 권한을 남기고 열 화면을 준다.
     *
     * @param linkFundingId 공유 링크에서 A04로 왔으면 그 펀딩 ID. 코드가 이 펀딩의 것이 아니면 틀린 코드다. 없으면 null
     * @throws ParticipationCodeInvalidException 형식이 틀렸거나 맞는 펀딩이 없을 때
     * @throws ParticipationCodeLockedException  오입력이 쌓여 잠겼을 때. 잠긴 동안은 코드를 보지 않는다
     * @throws kr.moadream.member.application.port.inbound.MemberNotFoundException 탈퇴한 회원일 때
     */
    CodeEntryView submit(String memberId, String code, String linkFundingId);
}
