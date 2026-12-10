package kr.moadream.image.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

/** 저장소의 남은 공간이 부족해 저장하지 않았다. */
public final class ImageStorageFullException extends ErrorResponseException {

    public ImageStorageFullException() {
        super(HttpStatus.SERVICE_UNAVAILABLE);
        getBody().setDetail("지금은 사진을 저장할 수 없습니다. 잠시 후 다시 시도해 주세요.");
        getBody().setProperty("code", "IMAGE_STORAGE_FULL");
    }
}
