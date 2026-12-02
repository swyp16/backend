package kr.moadream.terms;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/**
 * 약관 본문은 src/main/resources/terms 아래 파일에서 읽는다.
 */
@Service
class TermsService {

    List<TermsResponse> getAll() {
        return Arrays.stream(TermsType.values())
                .map(this::toResponse)
                .toList();
    }

    TermsResponse get(String type) {
        return Arrays.stream(TermsType.values())
                .filter(termsType -> termsType.name().equals(type))
                .findFirst()
                .map(this::toResponse)
                .orElseThrow(TermsNotFoundException::new);
    }

    private TermsResponse toResponse(TermsType type) {
        return new TermsResponse(type.name(), type.title(), read(type.resourcePath()));
    }

    private String read(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("약관 파일을 읽지 못했습니다: " + path, e);
        }
    }
}
