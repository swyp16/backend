package kr.moadream.image.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import kr.moadream.common.LoginMemberId;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "이미지")
@RequestMapping("/v1/images")
public interface ImageApi {

    @Operation(summary = "상품 사진 올리기",
            description = "상품 사진을 올리고 imageKey 와 imageUrl 을 받는다(B02-2·B02-3·B02-4). "
                    + "위시 상품을 담거나 고칠 때, 펀딩 상품을 직접 입력할 때 imageKey 를 보낸다. "
                    + "jpeg·png·webp·gif 이고 5MB 까지다. 형식은 파일 내용으로 판단하고, 파일 이름과 Content-Type 은 보지 않는다. "
                    + "형식이 맞지 않거나 빈 파일이면 400(INVALID_IMAGE), 5MB 를 넘으면 413 이다. "
                    + "저장 공간이 부족하면 503(IMAGE_STORAGE_FULL)이다. "
                    + "탈퇴한 회원이면 404 MEMBER_NOT_FOUND 다.")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ImageUploadResponse upload(@LoginMemberId String memberId,
            @Parameter(description = "이미지 파일") @RequestPart("file") MultipartFile file) throws IOException;
}
