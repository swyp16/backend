package kr.moadream.image.application.port.inbound;

import kr.moadream.image.domain.ImageFile;

public interface StoreImageUseCase {

    int MAX_BYTES = ImageFile.MAX_BYTES;

    /**
     * 이미지를 저장하고 key 를 돌려준다. 내용이 같으면 같은 key 다.
     * 형식(jpeg·png·webp·gif)이나 크기(1바이트~5MB)가 맞지 않으면 {@link IllegalArgumentException}을 던진다.
     *
     * @param folder key 의 앞부분. 소문자·숫자·{@code -} (예: {@code products})
     */
    String store(String folder, String contentType, byte[] content);
}
