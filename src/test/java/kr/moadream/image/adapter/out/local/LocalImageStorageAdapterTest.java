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

        adapter.put(key, new ImageFile("image/png", new byte[] {1}));
        adapter.put(key, new ImageFile("image/png", new byte[] {2, 3}));

        assertThat(Files.readAllBytes(dir.resolve("products/a.png"))).containsExactly(2, 3);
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
