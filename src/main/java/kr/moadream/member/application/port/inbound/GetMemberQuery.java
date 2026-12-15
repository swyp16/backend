package kr.moadream.member.application.port.inbound;

public interface GetMemberQuery {

    MemberProfile getMe(String memberId);

    /** 기존 리소스에 표시할 이름에는 탈퇴 처리된 회원의 이름도 포함한다. */
    default String displayName(String memberId) {
        return getMe(memberId).name();
    }
}
