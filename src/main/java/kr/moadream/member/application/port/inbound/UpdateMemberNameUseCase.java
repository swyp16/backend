package kr.moadream.member.application.port.inbound;

public interface UpdateMemberNameUseCase {

    /** 프로필 이름만 바꾼다. 탈퇴했거나 없는 회원이면 404다. */
    MemberProfile updateName(String memberId, String name);
}
