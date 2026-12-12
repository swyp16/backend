package kr.moadream.funding.application.port.outbound;

import kr.moadream.funding.domain.ParticipationCodeAttempt;

/** 회원별 참여코드 오입력 상태. 부르는 쪽이 회원 행을 잠근 트랜잭션 안에서 읽고 쓴다. */
public interface ParticipationCodeAttemptPort {

    /** 기록이 없으면 ParticipationCodeAttempt.NONE 이다. */
    ParticipationCodeAttempt load(String memberId);

    void save(String memberId, ParticipationCodeAttempt attempt);

    void deleteAllOfMember(String memberId);
}
