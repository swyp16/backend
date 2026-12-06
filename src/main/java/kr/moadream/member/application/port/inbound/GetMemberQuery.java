package kr.moadream.member.application.port.inbound;

public interface GetMemberQuery {

    MemberProfile getMe(String memberId);
}
