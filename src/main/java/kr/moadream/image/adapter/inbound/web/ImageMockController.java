package kr.moadream.image.adapter.inbound.web;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 파일과 상관없이 정해진 이미지를 준다. */
@RestController
@Profile("mock")
class ImageMockController implements ImageApi {

    static final ImageUploadResponse UPLOADED =
            new ImageUploadResponse("products/mock.jpg", "https://example.com/images/products/mock.jpg");

    @Override
    public ImageUploadResponse upload(String memberId, MultipartFile file) {
        return UPLOADED;
    }
}
