package kr.moadream.member.application.port.outbound;

import kr.moadream.member.domain.Member;

public interface SaveMemberPort {

    /** ID가 없는 새 회원을 저장하고, ID가 정해진 회원을 돌려준다. */
    Member saveNew(Member member);
}
