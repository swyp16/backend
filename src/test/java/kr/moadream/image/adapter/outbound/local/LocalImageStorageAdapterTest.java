package kr.moadream.image.adapter.outbound.local;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import kr.moadream.image.application.port.inbound.ImageStorageFullException;
import kr.moadream.image.domain.ImageFile;
import kr.moadream.image.domain.ImageKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalImageStorageAdapterTest {

    @TempDir
    Path dir;

    @Test
    void 없는_폴더는_생성자가_만든다() {
        Path root = dir.resolve("not/yet");

        new LocalImageStorageAdapter(root, "https://api.test/images", 0);

        assertThat(root).isDirectory();
    }

    @Test
    void 같은_key면_덮어쓰고_임시_파일을_남기지_않는다() throws IOException {
        LocalImageStorageAdapter adapter = new LocalImageStorageAdapter(dir, "https://api.test/images", 0);
        ImageKey key = new ImageKey("products/a.png");

        byte[] first = png(1);
        byte[] second = png(2);
        adapter.put(key, new ImageFile("image/png", first));
        adapter.put(key, new ImageFile("image/png", second));

        assertThat(Files.readAllBytes(dir.resolve("products/a.png"))).containsExactly(second);
        try (Stream<Path> files = Files.list(dir.resolve("products"))) {
            assertThat(files.map(p -> p.getFileName().toString())).containsExactly("a.png");
        }
    }

    @Test
    void 남은_공간이_기준보다_적으면_저장하지_않는다() {
        LocalImageStorageAdapter adapter = new LocalImageStorageAdapter(dir, "https://api.test/images", Long.MAX_VALUE);

        assertThatThrownBy(() -> adapter.put(new ImageKey("products/a.png"), new ImageFile("image/png", png(1))))
                .isInstanceOfSatisfying(ImageStorageFullException.class, e -> {
                    assertThat(e.getStatusCode().value()).isEqualTo(503);
                    assertThat(e.getBody().getProperties()).containsEntry("code", "IMAGE_STORAGE_FULL");
                });
        assertThat(dir.resolve("products/a.png")).doesNotExist();
    }

    @Test
    void 주소는_base_url_뒤에_key를_붙인다() {
        LocalImageStorageAdapter adapter = new LocalImageStorageAdapter(dir, "https://api.test/images/", 0);

        assertThat(adapter.url(new ImageKey("products/a.jpg"))).isEqualTo("https://api.test/images/products/a.jpg");
    }

    /** 서명, IHDR, IEND 만 있는 최소 PNG. tag 로 내용을 구분한다. */
    private static byte[] png(int tag) {
        byte[] head = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D, 'I', 'H', 'D', 'R'};
        byte[] tail = {0, 0, 0, 0, 'I', 'E', 'N', 'D', (byte) 0xAE, 0x42, 0x60, (byte) 0x82};
        byte[] png = new byte[45];
        System.arraycopy(head, 0, png, 0, head.length);
        png[20] = (byte) tag;
        System.arraycopy(tail, 0, png, 33, tail.length);
        return png;
    }
}
