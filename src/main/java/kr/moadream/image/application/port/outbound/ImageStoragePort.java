package kr.moadream.image.application.port.outbound;

import kr.moadream.image.domain.ImageFile;
import kr.moadream.image.domain.ImageKey;

/** 이미지 파일 저장소. 지금은 로컬 디스크이고, S3 로 바꿀 때는 이 포트의 구현만 바꾼다. */
public interface ImageStoragePort {

    /** 같은 key 가 있으면 덮어쓴다. */
    void put(ImageKey key, ImageFile file);

    String url(ImageKey key);
}
