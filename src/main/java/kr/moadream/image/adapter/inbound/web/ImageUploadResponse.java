package kr.moadream.image.adapter.inbound.web;

import kr.moadream.image.application.port.inbound.UploadedImage;

/**
 * 올린 이미지.
 *
 * @param imageKey 위시 상품을 담거나 고칠 때 그대로 보낸다
 * @param imageUrl imageKey 의 주소. 화면 표시용
 */
public record ImageUploadResponse(String imageKey, String imageUrl) {

    static ImageUploadResponse from(UploadedImage image) {
        return new ImageUploadResponse(image.key(), image.url());
    }
}
