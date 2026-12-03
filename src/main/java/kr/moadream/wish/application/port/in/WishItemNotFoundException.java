package kr.moadream.wish.application.port.in;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class WishItemNotFoundException extends ErrorResponseException {

    public WishItemNotFoundException() {
        super(HttpStatus.NOT_FOUND);
        getBody().setDetail("위시리스트에 없는 상품입니다.");
        getBody().setProperty("code", "WISH_ITEM_NOT_FOUND");
    }
}
