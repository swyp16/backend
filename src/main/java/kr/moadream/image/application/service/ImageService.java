package kr.moadream.image.application.service;

import kr.moadream.image.application.port.in.GetImageUrlQuery;
import kr.moadream.image.application.port.in.InvalidImageException;
import kr.moadream.image.application.port.in.StoreImageUseCase;
import kr.moadream.image.application.port.in.UploadImageUseCase;
import kr.moadream.image.application.port.in.UploadedImage;
import kr.moadream.image.application.port.out.ImageStoragePort;
import kr.moadream.image.domain.ImageFile;
import kr.moadream.image.domain.ImageKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class ImageService implements StoreImageUseCase, UploadImageUseCase, GetImageUrlQuery {

    private static final Logger log = LoggerFactory.getLogger(ImageService.class);
    private static final String UPLOAD_FOLDER = "products";

    private final ImageStoragePort storage;

    ImageService(ImageStoragePort storage) {
        this.storage = storage;
    }

    @Override
    public String store(String folder, String contentType, byte[] content) {
        return save(folder, new ImageFile(contentType, content)).value();
    }

    @Override
    public UploadedImage upload(String memberId, byte[] content) {
        ImageFile file;
        try {
            file = ImageFile.fromContent(content);
        } catch (IllegalArgumentException e) {
            throw new InvalidImageException();
        }
        ImageKey key = save(UPLOAD_FOLDER, file);
        log.info("사진을 올렸다: member={} key={} bytes={}", memberId, key.value(), content.length);
        return new UploadedImage(key.value(), storage.url(key));
    }

    @Override
    public String url(String key) {
        return storage.url(new ImageKey(key));
    }

    private ImageKey save(String folder, ImageFile file) {
        ImageKey key = file.key(folder);
        storage.put(key, file);
        return key;
    }
}
