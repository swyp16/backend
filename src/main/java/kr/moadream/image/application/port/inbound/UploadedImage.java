package kr.moadream.image.application.port.inbound;

/**
 * 저장한 이미지.
 *
 * @param key 다른 도메인에 저장하는 값
 * @param url 화면에서 이미지를 불러올 주소
 */
public record UploadedImage(String key, String url) {
}
