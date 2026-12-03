package kr.moadream.image.adapter.out.local;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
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

        new LocalImageStorageAdapter(root, "https://api.test/images");

        assertThat(root).isDirectory();
    }

    @Test
    void 같은_key면_덮어쓰고_임시_파일을_남기지_않는다() throws IOException {
        LocalImageStorageAdapter adapter = new LocalImageStorageAdapter(dir, "https://api.test/images");
        ImageKey key = new ImageKey("products/a.png");

        byte[] first = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1};
        byte[] second = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 2, 3};
        adapter.put(key, new ImageFile("image/png", first));
        adapter.put(key, new ImageFile("image/png", second));

        assertThat(Files.readAllBytes(dir.resolve("products/a.png"))).containsExactly(second);
        try (Stream<Path> files = Files.list(dir.resolve("products"))) {
            assertThat(files.map(p -> p.getFileName().toString())).containsExactly("a.png");
        }
    }

    @Test
    void 주소는_base_url_뒤에_key를_붙인다() {
        LocalImageStorageAdapter adapter = new LocalImageStorageAdapter(dir, "https://api.test/images/");

        assertThat(adapter.url(new ImageKey("products/a.jpg"))).isEqualTo("https://api.test/images/products/a.jpg");
    }
}
