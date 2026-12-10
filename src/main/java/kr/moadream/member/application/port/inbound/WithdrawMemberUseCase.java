package kr.moadream.member.application.port.inbound;

public interface WithdrawMemberUseCase {

    /**
     * 회원을 탈퇴시킨다. 이름을 '탈퇴한 사용자'로 바꾸고 이메일과 소셜 계정 연결을 지운 뒤 탈퇴 시각을 남기고,
     * 같은 트랜잭션에서 {@link MemberWithdrawnEvent}를 발행한다. 이미 탈퇴한 회원이면 아무것도 하지 않는다.
     * 없는 회원이면 404(MEMBER_NOT_FOUND)다.
     */
    void withdraw(String memberId);
}
