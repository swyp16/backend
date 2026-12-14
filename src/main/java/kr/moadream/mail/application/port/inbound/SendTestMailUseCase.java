package kr.moadream.mail.application.port.inbound;

/** 운영자가 메일 설정(키, 도메인 인증)이 되는지 확인할 때 쓴다. */
public interface SendTestMailUseCase {

    /** 테스트 메일 한 통을 그 자리에서 보내고 결과를 돌려준다. 실패해도 예외를 던지지 않는다. */
    Result sendTest(String to);

    enum Outcome {
        /** 메일 서버에 넘겼다. 도착 여부는 메일함에서 확인한다. */
        SENT,
        /** 설정 때문에 보내지 않았다. 실제로 보내지 않는 환경이거나 허용한 주소가 아니다. */
        SKIPPED,
        /** 메일 서버가 거절했거나 접속하지 못했다. */
        FAILED
    }

    /**
     * @param error  실패했을 때의 예외 종류. 그 밖에는 null
     * @param detail 실패했을 때 메일 서버가 준 메시지. 받는 주소는 가린다. 그 밖에는 null
     */
    record Result(Outcome outcome, String error, String detail) {
    }
}
