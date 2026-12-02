package kr.moadream.terms;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "약관")
@RequestMapping("/v1/terms")
public interface TermsApi {

    @Operation(summary = "약관 목록 조회", description = "이용약관, 개인정보 수집·이용 동의, 개인정보처리방침 3개를 반환한다. 로그인 없이 볼 수 있다.")
    @GetMapping
    List<TermsResponse> getAll();

    @Operation(summary = "약관 하나 조회", description = "type으로 약관 하나를 조회한다. 로그인 없이 볼 수 있다.")
    @GetMapping("/{type}")
    TermsResponse get(@PathVariable String type);
}
