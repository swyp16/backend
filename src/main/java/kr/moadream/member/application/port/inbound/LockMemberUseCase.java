package kr.moadream.member.application.port.inbound;

public interface LockMemberUseCase {

    /** 회원 행을 트랜잭션 끝까지 잠그고, 활동 중인 회원인지 돌려준다. */
    boolean lockActive(String memberId);
}
