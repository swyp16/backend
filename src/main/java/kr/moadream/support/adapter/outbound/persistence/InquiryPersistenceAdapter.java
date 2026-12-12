package kr.moadream.support.adapter.outbound.persistence;

import static kr.moadream.jooq.Tables.INQUIRIES;
import static org.jooq.impl.DSL.noCondition;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.support.application.port.outbound.InquiryPort;
import kr.moadream.support.domain.Inquiry;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.springframework.stereotype.Component;

@Component
class InquiryPersistenceAdapter implements InquiryPort {

    private final InquiryJpaRepository inquiries;
    private final DSLContext sql;

    InquiryPersistenceAdapter(InquiryJpaRepository inquiries, DSLContext sql) {
        this.inquiries = inquiries;
        this.sql = sql;
    }

    @Override
    public Inquiry create(String memberId, Inquiry.Category category, String title, String content) {
        return inquiries.save(new InquiryJpaEntity(memberId, category, title, content)).toDomain();
    }

    @Override
    public List<Inquiry.Summary> findPage(String memberId, PageQuery query) {
        return findPage(INQUIRIES.MEMBER_ID.eq(memberId), query);
    }

    @Override
    public List<Inquiry.Summary> findAdminPage(Inquiry.Status status, Inquiry.Category category, PageQuery query) {
        return findPage(adminFilter(status, category), query);
    }

    @Override
    public long countAdminInquiries(Inquiry.Status status, Inquiry.Category category) {
        return sql.fetchCount(INQUIRIES, adminFilter(status, category));
    }

    private Condition adminFilter(Inquiry.Status status, Inquiry.Category category) {
        Condition categoryFilter = category == null ? noCondition() : INQUIRIES.CATEGORY.eq(category.name());
        Condition statusFilter = switch (status) {
            case WAITING -> INQUIRIES.ANSWERED_AT.isNull();
            case ANSWERED -> INQUIRIES.ANSWERED_AT.isNotNull();
            case null -> noCondition();
        };
        return categoryFilter.and(statusFilter);
    }

    private List<Inquiry.Summary> findPage(Condition filter, PageQuery query) {
        return sql.select(INQUIRIES.ID, INQUIRIES.CATEGORY, INQUIRIES.TITLE, INQUIRIES.CREATED_AT, INQUIRIES.ANSWERED_AT)
                .from(INQUIRIES)
                .where(filter)
                .orderBy(INQUIRIES.CREATED_AT.desc(), INQUIRIES.ID.desc())
                .limit(query.size())
                .offset(query.offset())
                .fetch(row -> {
                    OffsetDateTime answeredAt = row.value5();
                    return new Inquiry.Summary(row.value1(), Inquiry.Category.valueOf(row.value2()), row.value3(),
                            row.value4().toInstant(),
                            Inquiry.Status.fromAnsweredAt(answeredAt == null ? null : answeredAt.toInstant()));
                });
    }

    @Override
    public long countByMemberId(String memberId) {
        return inquiries.countByMemberId(memberId);
    }

    @Override
    public Optional<Inquiry> findOwned(String memberId, String inquiryId) {
        return inquiries.findByIdAndMemberId(inquiryId, memberId).map(InquiryJpaEntity::toDomain);
    }

    @Override
    public Optional<Inquiry.Status> lockOwnedStatus(String memberId, String inquiryId) {
        return inquiries.findLockedByIdAndMemberId(inquiryId, memberId).map(InquiryJpaEntity::status);
    }

    @Override
    public void deleteById(String inquiryId) {
        inquiries.deleteById(inquiryId);
    }

    @Override
    public Optional<Inquiry> findById(String id) {
        return inquiries.findById(id).map(InquiryJpaEntity::toDomain);
    }

    @Override
    public Optional<Inquiry.Status> lockStatus(String id) {
        return inquiries.findLockedById(id).map(InquiryJpaEntity::status);
    }

    @Override
    public void registerAnswer(String id, String answer, Instant answeredAt) {
        inquiries.getReferenceById(id).registerAnswer(answer, answeredAt);
    }
}
