package kr.moadream.funding.application.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import kr.moadream.common.CommonConfig;
import kr.moadream.funding.application.port.inbound.AccountHolderLookupView;
import kr.moadream.funding.application.port.inbound.AccountLookupInProgressException;
import kr.moadream.funding.application.port.inbound.AccountLookupLimitExceededException;
import kr.moadream.funding.application.port.inbound.BankNotSupportedException;
import kr.moadream.funding.application.port.inbound.LookupAccountHolderUseCase;
import kr.moadream.funding.application.port.outbound.AccountHolderLookupRecordPort;
import kr.moadream.funding.application.port.outbound.AccountHolderPort;
import kr.moadream.funding.application.port.outbound.LoadBanksPort;
import kr.moadream.funding.domain.AccountHolderLookup;
import org.springframework.stereotype.Service;

/**
 * 예금주 조회. 바깥 조회가 몇 초 걸릴 수 있어서 트랜잭션을 열지 않는다(DB 커넥션을 잡고 기다리지 않는다).
 * 저장은 한 건이고 기록 포트가 한다.
 */
@Service
class AccountHolderLookupService implements LookupAccountHolderUseCase {

    /** 회원 한 명이 하루(KST)에 할 수 있는 조회 수. 확인됨과 계좌 없음을 세고, 조회 불가는 세지 않는다. */
    static final int DAILY_LIMIT = 5;

    private final AccountHolderPort accountHolder;
    private final AccountHolderLookupRecordPort records;
    private final LoadBanksPort banks;
    private final Clock clock;

    /**
     * 조회 중인 회원. 서버가 한 대라서 메모리에 둔다. 여러 대로 늘리면 서버끼리 공유하는 락으로 바꾼다.
     * 한 회원의 조회가 겹치지 않으므로 횟수를 세고 조회하는 사이에 다른 조회가 끼어들지 않는다.
     */
    private final Set<String> inProgress = ConcurrentHashMap.newKeySet();

    AccountHolderLookupService(AccountHolderPort accountHolder, AccountHolderLookupRecordPort records,
            LoadBanksPort banks, Clock clock) {
        this.accountHolder = accountHolder;
        this.records = records;
        this.banks = banks;
        this.clock = clock;
    }

    @Override
    public AccountHolderLookupView lookup(String memberId, String bankCode, String accountNumber) {
        // 목록에 없는 코드는 조회하지 않는다. 횟수에도 넣지 않는다.
        if (!banks.exists(bankCode)) {
            throw new BankNotSupportedException();
        }
        if (!inProgress.add(memberId)) {
            throw new AccountLookupInProgressException();
        }
        try {
            if (records.countSince(memberId, startOfToday()) >= DAILY_LIMIT) {
                throw new AccountLookupLimitExceededException();
            }
            AccountHolderPort.Outcome outcome = accountHolder.lookup(bankCode, accountNumber);
            return switch (outcome.result()) {
                case VERIFIED -> {
                    AccountHolderLookup lookup = new AccountHolderLookup(memberId, bankCode, accountNumber,
                            AccountHolderLookup.fitHolderName(outcome.holderName()));
                    String lookupId = records.saveVerified(lookup);
                    yield new AccountHolderLookupView(outcome.result(), lookup.holderName(), lookupId);
                }
                case NOT_FOUND -> {
                    records.saveNotFound(memberId, bankCode);
                    yield new AccountHolderLookupView(outcome.result(), null, null);
                }
                case UNAVAILABLE -> new AccountHolderLookupView(outcome.result(), null, null);
            };
        } finally {
            inProgress.remove(memberId);
        }
    }

    private Instant startOfToday() {
        return LocalDate.now(clock.withZone(CommonConfig.KST)).atStartOfDay(CommonConfig.KST).toInstant();
    }
}
