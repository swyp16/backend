package kr.moadream.funding.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

/** 형식이 틀렸거나, 맞는 펀딩이 없거나, 공유 링크의 펀딩 코드가 아니다. 어느 경우인지 알리지 않는다(A04-E). */
public class ParticipationCodeInvalidException extends ErrorResponseException {

    public ParticipationCodeInvalidException() {
        super(HttpStatus.BAD_REQUEST);
        getBody().setDetail("참여코드가 올바르지 않습니다.");
        getBody().setProperty("code", "PARTICIPATION_CODE_INVALID");
    }
}
