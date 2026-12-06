package kr.moadream.image.application.service;

import kr.moadream.image.application.port.inbound.GetImageUrlQuery;
import kr.moadream.image.application.port.inbound.StoreImageUseCase;
import kr.moadream.image.application.port.outbound.ImageStoragePort;
import kr.moadream.image.domain.ImageFile;
import kr.moadream.image.domain.ImageKey;
import org.springframework.stereotype.Service;

@Service
class ImageService implements StoreImageUseCase, GetImageUrlQuery {

    private final ImageStoragePort storage;

    ImageService(ImageStoragePort storage) {
        this.storage = storage;
    }

    @Override
    public String store(String folder, String contentType, byte[] content) {
        ImageFile file = new ImageFile(contentType, content);
        ImageKey key = file.key(folder);
        storage.put(key, file);
        return key.value();
    }

    @Override
    public String url(String key) {
        return storage.url(new ImageKey(key));
    }
}
