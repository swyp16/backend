package kr.moadream.member.application.port.in;

public interface GetMemberQuery {

    MemberProfile getMe(String memberId);
}
