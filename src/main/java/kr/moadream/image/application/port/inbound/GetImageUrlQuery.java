package kr.moadream.image.application.port.inbound;

import kr.moadream.image.domain.ImageKey;

public interface GetImageUrlQuery {

    /** 이미지 key 형식. 요청 검증({@code @Pattern})에 쓴다. */
    String KEY_REGEX = ImageKey.REGEX;

    /** 화면에서 이미지를 불러올 주소. */
    String url(String key);
}
