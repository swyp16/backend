package kr.moadream.terms.adapter.inbound.web;

import java.time.LocalDate;
import java.util.List;
import kr.moadream.terms.application.port.inbound.TermsNotFoundException;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class TermsMockController implements TermsApi {

    private static final LocalDate EFFECTIVE_DATE = LocalDate.of(2026, 12, 20);
    private static final List<TermsResponse> TERMS = List.of(
            new TermsResponse("TERMS_OF_SERVICE", "이용약관",
                    "제1조 (목적)\n이 약관은 모아드림 서비스 이용 조건을 정합니다.", EFFECTIVE_DATE),
            new TermsResponse("PRIVACY_CONSENT", "개인정보 수집·이용 동의",
                    "수집 항목: 이름, 이메일, 계좌 정보\n수집 목적: 펀딩 운영", EFFECTIVE_DATE),
            new TermsResponse("PRIVACY_POLICY", "개인정보처리방침",
                    "모아드림은 개인정보를 소중히 다룹니다.", EFFECTIVE_DATE));

    @Override
    public List<TermsResponse> getAll() {
        return TERMS;
    }

    @Override
    public TermsResponse get(String type) {
        return TERMS.stream()
                .filter(terms -> terms.type().equals(type))
                .findFirst()
                .orElseThrow(TermsNotFoundException::new);
    }
}
