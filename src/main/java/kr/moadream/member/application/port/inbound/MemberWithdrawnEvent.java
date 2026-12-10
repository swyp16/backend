package kr.moadream.member.application.port.inbound;

/** 회원이 탈퇴했다. 탈퇴 트랜잭션 안에서 동기로 발행되므로, 받는 쪽이 실패하면 탈퇴도 취소된다. */
public record MemberWithdrawnEvent(String memberId) {
}
