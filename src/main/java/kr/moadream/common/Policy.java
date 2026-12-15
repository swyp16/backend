package kr.moadream.common;

import java.time.Duration;
import java.time.Period;

/**
 * 기획이 정한 숫자 규칙. 코드에서는 이 상수만 쓰고 리터럴로 다시 쓰지 않는다.
 * 값을 바꾸면 documents/policy-values.md 의 표와 근거도 같은 커밋에서 고친다.
 * 애노테이션({@code @Size}, {@code @Min} 등)에 넣을 값은 컴파일 상수로 둔다.
 * 기간({@link Period}) 상수는 KST {@code LocalDate}에 더한다. {@code Instant}에 직접 더하지 않는다(월 단위는 예외가 난다).
 */
public final class Policy {

    // 펀딩
    public static final long GOAL_MIN_AMOUNT = 1_000;
    public static final Period FUNDING_DEFAULT_PERIOD = Period.ofWeeks(2);
    public static final Period FUNDING_MAX_PERIOD = Period.ofMonths(6);
    public static final int FUNDING_EXTENSION_DAYS = 7;
    public static final Period FUNDING_EXTENSION_PERIOD = Period.ofDays(FUNDING_EXTENSION_DAYS);
    public static final int FUNDING_EXTENSION_MAX_COUNT = 3;
    public static final int FUNDING_DEADLINE_SOON_DAYS = 3;

    public static final int FUNDING_PARTICIPANT_PREVIEW_LIMIT = 2;

    // 참여 (금액 범위는 미확정)
    public static final long PARTICIPATION_MIN_AMOUNT = 1_000;
    public static final long PARTICIPATION_MAX_AMOUNT = 1_000_000;

    // 참여코드: 검증 전에 대문자로 바꾸고, PATTERN은 바꾼 값에 적용한다
    public static final int PARTICIPATION_CODE_LENGTH = 6;
    public static final String PARTICIPATION_CODE_PATTERN = "[A-Z0-9]{" + PARTICIPATION_CODE_LENGTH + "}";
    public static final int PARTICIPATION_CODE_MAX_FAILURES = 5;
    public static final Duration PARTICIPATION_CODE_LOCK = Duration.ofMinutes(1);

    // 축하 메시지
    public static final int MESSAGE_MAX_LENGTH = 300;
    public static final int MESSAGE_CARD_THEME_COUNT = 6;

    // 문의
    public static final int INQUIRY_MAX_LENGTH = 1_000;

    // 상품 조회: app.item-lookup.wait 의 기본값이다
    public static final int PRODUCT_LOOKUP_WAIT_SECONDS = 15;

    private Policy() {
    }
}
