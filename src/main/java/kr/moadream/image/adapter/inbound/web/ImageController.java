package kr.moadream.image.adapter.inbound.web;

import java.io.IOException;
import kr.moadream.image.application.port.inbound.UploadImageUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@Profile("!mock")
class ImageController implements ImageApi {

    private final UploadImageUseCase uploadImage;

    ImageController(UploadImageUseCase uploadImage) {
        this.uploadImage = uploadImage;
    }

    @Override
    public ImageUploadResponse upload(String memberId, MultipartFile file) throws IOException {
        return ImageUploadResponse.from(uploadImage.upload(memberId, file.getBytes()));
    }
}
