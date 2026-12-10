package kr.moadream.member.application.port.outbound;

import kr.moadream.member.domain.Member;
import kr.moadream.member.domain.MemberName;

public interface SaveMemberPort {

    /** ID가 없는 새 회원을 저장하고, ID가 정해진 회원을 돌려준다. */
    Member saveNew(Member member);

    void updateName(String id, MemberName name);

    /** 탈퇴로 바뀐 값(이름, 이메일, 소셜 계정 연결, 탈퇴 시각)을 저장한다. */
    void saveWithdrawal(Member member);
}
