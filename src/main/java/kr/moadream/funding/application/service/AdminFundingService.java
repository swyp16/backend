package kr.moadream.funding.application.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.funding.application.port.inbound.FundingNotFoundException;
import kr.moadream.funding.application.port.inbound.ReadAdminFundingUseCase;
import kr.moadream.funding.application.port.outbound.AdminFundingPort;
import kr.moadream.funding.application.port.outbound.AdminFundingPort.Stored;
import kr.moadream.funding.application.port.outbound.AdminFundingPort.StoredDetail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** 목록의 건수와 행을 같은 스냅샷에서 읽도록 REPEATABLE READ로 연다. */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
class AdminFundingService implements ReadAdminFundingUseCase {

    private static final int ACCOUNT_NUMBER_VISIBLE_TAIL = 4;

    private final AdminFundingPort fundings;
    private final FundingProgressCalculator progress;
    private final Clock clock;

    AdminFundingService(AdminFundingPort fundings, FundingProgressCalculator progress, Clock clock) {
        this.fundings = fundings;
        this.progress = progress;
        this.clock = clock;
    }

    @Override
    public PageResponse<Summary> search(Search search, PageQuery query) {
        PageResponse<Stored> page = fundings.search(search, Instant.now(clock), query);
        return PageResponse.of(page.items().stream().map(this::summary).toList(), query, page.totalCount());
    }

    @Override
    public Detail get(String fundingId) {
        StoredDetail stored = fundings.findById(fundingId).orElseThrow(FundingNotFoundException::new);
        return new Detail(summary(stored.funding()), stored.extensionCount(), stored.canceledAt(),
                stored.participationCode(), stored.bankCode(), maskAccountNumber(stored.accountNumber()),
                maskHolderName(stored.holderName()), stored.items());
    }

    // 참여 테이블(14-65)이 생기면 참여 내역을 넘겨 참여 마감·달성까지 계산한다. 지금은 참여가 없어 마감만 반영한다.
    private Summary summary(Stored funding) {
        return new Summary(funding.id(), funding.type(),
                progress.calculate(funding.storedStatus(), funding.goalAmount(), funding.deadlineAt(), List.of())
                        .status(),
                funding.recipientName(), funding.ownerId(), funding.goalAmount(), funding.endDate(),
                funding.openedAt());
    }

    /** 끝 4자리만 남긴다. 4자리 이하면 모두 가린다. */
    static String maskAccountNumber(String accountNumber) {
        int hidden = Math.max(accountNumber.length() - ACCOUNT_NUMBER_VISIBLE_TAIL, 0);
        return hidden == 0 ? "*".repeat(accountNumber.length())
                : "*".repeat(hidden) + accountNumber.substring(hidden);
    }

    /** 첫 글자만 남긴다. 한 글자면 가린다. */
    static String maskHolderName(String holderName) {
        int length = holderName.codePointCount(0, holderName.length());
        return length <= 1 ? "*".repeat(length)
                : holderName.substring(0, holderName.offsetByCodePoints(0, 1)) + "*".repeat(length - 1);
    }
}
