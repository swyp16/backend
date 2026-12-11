package kr.moadream.image.application.service;

import kr.moadream.image.application.port.inbound.GetImageUrlQuery;
import kr.moadream.image.application.port.inbound.InvalidImageException;
import kr.moadream.image.application.port.inbound.StoreImageUseCase;
import kr.moadream.image.application.port.inbound.UploadImageUseCase;
import kr.moadream.image.application.port.inbound.UploadedImage;
import kr.moadream.image.application.port.outbound.ImageStoragePort;
import kr.moadream.image.domain.ImageFile;
import kr.moadream.image.domain.ImageKey;
import kr.moadream.member.application.port.inbound.GetMemberQuery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class ImageService implements StoreImageUseCase, GetImageUrlQuery, UploadImageUseCase {

    private static final Logger log = LoggerFactory.getLogger(ImageService.class);
    private static final String UPLOAD_FOLDER = "products";

    private final ImageStoragePort storage;
    private final GetMemberQuery getMember;

    ImageService(ImageStoragePort storage, GetMemberQuery getMember) {
        this.storage = storage;
        this.getMember = getMember;
    }

    @Override
    public String store(String folder, String contentType, byte[] content) {
        ImageFile file = new ImageFile(contentType, content);
        ImageKey key = file.key(folder);
        storage.put(key, file);
        return key.value();
    }

    @Override
    public UploadedImage upload(String memberId, byte[] content) {
        getMember.getMe(memberId); // 탈퇴했거나 없는 회원이면 404 MEMBER_NOT_FOUND
        ImageFile file;
        try {
            file = ImageFile.fromContent(content);
        } catch (IllegalArgumentException e) {
            throw new InvalidImageException();
        }
        ImageKey key = file.key(UPLOAD_FOLDER);
        storage.put(key, file);
        log.info("사진을 올렸다: member={} key={} bytes={}", memberId, key.value(), content.length);
        return new UploadedImage(key.value(), storage.url(key));
    }

    @Override
    public String url(String key) {
        return storage.url(new ImageKey(key));
    }
}
