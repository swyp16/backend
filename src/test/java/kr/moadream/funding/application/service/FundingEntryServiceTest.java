package kr.moadream.funding.application.service;

import static kr.moadream.funding.application.service.FakeFundingEntryPorts.funding;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import kr.moadream.common.Policy;
import kr.moadream.funding.application.port.inbound.CodeEntryView;
import kr.moadream.funding.application.port.inbound.LinkEntryView;
import kr.moadream.funding.application.port.inbound.ParticipationCodeInvalidException;
import kr.moadream.funding.application.port.inbound.ParticipationCodeLockedException;
import kr.moadream.funding.application.port.outbound.ParticipationCodeAttemptPort;
import kr.moadream.funding.domain.CodeEntryResult;
import kr.moadream.funding.domain.FundingParticipation;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;
import kr.moadream.funding.domain.FundingRole;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;
import kr.moadream.funding.domain.LinkEntryResult;
import kr.moadream.funding.domain.ParticipationCodeAttempt;
import kr.moadream.member.application.port.inbound.MemberNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** 지금은 KST 12/10 12:00 이다. 마감일 12/20 은 진행 중, 12/05 는 지났다. 목표는 모두 100,000원이다. */
class FundingEntryServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-10T03:00:00Z");
    private static final LocalDate OPEN = LocalDate.parse("2026-12-20");
    private static final LocalDate PAST = LocalDate.parse("2026-12-05");
    private static final String OWNER = "Owner0000001";
    private static final String FRIEND = "Friend000001";
    private static final String WITHDRAWN = "Gone00000001";

    private final MutableClock clock = new MutableClock(NOW);
    private final FakeFundingEntryPorts fundings = new FakeFundingEntryPorts();
    private final MemoryAttempts attempts = new MemoryAttempts();
    private FundingEntryService service;

    @BeforeEach
    void setUp() {
        service = new FundingEntryService(fundings, fundings, attempts, memberId -> !memberId.equals(WITHDRAWN),
                new FundingProgressCalculator(clock), clock);
        fundings.add(funding("SecretOpen01", OWNER, FundingType.SURPRISE, FundingStatus.IN_PROGRESS, OPEN), "SEC001");
        fundings.add(funding("SecretFull01", OWNER, FundingType.SURPRISE, FundingStatus.IN_PROGRESS, OPEN,
                pending(100_000)), "SEC002");
        fundings.add(funding("SecretDone01", OWNER, FundingType.SURPRISE, FundingStatus.IN_PROGRESS, OPEN,
                confirmed(100_000)), "SEC003");
        fundings.add(funding("SecretFail01", OWNER, FundingType.SURPRISE, FundingStatus.IN_PROGRESS, PAST,
                confirmed(30_000)), "SEC004");
        fundings.add(funding("SecretCncl01", OWNER, FundingType.SURPRISE, FundingStatus.CANCELED, OPEN), "SEC005");
        fundings.add(funding("WishOpen0001", OWNER, FundingType.MY_WISH, FundingStatus.IN_PROGRESS, OPEN), "WSH001");
        fundings.add(funding("WishDone0001", OWNER, FundingType.MY_WISH, FundingStatus.IN_PROGRESS, OPEN,
                confirmed(100_000)), "WSH002");
    }

    // 공유 링크

    @Test
    void 내_위시_펀딩은_로그인한_회원에게_상세를_연다() {
        assertThat(service.enter(FRIEND, "WishOpen0001")).isEqualTo(new LinkEntryView("WishOpen0001",
                LinkEntryResult.DETAIL, FundingRole.GUEST, FundingStatus.IN_PROGRESS));
    }

    @Test
    void 개설자는_친구_몰래_펀딩도_코드_없이_열고_OWNER다() {
        assertThat(service.enter(OWNER, "SecretOpen01")).isEqualTo(new LinkEntryView("SecretOpen01",
                LinkEntryResult.DETAIL, FundingRole.OWNER, FundingStatus.IN_PROGRESS));
    }

    @Test
    void 권한이_없는_친구_몰래_펀딩과_없는_펀딩은_똑같이_코드를_묻는다() {
        LinkEntryView hidden = service.enter(FRIEND, "SecretOpen01");
        LinkEntryView missing = service.enter(FRIEND, "NoSuchFund01");

        assertThat(hidden).isEqualTo(missing).isEqualTo(new LinkEntryView(null, LinkEntryResult.CODE_REQUIRED,
                null, null));
    }

    @Test
    void 코드를_맞힌_뒤에는_링크로_다시_와도_코드를_묻지_않는다() {
        service.submit(FRIEND, "sec001", "SecretOpen01");

        assertThat(service.enter(FRIEND, "SecretOpen01").result()).isEqualTo(LinkEntryResult.DETAIL);
        assertThat(service.enter("Other0000001", "SecretOpen01").result()).isEqualTo(LinkEntryResult.CODE_REQUIRED);
    }

    @Test
    void 확인_대기_합계로_참여가_마감되면_종료와_다르게_알린다() {
        fundings.grant(FRIEND, "SecretFull01");

        assertThat(service.enter(FRIEND, "SecretFull01")).isEqualTo(new LinkEntryView("SecretFull01",
                LinkEntryResult.PARTICIPATION_CLOSED, FundingRole.GUEST, FundingStatus.PARTICIPATION_CLOSED));
    }

    @Test
    void 열람_권한이_있으면_종료된_펀딩은_종료_상세다() {
        Map<String, FundingStatus> ended = Map.of("SecretDone01", FundingStatus.ACHIEVED,
                "SecretFail01", FundingStatus.FAILED, "SecretCncl01", FundingStatus.CANCELED);
        ended.forEach((id, status) -> {
            fundings.grant(FRIEND, id);
            assertThat(service.enter(FRIEND, id))
                    .isEqualTo(new LinkEntryView(id, LinkEntryResult.ENDED_DETAIL, FundingRole.GUEST, status));
        });
        assertThat(service.enter(FRIEND, "WishDone0001").result()).isEqualTo(LinkEntryResult.ENDED_DETAIL);
        assertThat(service.enter(OWNER, "SecretFail01").role()).isEqualTo(FundingRole.OWNER);
    }

    @Test
    void 열람_권한이_없으면_종료된_친구_몰래_펀딩도_코드를_묻는다() {
        assertThat(service.enter(FRIEND, "SecretDone01").result()).isEqualTo(LinkEntryResult.CODE_REQUIRED);
    }

    // 참여코드

    @Test
    void 코드는_대소문자와_앞뒤_공백을_가리지_않고_맞히면_접근_권한을_남긴다() {
        CodeEntryView view = service.submit(FRIEND, "  sEc001 ", null);

        assertThat(view).isEqualTo(new CodeEntryView("SecretOpen01", CodeEntryResult.DETAIL, FundingRole.GUEST,
                FundingStatus.IN_PROGRESS));
        assertThat(fundings.accesses()).containsExactly(FRIEND + "/SecretOpen01");
    }

    @Test
    void 링크에서_왔으면_그_펀딩의_코드일_때만_맞힌_것이다() {
        assertThatThrownBy(() -> service.submit(FRIEND, "SEC002", "SecretOpen01"))
                .isInstanceOf(ParticipationCodeInvalidException.class);
        assertThat(fundings.accesses()).isEmpty();
        assertThat(attempts.load(FRIEND).failureCount()).isEqualTo(1);

        assertThat(service.submit(FRIEND, "SEC001", "SecretOpen01").fundingId()).isEqualTo("SecretOpen01");
        assertThat(fundings.accesses()).containsExactly(FRIEND + "/SecretOpen01");
    }

    @Test
    void 확인_대기_합계로_마감되면_E01_A2로_보내고_권한은_남긴다() {
        CodeEntryView view = service.submit(FRIEND, "SEC002", null);

        assertThat(view.result()).isEqualTo(CodeEntryResult.PARTICIPATION_CLOSED);
        assertThat(view.status()).isEqualTo(FundingStatus.PARTICIPATION_CLOSED);
        assertThat(fundings.accesses()).containsExactly(FRIEND + "/SecretFull01");
    }

    @Test
    void 목표_달성_실패_취소면_마감_안내로_보내고_권한은_남기지_않는다() {
        assertThat(service.submit(FRIEND, "SEC003", null).status()).isEqualTo(FundingStatus.ACHIEVED);
        assertThat(service.submit(FRIEND, "SEC004", null).status()).isEqualTo(FundingStatus.FAILED);
        assertThat(service.submit(FRIEND, "SEC005", null).status()).isEqualTo(FundingStatus.CANCELED);
        assertThat(service.submit(FRIEND, "WSH002", null).result()).isEqualTo(CodeEntryResult.CLOSED);
        assertThat(service.submit(FRIEND, "SEC003", null).result()).isEqualTo(CodeEntryResult.CLOSED);
        assertThat(fundings.accesses()).isEmpty();
    }

    @Test
    void 개설자가_코드를_넣으면_OWNER이고_내_위시_펀딩은_권한을_남기지_않는다() {
        assertThat(service.submit(OWNER, "SEC001", null).role()).isEqualTo(FundingRole.OWNER);
        assertThat(service.submit(FRIEND, "WSH001", null).result()).isEqualTo(CodeEntryResult.DETAIL);
        assertThat(fundings.accesses()).isEmpty();
    }

    @Test
    void 형식이_틀린_값도_오입력으로_센다() {
        assertThatThrownBy(() -> service.submit(FRIEND, "AB-12", null))
                .isInstanceOf(ParticipationCodeInvalidException.class);
        assertThat(attempts.load(FRIEND).failureCount()).isEqualTo(1);
    }

    @Test
    void 정책_횟수째_오입력부터_잠기고_잠긴_동안은_맞는_코드도_막는다() {
        failUntilLocked(FRIEND);
        assertThat(attempts.load(FRIEND).failureCount()).isEqualTo(Policy.PARTICIPATION_CODE_MAX_FAILURES);

        clock.advance(Duration.ofSeconds(20));
        assertThatThrownBy(() -> service.submit(FRIEND, "SEC001", null))
                .isInstanceOfSatisfying(ParticipationCodeLockedException.class, locked -> assertThat(
                        locked.remainingSeconds()).isEqualTo(Policy.PARTICIPATION_CODE_LOCK.minusSeconds(20)
                        .toSeconds()));
        assertThat(attempts.load(FRIEND).failureCount()).isEqualTo(Policy.PARTICIPATION_CODE_MAX_FAILURES);
        assertThat(fundings.accesses()).isEmpty();
    }

    @Test
    void 잠금_시간이_지나면_풀리고_맞히면_횟수가_처음으로_돌아간다() {
        failUntilLocked(FRIEND);
        clock.advance(Policy.PARTICIPATION_CODE_LOCK);

        assertThat(service.submit(FRIEND, "SEC001", null).result()).isEqualTo(CodeEntryResult.DETAIL);
        assertThat(attempts.load(FRIEND)).isEqualTo(ParticipationCodeAttempt.NONE);
    }

    @Test
    void 잠금이_끝난_뒤_틀리면_새_시도의_1번째이고_정책_횟수째에_다시_잠긴다() {
        failUntilLocked(FRIEND);
        clock.advance(Policy.PARTICIPATION_CODE_LOCK);

        assertThatThrownBy(() -> service.submit(FRIEND, "WRONG1", null))
                .isInstanceOf(ParticipationCodeInvalidException.class);
        assertThat(attempts.load(FRIEND)).isEqualTo(new ParticipationCodeAttempt(1, null));

        for (int i = 2; i < Policy.PARTICIPATION_CODE_MAX_FAILURES; i++) {
            assertThatThrownBy(() -> service.submit(FRIEND, "WRONG1", null))
                    .isInstanceOf(ParticipationCodeInvalidException.class);
        }
        assertThatThrownBy(() -> service.submit(FRIEND, "WRONG1", null))
                .isInstanceOfSatisfying(ParticipationCodeLockedException.class, locked -> assertThat(
                        locked.remainingSeconds()).isEqualTo(Policy.PARTICIPATION_CODE_LOCK.toSeconds()));
    }

    @Test
    void 남은_잠금_시간은_초_단위로_올린다() {
        failUntilLocked(FRIEND);
        clock.advance(Duration.ofMillis(200));

        assertThatThrownBy(() -> service.submit(FRIEND, "SEC001", null))
                .isInstanceOfSatisfying(ParticipationCodeLockedException.class, locked -> assertThat(
                        locked.remainingSeconds()).isEqualTo(Policy.PARTICIPATION_CODE_LOCK.toSeconds()));
    }

    @Test
    void 잠금은_회원별이다() {
        failUntilLocked(FRIEND);

        assertThat(service.submit("Other0000001", "SEC001", null).result()).isEqualTo(CodeEntryResult.DETAIL);
    }

    @Test
    void 탈퇴한_회원은_코드를_넣을_수_없다() {
        assertThatThrownBy(() -> service.submit(WITHDRAWN, "SEC001", null))
                .isInstanceOf(MemberNotFoundException.class);
    }

    private void failUntilLocked(String memberId) {
        for (int i = 1; i < Policy.PARTICIPATION_CODE_MAX_FAILURES; i++) {
            assertThatThrownBy(() -> service.submit(memberId, "WRONG1", null))
                    .isInstanceOf(ParticipationCodeInvalidException.class);
        }
        assertThatThrownBy(() -> service.submit(memberId, "WRONG1", null))
                .isInstanceOfSatisfying(ParticipationCodeLockedException.class, locked -> {
                    assertThat(locked.remainingSeconds()).isEqualTo(Policy.PARTICIPATION_CODE_LOCK.toSeconds());
                    assertThat(locked.getBody().getProperties())
                            .containsEntry("code", "PARTICIPATION_CODE_LOCKED")
                            .containsEntry("remainingSeconds", Policy.PARTICIPATION_CODE_LOCK.toSeconds());
                    assertThat(locked.getHeaders().getFirst("Retry-After"))
                            .isEqualTo(Long.toString(Policy.PARTICIPATION_CODE_LOCK.toSeconds()));
                });
    }

    private static FundingParticipation pending(long amount) {
        return new FundingParticipation("p" + amount, amount, DepositStatus.PENDING);
    }

    private static FundingParticipation confirmed(long amount) {
        return new FundingParticipation("c" + amount, amount, DepositStatus.CONFIRMED);
    }

    private static final class MemoryAttempts implements ParticipationCodeAttemptPort {

        private final Map<String, ParticipationCodeAttempt> byMember = new HashMap<>();

        @Override
        public ParticipationCodeAttempt load(String memberId) {
            return byMember.getOrDefault(memberId, ParticipationCodeAttempt.NONE);
        }

        @Override
        public void save(String memberId, ParticipationCodeAttempt attempt) {
            byMember.put(memberId, attempt);
        }

        @Override
        public void deleteAllOfMember(String memberId) {
            byMember.remove(memberId);
        }
    }
}
