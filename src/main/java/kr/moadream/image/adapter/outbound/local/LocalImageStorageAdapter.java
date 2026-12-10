package kr.moadream.image.adapter.outbound.local;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import kr.moadream.image.application.port.inbound.ImageStorageFullException;
import kr.moadream.image.application.port.outbound.ImageStoragePort;
import kr.moadream.image.domain.ImageFile;
import kr.moadream.image.domain.ImageKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 서버 디스크({@code app.image.local-dir})에 저장하고, 앱이 {@code /images/**}로 내려준다.
 * 주소는 {@code app.image.base-url}(예: {@code https://api.moadream.kr/images}) 뒤에 key 를 붙인다.
 * 남은 공간이 {@code app.image.min-free-bytes}(기본 1GB)보다 적으면 저장하지 않는다.
 */
@Component
class LocalImageStorageAdapter implements ImageStoragePort, WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(LocalImageStorageAdapter.class);

    private final Path root;
    private final String baseUrl;
    private final long minFreeBytes;

    LocalImageStorageAdapter(
            @Value("${app.image.local-dir:${java.io.tmpdir}/moadream-images}") Path root,
            @Value("${app.image.base-url:http://localhost:8080/images}") String baseUrl,
            @Value("${app.image.min-free-bytes:1073741824}") long minFreeBytes) {
        this.root = root.toAbsolutePath().normalize();
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.minFreeBytes = minFreeBytes;
        try {
            Files.createDirectories(this.root);
        } catch (IOException e) {
            throw new UncheckedIOException("이미지 폴더를 만들지 못했다: " + this.root, e);
        }
    }

    @Override
    public void put(ImageKey key, ImageFile file) {
        Path target = root.resolve(key.value());
        try {
            Files.createDirectories(target.getParent()); // 서버가 뜬 뒤 폴더가 지워졌어도 다시 만든다
            long usable = Files.getFileStore(root).getUsableSpace();
            if (usable < minFreeBytes) {
                log.warn("이미지 저장소의 남은 공간이 부족해 저장하지 않았다: {}바이트 남음", usable);
                throw new ImageStorageFullException();
            }
            Path temp = Files.createTempFile(target.getParent(), ".upload-", ".tmp");
            try {
                Files.write(temp, file.content());
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("이미지를 저장하지 못했다: " + key.value(), e);
        }
    }

    @Override
    public String url(ImageKey key) {
        return baseUrl + "/" + key.value();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // key 는 내용의 해시라 같은 주소의 파일이 바뀌지 않는다
        registry.addResourceHandler("/images/**")
                .addResourceLocations(root.toUri().toString()) // 폴더가 있어야 끝에 / 가 붙는다(생성자에서 만든다)
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
    }
}
