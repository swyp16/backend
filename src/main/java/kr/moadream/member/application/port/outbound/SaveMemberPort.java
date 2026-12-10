package kr.moadream.member.application.port.outbound;

import kr.moadream.member.domain.Member;
import kr.moadream.member.domain.MemberName;

public interface SaveMemberPort {

    /** ID가 없는 새 회원을 저장하고, ID가 정해진 회원을 돌려준다. */
    Member saveNew(Member member);

    void updateName(String id, MemberName name);
}
