package kr.moadream.mail.application.port.inbound;

/** 다른 도메인이 메일을 보낼 때 부른다(ADR 0039). */
public interface SendMailUseCase {

    /**
     * 메일 발송을 맡긴다. 바로 돌아오고, 실제 발송은 부른 쪽 트랜잭션이 커밋된 뒤 다른 스레드에서 한다.
     * 트랜잭션이 롤백되면 보내지 않는다. 트랜잭션 밖에서 부르면 바로 보낸다.
     * 발송이 실패해도 예외를 던지지 않고 다시 보내지도 않는다. 실패는 로그에만 남는다.
     */
    void send(Mail mail);
}
