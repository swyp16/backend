package kr.moadream.funding.application.service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import kr.moadream.common.CommonConfig;
import kr.moadream.funding.application.port.inbound.FundingOpeningException;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase;
import kr.moadream.funding.application.port.outbound.FundingOpeningPort;
import kr.moadream.funding.application.port.outbound.FundingOpeningPort.Draft;
import kr.moadream.funding.application.port.outbound.FundingOpeningPort.Opened;
import kr.moadream.funding.application.port.outbound.FundingOpeningPort.ParticipationCodeCollision;
import kr.moadream.funding.domain.AccountHolderLookup;
import kr.moadream.funding.domain.FundingType;
import kr.moadream.funding.domain.ParticipationCode;
import kr.moadream.member.application.port.inbound.GetMemberQuery;
import kr.moadream.member.application.port.inbound.LockMemberUseCase;
import kr.moadream.member.application.port.inbound.MemberNotFoundException;
import kr.moadream.wish.application.port.inbound.ConsumeWishItemsUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Service
class FundingOpeningService implements OpenFundingUseCase {

    private static final Logger log = LoggerFactory.getLogger(FundingOpeningService.class);
    private static final int CODE_GENERATION_ATTEMPTS = 5;

    private final FundingOpeningPort fundings;
    private final LockMemberUseCase lockMember;
    private final GetMemberQuery members;
    private final ConsumeWishItemsUseCase wishItems;
    private final TransactionTemplate transaction;
    private final JsonMapper json;
    private final Clock clock;

    FundingOpeningService(FundingOpeningPort fundings, LockMemberUseCase lockMember, GetMemberQuery members,
            ConsumeWishItemsUseCase wishItems, TransactionTemplate transaction, JsonMapper json, Clock clock) {
        this.fundings = fundings;
        this.lockMember = lockMember;
        this.members = members;
        this.wishItems = wishItems;
        this.transaction = transaction;
        this.json = json;
        this.clock = clock;
    }

    @Override
    public Result open(String memberId, Command command) {
        String fingerprint = fingerprint(command);
        for (int attempt = 0; attempt < CODE_GENERATION_ATTEMPTS; attempt++) {
            try {
                return transaction.execute(status -> openOnce(memberId, command, fingerprint));
            } catch (ParticipationCodeCollision e) {
                // PostgreSQL 에서 제약 위반이 난 트랜잭션은 롤백하고 새 트랜잭션으로 시도한다.
            } catch (DataAccessException | TransactionException e) {
                log.error("펀딩 개설 저장 실패 ({})", e.getClass().getSimpleName());
                throw FundingOpeningException.failed();
            }
        }
        throw FundingOpeningException.failed();
    }

    private Result openOnce(String memberId, Command command, String fingerprint) {
        // 위시리스트 수정·삭제와 같은 회원 행을 잠근다. 응답 유실 후 재제출은 날짜와 상품 검증 전에 처리한다.
        if (!lockMember.lockActive(memberId)) {
            throw new MemberNotFoundException();
        }
        Opened existing = fundings.findOpened(memberId, command.lookupId()).orElse(null);
        if (existing != null) {
            if (!existing.requestFingerprint().equals(fingerprint)) {
                throw FundingOpeningException.lookupUnavailable();
            }
            return existing.result();
        }

        // 다른 회원의 리소스 규칙: 조회 기록·위시 상품의 소유 확인(404)을 마감일·확인 여부 오류(400)보다 먼저 한다.
        // 실패하면 트랜잭션 전체가 롤백되어 조회 기록 사용과 위시 상품 제거도 되돌아간다.
        command.validateShape();
        Instant now = Instant.now(clock);
        AccountHolderLookup account = fundings.consumeLookup(memberId, command.lookupId(), now);
        LocalDate endDate = command.endDate();
        List<Item> items;
        String recipient;
        if (command.type() == FundingType.MY_WISH) {
            recipient = members.getMe(memberId).name();
            items = wishItems.consume(memberId, command.wishItemIds()).stream()
                    .map(item -> new Item(item.name(), item.price(), item.storeName(), item.url(), item.imageKey()))
                    .toList();
        } else {
            recipient = command.recipientName().strip();
            items = command.items();
        }

        command.validateSchedule(now.atZone(CommonConfig.KST).toLocalDate());
        long goalAmount = command.resolveGoalAmount(items);
        return fundings.save(new Draft(memberId, command.lookupId(), fingerprint, command.type(), recipient,
                goalAmount, endDate, FundingProgressCalculator.deadlineAt(endDate), account,
                ParticipationCode.generate(), UUID.randomUUID().toString()), items);
    }

    private String fingerprint(Command command) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(json.writeValueAsBytes(command));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
