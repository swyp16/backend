package kr.moadream.image.adapter.outbound.local;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.image.application.port.inbound.StoreImageUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ImageServingTest {

    @TempDir
    static Path images;

    @Autowired
    MockMvcTester mvc;

    @Autowired
    StoreImageUseCase storeImage;

    @DynamicPropertySource
    static void imageProperties(DynamicPropertyRegistry registry) {
        registry.add("app.image.local-dir", () -> images.resolve("not-yet").toString()); // 없는 폴더로 시작한다
        registry.add("app.image.base-url", () -> "https://api.test/images");
    }

    @Test
    void 로그인_없이_저장한_이미지를_내려준다() throws Exception {
        byte[] bytes = png();
        String key = storeImage.store("products", "image/png", bytes);

        var result = mvc.get().uri("/images/" + key).exchange();

        assertThat(result).hasStatusOk()
                .hasContentType(MediaType.IMAGE_PNG)
                .hasHeader("Cache-Control", "max-age=31536000, public, immutable");
        assertThat(result.getResponse().getContentAsByteArray()).isEqualTo(bytes);
    }

    @Test
    void 이미지_머리표를_붙인_HTML도_이미지로_내려준다() throws Exception {
        byte[] html = "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.US_ASCII);
        byte[] bytes = new byte[html.length + 5];
        bytes[0] = (byte) 0xFF;
        bytes[1] = (byte) 0xD8;
        bytes[2] = (byte) 0xFF;
        System.arraycopy(html, 0, bytes, 3, html.length);
        bytes[bytes.length - 2] = (byte) 0xFF;
        bytes[bytes.length - 1] = (byte) 0xD9;
        String key = storeImage.store("products", "image/jpeg", bytes);

        assertThat(mvc.get().uri("/images/" + key).exchange()).hasStatusOk()
                .hasContentType(MediaType.IMAGE_JPEG)
                .hasHeader("X-Content-Type-Options", "nosniff");
    }

    @Test
    void 없는_이미지는_404다() {
        assertThat(mvc.get().uri("/images/products/missing.png")).hasStatus(HttpStatus.NOT_FOUND);
    }

    /** 서명, IHDR, IEND 만 있는 최소 PNG. */
    private static byte[] png() {
        byte[] head = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D, 'I', 'H', 'D', 'R'};
        byte[] tail = {0, 0, 0, 0, 'I', 'E', 'N', 'D', (byte) 0xAE, 0x42, 0x60, (byte) 0x82};
        byte[] png = new byte[45];
        System.arraycopy(head, 0, png, 0, head.length);
        System.arraycopy(tail, 0, png, 33, tail.length);
        return png;
    }
}
