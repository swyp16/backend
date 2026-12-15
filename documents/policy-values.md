# 정책 값

기획이 정한 숫자 규칙과 그 근거다. 코드에서는 `kr.moadream.common.Policy`의 상수로 쓴다.

## 규칙

1. 아래 표의 값은 반드시 `Policy` 상수로 쓴다. 검증 애노테이션, 컬럼 길이, 비교·계산, 오류 메시지, Swagger 설명 어디에도 숫자나 문자열 리터럴로 다시 쓰지 않는다.
2. 1번(리터럴 금지)은 리뷰에서 지킨다. `int`·`long`·`String` 상수는 컴파일러가 값을 그대로 박아 넣으므로 CI가 리터럴과 상수를 구분하지 못한다.
3. 값을 바꿀 때는 `Policy` 상수와 이 표의 값·근거를 같은 커밋에서 고친다. 한쪽만 고치지 않는다.
4. 기획에서 온 새 숫자 규칙은 `Policy`에 상수를 추가하고 이 표에 근거와 함께 행을 추가한 뒤에 쓴다. 근거(기획 FEAT 번호 또는 회의 날짜)가 없는 값은 추가하지 않는다.
5. 확정되지 않은 값은 근거 칸에 `미확정`을 적는다. 확정되면 `미확정`을 지우고 확정 근거를 적는다.
6. 환경마다 달라지는 값(타임아웃, 주소 등)은 `Policy`가 아니라 설정(`application*.yml`, 환경변수)에 둔다. 정책 값이 설정의 기본값이면 기본값 자리에 `Policy` 상수를 참조한다(예: `app.item-lookup.wait`).
7. 기간 상수(`Period`)는 KST `LocalDate`에 더한다(`LocalDate.now(clock.withZone(CommonConfig.KST)).plus(...)`). `Instant`에 직접 더하지 않는다. 월 단위는 예외가 난다.
8. 참여코드는 검증 전에 대문자로 바꾼다. `PARTICIPATION_CODE_PATTERN`은 바꾼 값에 적용한다.
9. `domain` 패키지(순수 Java)에서도 `Policy`를 쓴다. ArchUnit이 `domain`의 `kr.moadream` 의존 중 `Policy`만 허용한다.
10. 기획이 아니라 API 계약으로 정한 숫자는 `Policy`에 두지 않는다. 예: 페이지 `size` 기본 20·최대 100은 `PageQuery.DEFAULT_SIZE`·`MAX_SIZE`를 쓴다([ADR 0028](adr/0028-list-offset-pagination.md)).

## 값

| 값 | 상수 | 근거 |
|---|---|---|
| 목표 금액 최소 1,000원 | `GOAL_MIN_AMOUNT` | FEAT-013 |
| 펀딩 기간 기본 2주 | `FUNDING_DEFAULT_PERIOD` | FEAT-013 |
| 펀딩 마감일 최대 개설일 + 6개월 | `FUNDING_MAX_PERIOD` | FEAT-013 |
| 기간 연장 한 번에 7일 | `FUNDING_EXTENSION_DAYS`, `FUNDING_EXTENSION_PERIOD` | 기능 요구사항 정리본 v1 D-3 |
| 기간 연장 최대 3회. 연장한 마감일도 개설일 + 6개월(`FUNDING_MAX_PERIOD`) 안이어야 한다 | `FUNDING_EXTENSION_MAX_COUNT` | 기능 요구사항 정리본 v1 D-3, 피그마 개발 노트(기간 연장 플로우) |
| 마감 임박 배너는 남은 기간 3일 이하(D-3부터) | `FUNDING_DEADLINE_SOON_DAYS` | 기능 요구사항 정리본 v1 D-1 |
| 상세 참여자 표시 이름 예시 최대 2명 | `FUNDING_PARTICIPANT_PREVIEW_LIMIT` | 요구사항 E-1의 다인, 유나 외 N명 표기 |
| 참여 금액 최소 1,000원 | `PARTICIPATION_MIN_AMOUNT` | FEAT-015, 11/21 회의 제안. **미확정** |
| 참여 금액 최대 100만 원 | `PARTICIPATION_MAX_AMOUNT` | FEAT-015, 11/21 회의 제안. **미확정** |
| 참여코드 6자리 | `PARTICIPATION_CODE_LENGTH` | FEAT-014 |
| 참여코드 문자는 영문 대문자·숫자 | `PARTICIPATION_CODE_PATTERN` | FEAT-014 |
| 참여코드 5회 틀리면 잠금 | `PARTICIPATION_CODE_MAX_FAILURES` | FEAT-014, 12/1 기획 확정 |
| 참여코드 잠금 1분 | `PARTICIPATION_CODE_LOCK` | FEAT-014, 12/1 기획 확정 |
| 축하 메시지 최대 300자 | `MESSAGE_MAX_LENGTH` | FEAT-020 |
| 메시지 카드 테마 6개 | `MESSAGE_CARD_THEME_COUNT` | FEAT-020 |
| 문의 내용 최대 1,000자 | `INQUIRY_MAX_LENGTH` | FEAT-022 |
| 상품 조회 대기 15초(넘기면 직접 입력) | `PRODUCT_LOOKUP_WAIT_SECONDS` | FEAT-012, [ADR 0005](adr/0005-product-lookup-sync-timeout.md). `app.item-lookup.wait`의 기본값 |
