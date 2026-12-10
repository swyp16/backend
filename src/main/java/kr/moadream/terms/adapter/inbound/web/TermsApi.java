package kr.moadream.terms.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "약관")
@RequestMapping("/v1/terms")
interface TermsApi {

    @Operation(summary = "약관 목록 조회", description = "이용약관(TERMS_OF_SERVICE), 개인정보 수집·이용 동의(PRIVACY_CONSENT), "
            + "개인정보처리방침(PRIVACY_POLICY)의 지금 버전을 이 순서로 반환한다. 로그인 없이 볼 수 있다. effectiveDate는 시행일이다.")
    @GetMapping
    List<TermsResponse> getAll();

    @Operation(summary = "약관 하나 조회", description = "type으로 약관 하나의 지금 버전을 조회한다. 로그인 없이 볼 수 있다. "
            + "없는 type이거나 그 종류의 지금 버전이 없으면 404 TERMS_NOT_FOUND다.")
    @GetMapping("/{type}")
    TermsResponse get(@PathVariable String type);
}
