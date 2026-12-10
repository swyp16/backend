package kr.moadream.image.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import kr.moadream.image.application.port.inbound.InvalidImageException;
import kr.moadream.image.application.port.inbound.UploadImageUseCase;
import kr.moadream.image.application.port.inbound.UploadedImage;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(ImageController.class)
class ImageControllerTest {

    static final String MEMBER = "Member000001";

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    UploadImageUseCase uploadImage;

    @Test
    void 올린_사진을_저장하고_201로_key와_주소를_준다() {
        byte[] bytes = {1, 2, 3};
        given(uploadImage.upload(eq(MEMBER), aryEq(bytes)))
                .willReturn(new UploadedImage("products/a.jpg", "https://api.test/images/products/a.jpg"));

        assertThat(mvc.post().uri("/v1/images").multipart().file("file", bytes).with(login()))
                .hasStatus(HttpStatus.CREATED)
                .bodyJson().isStrictlyEqualTo("""
                        {"imageKey":"products/a.jpg","imageUrl":"https://api.test/images/products/a.jpg"}""");
    }

    @Test
    void file_파트가_없으면_400이다() {
        assertThat(mvc.post().uri("/v1/images").multipart().file(new MockMultipartFile("photo", new byte[] {1})).with(login()))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
    }

    @Test
    void 이미지가_아니면_400_INVALID_IMAGE다() {
        given(uploadImage.upload(any(), any())).willThrow(new InvalidImageException());

        assertThat(mvc.post().uri("/v1/images").multipart().file("file", "text".getBytes()).with(login()))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.code").isEqualTo("INVALID_IMAGE");
    }

    @Test
    void multipart_한도를_넘으면_413이다() {
        given(uploadImage.upload(any(), any())).willThrow(new MaxUploadSizeExceededException(5 * 1024 * 1024));

        assertThat(mvc.post().uri("/v1/images").multipart().file("file", new byte[] {1}).with(login()))
                .hasStatus(413)
                .bodyJson().extractingPath("$.code").isEqualTo("CONTENT_TOO_LARGE");
    }

    @Test
    void mock은_정해진_이미지를_준다() {
        ImageUploadResponse response = new ImageMockController().upload(MEMBER, new MockMultipartFile("file", new byte[] {1}));

        assertThat(response).isEqualTo(new ImageUploadResponse(
                "products/mock.jpg", "https://example.com/images/products/mock.jpg"));
    }

    /** 필터를 끄면 요청 후처리기의 인증이 쓰이지 않아서 TestSecurityContextHolder 에 직접 넣는다. */
    private static RequestPostProcessor login() {
        return request -> {
            TestSecurityContextHolder.setAuthentication(
                    UsernamePasswordAuthenticationToken.authenticated(MEMBER, null, List.of()));
            return request;
        };
    }
}
