package kr.moadream.image.application.port.inbound;

public interface GetImageUrlQuery {

    /** 화면에서 이미지를 불러올 주소. */
    String url(String key);
}
