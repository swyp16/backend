package kr.moadream.terms.application.service;

import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import kr.moadream.terms.application.port.inbound.AgreeTermsUseCase;
import kr.moadream.terms.application.port.inbound.GetTermsQuery;
import kr.moadream.terms.application.port.inbound.RegisterTermsUseCase;
import kr.moadream.terms.application.port.inbound.TermsConflictException;
import kr.moadream.terms.application.port.inbound.TermsNotFoundException;
import kr.moadream.terms.application.port.inbound.TermsNotReadyException;
import kr.moadream.terms.application.port.outbound.TermsPort;
import kr.moadream.terms.domain.Terms;
import kr.moadream.terms.domain.TermsType;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class TermsService implements GetTermsQuery, AgreeTermsUseCase, RegisterTermsUseCase {

    private static final String UNIQUE_VIOLATION = "23505";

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
        } catch (DataIntegrityViolationException e) {
            if (e.getMostSpecificCause() instanceof SQLException sql && UNIQUE_VIOLATION.equals(sql.getSQLState())) {
                throw new TermsConflictException();
            }
            throw e;
        }
    }
}
