package kr.moadream.terms.application.service;

import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import kr.moadream.terms.application.port.inbound.AgreeTermsUseCase;
import kr.moadream.terms.application.port.inbound.GetTermsQuery;
import kr.moadream.terms.application.port.inbound.RegisterTermsUseCase;
import kr.moadream.terms.application.port.inbound.TermsConflictException;
import kr.moadream.terms.application.port.inbound.TermsNotFoundException;
import kr.moadream.terms.application.port.inbound.TermsNotReadyException;
import kr.moadream.terms.application.port.outbound.TermsPort;
import kr.moadream.terms.domain.Terms;
import kr.moadream.terms.domain.TermsType;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class TermsService implements GetTermsQuery, AgreeTermsUseCase, RegisterTermsUseCase {

    // 동시 등록의 패자. 서로 상대의 아직 커밋되지 않은 행을 유일 검사에서 기다리면 23505 대신 교착(40P01)으로 끝난다.
    // terms 행은 등록만 바꾸므로 등록 트랜잭션의 교착은 같은 종류를 동시에 등록한 경우뿐이다.
    private static final Set<String> CONCURRENT_REGISTER = Set.of("23505", "40P01");

    private final TermsPort terms;

    TermsService(TermsPort terms) {
        this.terms = terms;
    }

    @Override
    public List<Terms> listActive() {
        return terms.findActive().stream().sorted(Comparator.comparing(Terms::type)).toList();
    }

    @Override
    public Terms getActive(String type) {
        return terms.findActive().stream()
                .filter(found -> found.type().name().equals(type))
                .findFirst()
                .orElseThrow(TermsNotFoundException::new);
    }

    @Override
    @Transactional
    public void agreeRequired(String memberId, Instant agreedAt) {
        List<Terms> active = terms.findActive();
        for (TermsType type : TermsType.values()) {
            if (!type.consentRequired()) {
                continue;
            }
            Terms current = active.stream().filter(found -> found.type() == type).findFirst()
                    .orElseThrow(TermsNotReadyException::new);
            if (!terms.hasAgreed(memberId, current.id())) {
                terms.saveAgreement(memberId, current.id(), agreedAt);
            }
        }
    }

    @Override
    @Transactional
    public Terms register(TermsType type, String content, LocalDate effectiveDate) {
        try {
            return terms.insertNextActive(type, content, effectiveDate);
        } catch (DataAccessException e) {
            if (e.getMostSpecificCause() instanceof SQLException sql && CONCURRENT_REGISTER.contains(sql.getSQLState())) {
                throw new TermsConflictException();
            }
            throw e;
        }
    }
}
