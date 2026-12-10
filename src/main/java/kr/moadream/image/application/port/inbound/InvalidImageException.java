package kr.moadream.image.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public final class InvalidImageException extends ErrorResponseException {

    public InvalidImageException() {
        super(HttpStatus.BAD_REQUEST);
        getBody().setDetail("jpeg·png·webp·gif 이미지만 올릴 수 있습니다.");
        getBody().setProperty("code", "INVALID_IMAGE");
    }
}
