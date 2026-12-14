package kr.moadream.mail.adapter.inbound.web;

import kr.moadream.mail.application.port.inbound.SendTestMailUseCase.Outcome;
import kr.moadream.mail.application.port.inbound.SendTestMailUseCase.Result;

/**
 * @param result SENT 메일 서버에 넘김, SKIPPED 설정 때문에 보내지 않음, FAILED 메일 서버가 거절했거나 접속 실패
 * @param error  FAILED 일 때의 예외 종류. 그 밖에는 null
 * @param detail FAILED 일 때 메일 서버가 준 메시지(받는 주소는 가림). 그 밖에는 null
 */
record TestMailResponse(Outcome result, String error, String detail) {

    static TestMailResponse from(Result result) {
        return new TestMailResponse(result.outcome(), result.error(), result.detail());
    }
}
