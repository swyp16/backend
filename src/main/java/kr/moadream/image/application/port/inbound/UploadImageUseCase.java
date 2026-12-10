package kr.moadream.image.application.port.inbound;

public interface UploadImageUseCase {

    /**
     * 회원이 올린 이미지를 저장한다. 형식(jpeg·png·webp·gif)은 내용으로 판단하고, 크기는 1바이트~5MB 다.
     * 맞지 않으면 {@link InvalidImageException}을, 저장소의 남은 공간이 부족하면 {@link ImageStorageFullException}을 던진다.
     */
    UploadedImage upload(String memberId, byte[] content);
}
