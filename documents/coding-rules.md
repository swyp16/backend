# 코딩 규칙

## 패키지와 API

- 도메인별로 패키지를 나눈다: `kr.moadream.<도메인>` (예: `member`, `wish`, `funding`, `message`, `support`)
- 경로는 `/v1/<도메인>/<리소스>`다. 메서드는 GET, POST, DELETE를 쓰고, 필요할 때만 PUT, PATCH를 쓴다.
- 요청·응답 DTO는 record이고 이름은 `*Request`, `*Response`다. 엔티티를 받지 않는다.
- 요청한 회원의 ID는 `*Api` 인터페이스 메서드에 `@LoginMemberId String memberId` 파라미터를 두어 받는다.
- 로그인이 선택인 API는 경로를 `SecurityConfig`의 선택 로그인 목록(`optionalLoginPaths`)에 넣고 `@LoginMemberId(required = false)`로 받는다. 로그인하지 않았으면 `null`이다.
- `member`, `auth`, `product`, `image`, `terms`, `wish`는 헥사고날 구조다([ADR 0025](adr/0025-member-auth-hexagonal.md)). `domain`(순수 Java, 예외는 `kr.moadream.common.Policy` 하나) · `application`(`port.inbound`, `port.outbound`, `service`) · `adapter`(`inbound.web`, `outbound.persistence` 등)로 나누고, 다른 도메인은 그 도메인의 `application.port.inbound`로만 부른다. JPA 엔티티는 `adapter.outbound.persistence`의 `*JpaEntity`다.

## 응답 형식

- **성공:** DTO를 그대로 반환한다. 공통 래퍼는 없다. 목록은 예외다([목록과 페이지네이션](#목록과-페이지네이션)).
- **오류:** ProblemDetail(RFC 9457, `application/problem+json`)에 `code`를 붙인다. 비즈니스 오류는 `ErrorResponseException`을 상속해 던진다. 변환은 `kr.moadream.common.ApiExceptionHandler`가 한다.

```java
public class FundingClosedException extends ErrorResponseException {

    public FundingClosedException() {
        super(HttpStatus.CONFLICT);
        getBody().setDetail("이미 종료된 펀딩입니다.");
        getBody().setProperty("code", "FUNDING_CLOSED");
    }
}
```

```json
{"status": 409, "title": "Conflict", "detail": "이미 종료된 펀딩입니다.", "code": "FUNDING_CLOSED"}
```

검증 실패, 없는 경로, 처리하지 못한 예외 같은 그 밖의 오류도 같은 형식이다. 이때 `code`는 HTTP 상태 이름(`BAD_REQUEST`, `NOT_FOUND`, `INTERNAL_SERVER_ERROR` 등)이다. 컨트롤러가 처리하는 요청의 400(본문을 읽지 못함, 검증 실패, 필수 파라미터 없음, 파라미터 변환 실패, 컨트롤러가 읽는 파라미터의 깨진 퍼센트 인코딩)은 `detail`이 `"요청 값이 올바르지 않습니다."`이고 입력값을 담지 않는다. 요청이 컨트롤러에 닿기 전 연결 단계에서 Tomcat이 바로 내는 400은 여기에 해당하지 않는다. 비즈니스 오류(`kr.moadream` 패키지의 `ErrorResponseException` 하위 클래스)는 직접 넣은 `detail`을 그대로 내린다. 화면은 `detail`이 아니라 `code`로 분기한다.

### JSON 규약

요청·응답 JSON은 아래를 따른다([ADR 0032](adr/0032-json-field-conventions.md)). 같은 매퍼를 쓰는 외부 연동 DTO에도 똑같이 적용된다. 외부 API가 다른 형식을 요구하면 그 연동에만 별도 매퍼를 쓴다. 전역 Jackson 설정(`application.yml`의 `spring.jackson`, `common.InstantJson`)이 지키게 하고, `common.JsonContractTest`·`common.InstantParamTest`가 고정한다. mock 프로필도 같다.

| 항목 | 규칙 | 예 |
|---|---|---|
| 필드 이름 | camelCase. record 컴포넌트 이름이 그대로 JSON 이름이 된다. `@JsonProperty`, `@JsonNaming`으로 바꾸지 않는다. | `"fundingId"` |
| null | 응답 필드는 값이 없어도 빼지 않고 `null`로 내린다. `@JsonInclude`를 붙이지 않는다. | `"memo": null` |
| 시각 | `Instant`만 쓴다. 응답은 UTC, 소수점 아래 6자리 고정 문자열이다. 요청 본문과 쿼리·경로 파라미터는 오프셋(`Z` 또는 `+09:00`)이 있는 ISO-8601 문자열만 받는다. 숫자 타임스탬프와 빈 문자열은 400이다. 쿼리·경로 값은 `Z`로 보낸다(`+09:00`의 `+`는 URL 인코딩하지 않으면 공백이 된다). `Instant`를 `Map` 키로 쓰지 않는다. | `"2026-12-20T03:00:00.000000Z"` |
| 날짜 | 날짜만 필요하면 `LocalDate`, `yyyy-MM-dd` 문자열이다. KST 기준 날짜다. | `"2026-12-20"` |
| enum | 상수 이름(`name()`) 문자열이다. 요청도 이름만 받고, 순서값(숫자)은 400이다. 화면 문구는 프론트가 이름에 맞춰 붙인다. | `"WAITING"` |
| 금액 | 원 단위 정수, JSON 숫자다(`long`). 문자열이나 소수로 내리지 않는다. | `"targetAmount": 300000` |
| 정수 요청 | 정수 필드에 소수를 보내면 400이다(`1.9`, `1e3` 모두, [ADR 0036](adr/0036-reject-float-for-integer-fields.md)). | |
| 모르는 요청 필드 | 무시한다. 거부해야 하는 API만 따로 설정한다. | |

- 전역 Jackson 설정을 바꾸거나 DTO·enum에서 위 규칙을 덮어쓰는 애노테이션을 쓰려면 ADR을 먼저 쓴다. 대상: `@JsonFormat`, `@DateTimeFormat`, `@JsonInclude`, `@JsonNaming`, 필드의 `@JsonProperty`, enum 상수의 `@JsonProperty`, enum의 `@JsonValue`·`@JsonCreator`, 직접 만든 `ValueSerializer`·`ValueDeserializer`.
- ProblemDetail 오류 응답은 이 규칙의 null 항목에서 예외다. 값이 없는 표준 필드(`type`, `instance` 등)는 빠진다.
- **`code` 목록 공유:** 프론트가 분기에 쓰는 `code`는 `documents/error-codes.md` 한 문서에 모은다. 새 `code`를 만드는 PR에서 그 문서와 해당 API의 Swagger 오류 응답 설명을 함께 고친다. HTTP 상태 이름으로 채워지는 `code`는 적지 않는다.

## 목록과 페이지네이션

건수가 늘어나는 목록(위시리스트, 모금 현황, 롤링페이퍼, 문의 내역 등)에 적용한다([ADR 0028](adr/0028-list-offset-pagination.md)).

- **요청:** 반드시 `kr.moadream.common.paging.PageQuery`를 `@Valid @ParameterObject PageQuery query`로 받는다. `PageQuery`는 메서드 파라미터로 직접 받고, 다른 요청 객체 안에 넣지 않는다. 쿼리 파라미터는 `page`(0부터, 기본 0)와 `size`(기본 20, 최대 100)뿐이다. 이름을 바꾸거나 기본값·최대값을 엔드포인트마다 다르게 두지 않는다. 빈 값(`page=`, `size=`)은 기본값이고, `sort` 등 정의하지 않은 파라미터는 무시한다.
- **범위 밖:** 음수 `page`, 1 미만이나 100 초과 `size`, 숫자가 아닌 값은 400 `BAD_REQUEST`다. 값을 조용히 고치지(clamp) 않는다. 마지막 페이지 뒤의 `page`는 오류가 아니라 빈 `items`다.
- **응답:** 반드시 `PageResponse<T>`를 반환하고, `PageResponse.of(items, query, totalCount)`로 만든다. `ResponseEntity`로 감싸지 않는다. 배열(`List<T>`)이나 직접 만든 목록 래퍼를 반환하지 않는다. `items`가 `size`보다 많으면 `of`가 예외를 던진다.
  ```json
  {"items": [], "page": 0, "size": 20, "totalCount": 45, "hasNext": true}
  ```
- **조회:** 한 페이지만 DB에서 읽는다(jOOQ `.limit(query.size()).offset(query.offset())`). 전체를 읽은 뒤 메모리에서 자르지 않는다. `totalCount`는 같은 조건의 `count`로 구한다.
- **정렬:** 엔드포인트마다 고정한다. 클라이언트 정렬 파라미터(`sort` 등)는 받지 않는다. 마지막 정렬 키는 반드시 `id`로 해 순서가 매번 같게 한다.
- **정렬 표기:** `*Api` 메서드의 `@Operation(description)`에 `정렬: ...` 한 줄로 쓴다. 예: `정렬: 확인 대기 먼저, 그다음 created_at 내림차순, id 내림차순`.
- **수작업 래퍼 금지:** 건수가 늘어나는 목록을 페이지 없이 `XxxResponse(List<Item> items)`처럼 감싸 반환하지 않는다. ArchUnit이 잡지 못하므로 리뷰에서 막는다.
- **예외:** 운영자가 관리하는 고정된 짧은 목록(FAQ)은 배열을 그대로 반환해도 된다. 고정 개수만 보여 주는 요약(예: 홈 상위 N개)은 페이지 목록이 아니므로 요약 응답 DTO 안의 배열로 둔다.

## mock

경로와 Swagger 설명은 `*Api` 인터페이스에 두고, 실제 컨트롤러와 mock 컨트롤러가 같은 인터페이스를 구현한다.

```java
@RequestMapping("/v1/fundings")
public interface FundingApi {

    @GetMapping("/{fundingId}")
    FundingResponse get(@PathVariable String fundingId);
}

@RestController
@Profile("!mock")
class FundingController implements FundingApi {
    // 서비스를 부른다
}

@RestController
@Profile("mock")
class FundingMockController implements FundingApi {

    @Override
    public FundingResponse get(String fundingId) {
        return new FundingResponse(fundingId, "에어팟 프로", 300000, 120000);
    }
}
```

API를 만들 때 mock 컨트롤러도 함께 만든다. API 전체를 아직 구현할 수 없으면 `*Api`, mock 컨트롤러, 그리고 `kr.moadream.common.NotFoundException`을 던지는 실제 컨트롤러를 둔다. 일부 값만 아직 없으면 실제 컨트롤러를 두고 빠진 값을 API 설명에 적는다([ADR 0038](adr/0038-real-controller-404-before-implementation.md)). mock 서버의 동작과 mock 데이터 규칙은 [mock 서버](mock.md)에 있다.

## 다른 회원의 리소스

본인만 볼 수 있거나 참여코드를 인증해야 볼 수 있는 리소스(참여코드 인증 전의 친구 몰래 펀딩, 개설자가 아닌 회원의 모금 현황, 다른 회원의 문의·참여 내역 등)에 적용한다.

- 조건을 만족하지 않는 요청에는 반드시 `kr.moadream.common.NotFoundException`을 던진다. 없는 ID에도 같은 예외를 던진다.
- 이 경우 403, 도메인별 NotFound 예외, 다른 `code`·`detail`을 쓰지 않는다. 응답은 아래 하나다.
  ```json
  {"status": 404, "title": "Not Found", "detail": "리소스를 찾을 수 없습니다.", "code": "NOT_FOUND"}
  ```
- 소유·참여코드 확인은 리소스 상태에 따른 다른 오류(409, 400 등)보다 먼저 한다. 확인 전에는 다른 오류를 내지 않는다.
- 이런 조회·수정·삭제 API에는 다른 회원의 ID 요청과 없는 ID 요청의 응답(상태, Content-Type, 본문)이 같은지 확인하는 테스트를 둔다.
- 403은 `kr.moadream.auth.adapter.inbound.web.SecurityConfig`, `kr.moadream.common.security.AdminApiSecurityConfiguration` 밖에서 쓰지 않는다. CI는 `HttpStatus.FORBIDDEN` 사용과 `@ResponseStatus(FORBIDDEN)`을 막는다. 숫자로 쓰는 403(`HttpStatus.valueOf(403)`, `ResponseEntity.status(403)`, `HttpServletResponse.SC_FORBIDDEN` 등)도 금지이고, 리뷰에서 확인한다.
- 이 절의 대상이 아닌 리소스는 도메인별 `*_NOT_FOUND`를 써도 된다.

## 엔티티와 테이블

- **PK:** 모든 엔티티는 `BaseEntity`를 상속한다. PK는 NanoID 12자(영문 대소문자와 숫자)이고, 저장할 때 자체 생성기(`NanoId`)가 채운다. 생성자나 필드 초기화로 ID를 넣지 않는다. 외부(URL, API)에도 이 ID를 그대로 쓴다. `@Id`, `@GeneratedValue`를 직접 쓰지 않는다.
- **공통 컬럼:** 모든 테이블에 아래 세 컬럼을 둔다. `created_at`, `updated_at`은 JPA로 저장·수정할 때 `Clock` 기준으로 자동으로 채워진다. JPA를 거치지 않는 쓰기(jOOQ, 시드 SQL)는 `id`와 두 시각을 직접 넣는다. DB 기본값은 없다.
  ```sql
  id         VARCHAR(12) PRIMARY KEY,
  created_at TIMESTAMPTZ NOT NULL,
  updated_at TIMESTAMPTZ NOT NULL,
  ```
- **시각:** DB는 `TIMESTAMPTZ`, Java는 `Instant`(`LocalDateTime` 금지), JSON은 위의 JSON 규약대로 UTC 소수점 6자리 문자열(`"2026-12-20T03:00:00.000000Z"`)이다. 정밀도는 마이크로초다(PostgreSQL 기준, `Clock` 빈도 마이크로초 단위).
- **현재 시각:** `Instant.now()` 등을 직접 부르지 않고 `Clock` 빈을 주입받아 `Instant.now(clock)`으로 얻는다. `now`에는 항상 `clock`을 넘기고, 날짜는 `LocalDate.now(clock.withZone(CommonConfig.KST))`처럼 KST로 얻는다. 테스트에서는 `@TestBean`으로 `Clock` 빈을 바꿔 시각을 고정한다.
- **날짜 계산:** 마감일처럼 날짜를 다룰 때는 `CommonConfig.KST`(Asia/Seoul)로 계산한다. 마감일이 12/20이면 마감 시각은 12/21 00:00 KST이고, 그 시각부터 마감이다.
- **금액:** 원 단위 정수다. Java `long`, DB `BIGINT`, JSON 숫자. 금액 필드 이름은 `...Amount` 또는 `...Price`로 끝낸다.
- **enum:** `@Enumerated(EnumType.STRING)`으로 저장하고 컬럼은 `VARCHAR`다. 순서값이나 PostgreSQL enum 타입은 쓰지 않는다.
- **삭제:** 기본은 물리 삭제다. 참여 내역과 입금 상태 이력은 지우지 않는다. 회원 탈퇴는 `WithdrawMemberUseCase`로 하고, 탈퇴 때 지울 데이터는 `MemberWithdrawnEvent`를 받아 지운다([ADR 0031](adr/0031-member-withdrawal.md)). 그 데이터를 쓰는 API는 `LockMemberUseCase.lockActive`로 회원 행을 잠그고, 탈퇴한 회원이면 404 `MEMBER_NOT_FOUND`(`MemberNotFoundException`)로 거절한다.

## 민감정보

계좌번호와 예금주 이름이 대상이다([ADR 0026](adr/0026-sensitive-data-column-encryption.md)).

- **저장:** 엔티티 필드에 `@Convert(converter = EncryptedStringConverter.class)`를 붙이고 컬럼은 `VARCHAR(255)`로 만든다. 암호화한 컬럼으로는 검색, 정렬, unique 제약을 할 수 없다. jOOQ로 읽으면 암호문이 나온다.
- **toString:** 이 값을 가진 요청·응답 DTO와 도메인 record는 `toString`을 재정의해 값을 가린다(`accountNumber=***`).
- **로그:** 요청 본문과 이 값을 로그에 남기지 않는다. 예외 메시지에도 넣지 않는다.
- **키:** 환경변수 `APP_CRYPTO_KEYS`, `APP_CRYPTO_ACTIVE_KEY_ID`로 넣는다. 교체 절차는 ADR 0026에 있다.

## 메일

[ADR 0039](adr/0039-mail-via-resend-smtp.md)를 따른다.

- **발송:** `kr.moadream.mail.application.port.inbound.SendMailUseCase.send(Mail)`로만 보낸다. `JavaMailSender`를 직접 쓰지 않는다.
- **시점:** 트랜잭션 안에서 불러도 된다. 커밋된 뒤 다른 스레드에서 나가고, 롤백되면 나가지 않는다. 실패해도 예외가 올라오지 않고 다시 보내지도 않는다.
- **받는 사람:** 한 통에 한 명이다. 여러 명이면 사람마다 부른다.
- **템플릿:** `src/main/resources/mail/{이름}.html`에 두고 `{{이름}}` 자리에 값을 넣는다. 값은 HTML로 해석되지 않게 바뀌어 들어간다. 템플릿마다 값을 채워 그려 보는 테스트를 둔다.
- **로그:** 메일 주소, 제목, 본문을 로그와 예외 메시지에 넣지 않는다.

## DB

- **스키마 변경:** Flyway로 한다(`src/main/resources/db/migration/V{번호}__{설명}.sql`, 하위 폴더도 된다). 번호는 `develop`의 마지막 번호 다음이고, 열린 PR끼리 겹치면 나중에 머지하는 쪽이 rebase하며 번호를 올린다. 앱은 스키마를 만들지 않고 검증만 한다(`ddl-auto: validate`).
- **쓰기와 조회:** 쓰기는 JPA로 한다. 메서드 이름 쿼리로 안 되는 조회는 jOOQ로 쓰고, `@Query`는 쓰지 않는다.
- **jOOQ 코드:** 빌드 때 마이그레이션 SQL에서 자동으로 생성된다(`kr.moadream.jooq`). DB 접속은 필요 없다. jOOQ가 해석하지 못하는 구문(PL/pgSQL 함수 등)은 `-- [jooq ignore start]`와 `-- [jooq ignore stop]` 사이에 둔다. 테이블·컬럼을 만들거나 바꾸는 구문은 넣지 않는다. 넣으면 생성 코드에서 빠진다.
- **SQL 문자열 금지:** 문자열을 받는 jOOQ API(`where("...")` 등)는 쓰지 않는다. 생성된 테이블과 컬럼으로 쿼리를 만든다.
- **flush:** JPA로 쓴 직후 같은 트랜잭션에서 jOOQ로 읽으려면 먼저 flush한다.
- **시간 타입:** 시각 규칙은 위의 엔티티와 테이블 절을 따른다. `timestamptz` 컬럼은 jOOQ에서 `OffsetDateTime`으로 생성된다.
- **트랜잭션:** 서비스가 연다.

## 테이블 쓰기 담당

테이블마다 쓰기(생성·수정·삭제)는 담당 도메인의 서비스 한곳에서만 한다. 다른 도메인은 그 서비스를 부른다. 기능 담당자가 테이블을 만들 때 아래에 적는다.

| 테이블 | 쓰기 담당 도메인(패키지) | 담당자 |
|---|---|---|
| members | member | 강민철 |
| refresh_tokens | auth | 강민철 |
| `faqs` | `faq` | 14-105 |
| `inquiries` | `support` | 14-74 |
| `terms` | `terms` | 14-43 |
| `member_terms_agreements` | `terms` | 14-43 |
| wish_items | wish | 강민철 |
| account_holder_lookups | funding | 이유훈 |
| `fundings` | `funding` | 14-58 |
| `funding_items` | `funding` | 14-58 |
| `funding_accesses` | `funding` | 14-120 |
| `funding_participations` | `funding` | 14-65 |
| banks | 없음. 마이그레이션으로만 넣고 고친다 | 이유훈 |
| `participation_code_attempts` | `funding` | 14-52 |

백오피스는 테이블에 쓰지 않는다. FAQ, 약관, 회원, 펀딩은 관리자 API([FAQ](faq-admin-api.md), [약관](terms-admin-api.md), [회원](member-admin-api.md), [펀딩](funding-admin-api.md))를 부른다.

## 정기 작업

무중단 배포 중이거나 인스턴스를 늘리면 앱이 둘 이상 떠서 정기 작업이 인스턴스마다 돈다([ADR 0030](adr/0030-scheduled-job-single-run.md)).

- **시간에 따른 상태:** 마감, 기간 만료처럼 시각만으로 정해지는 상태는 저장하지 않는다. 조회할 때 `Clock`의 현재 시각과 비교해 계산한다. 이를 위한 정기 작업을 만들지 않는다.
- **정기 작업이 꼭 필요할 때:** `@Scheduled` 메서드에는 반드시 ShedLock `@SchedulerLock(name = "...")`을 함께 붙여 한 인스턴스에서만 돌린다. `@Scheduled`를 담은 직접 만든 애너테이션도 같다. `name`은 작업마다 다르게 짓는다.
- **다른 방법 금지:** `TaskScheduler`, `SchedulingConfigurer`, `ScheduledTaskRegistrar`, `ScheduledExecutorService`(`Executors.new*Scheduled*`), `java.util.Timer`로 정기 작업을 만들지 않는다. 이벤트 리스너나 `@Async` 안에서 도는 반복 루프도 금지이고, 이것은 CI가 아니라 리뷰가 본다. 정기 작업이 아닌 용도(예: WebSocket heartbeat)로 꼭 써야 하면 ADR을 쓰고 ArchUnit 규칙에 그 클래스만 허용한다.
- **멱등:** 정기 작업은 두 번 돌아도 결과가 같게 만든다. "지난 실행 이후 들어온 것"이 아니라 "지금 처리 대상인 것 전부"를 조건으로 찾고, 처리한 행은 상태를 바꿔 다시 잡히지 않게 한다. 실행을 한 번 건너뛰어도 다음 실행이 밀린 것을 처리해야 한다.
- **처음 도입할 때** 한 PR에서 아래를 함께 한다.
  - 의존성 `shedlock-spring`, `shedlock-provider-jdbc-template`을 추가한다. ShedLock은 Boot BOM에 없으므로 7.x(Spring 7·Boot 4 대응) 버전을 직접 고정한다(`shedlock-bom`도 된다). springdoc처럼 "Boot BOM을 따른다"의 예외다.
  - Flyway로 `shedlock` 테이블을 ShedLock 공식 PostgreSQL DDL 그대로 만든다. 시각 컬럼(`lock_until`, `locked_at`)은 `TIMESTAMP`(시간대 없음)이다. ShedLock이 UTC 기준 시간대 없는 값으로 읽고 쓰므로 `TIMESTAMPTZ`로 바꾸면 세션 시간대만큼 락 시각이 어긋난다. 시각 규칙(`TIMESTAMPTZ`)과 공통 컬럼 규칙의 유일한 예외이고, 스키마 검사(`SchemaConventionTest`)는 이 테이블을 뺀다.
  - 설정 클래스에 `@EnableScheduling`과 `@EnableSchedulerLock(defaultLockAtMostFor = "...")`을 붙이고, `JdbcTemplateLockProvider`는 DB 시각을 쓰게 설정한다(`usingDbTime()`).
  - `lockAtMostFor`는 작업의 최장 시간보다 넉넉하게 잡는다. `lockAtLeastFor`는 작업이 금방 끝나도 다른 인스턴스가 같은 회차를 다시 돌지 않게 수 초 이상으로 잡는다.

## 테스트

- 컨트롤러 슬라이스 테스트(`@WebMvcTest`)에는 `@AutoConfigureMockMvc(addFilters = false)`를 붙인다. 필터까지 거치는 동작은 `@SpringBootTest`로 확인한다.

## CI가 막는 것

| 도구 | 규칙 |
|---|---|
| Checkstyle | 들여쓰기 4칸, 미사용·와일드카드 import |
| ArchUnit | DTO의 엔티티 의존, 컨트롤러의 Repository·엔티티 의존, 컨트롤러의 `@Transactional`, 도메인 사이 패키지 순환, `@Query`·`@NativeQuery`, 문자열을 받는 jOOQ API, `LocalDateTime`, 현재 시각 직접 호출, 정해진 두 클래스 밖의 `HttpStatus.FORBIDDEN`·`@ResponseStatus(FORBIDDEN)`, `BaseEntity` 미상속·직접 정의한 PK, `*Api` 메서드의 `PageQuery` 파라미터와 `PageResponse` 반환 불일치(`ResponseEntity`로 감싼 것 포함), `PageQuery` 파라미터의 `@Valid`·`@ParameterObject` 누락, `*Api`·컨트롤러의 Spring Data 페이지 타입(`org.springframework.data.domain`·`web`: `Pageable`, `Page`, `PagedModel`, `@PageableDefault` 등), 이름이 `Amount`·`Price`로 끝나는데 `long`·`Long`이 아닌 필드, 문자열이 아닌 enum 저장, `@SchedulerLock` 없는 `@Scheduled`(메타 애너테이션 포함), `TaskScheduler`·`SchedulingConfigurer`·`ScheduledTaskRegistrar`·`ScheduledExecutorService`·`Timer` 사용, 헥사고날 경계(domain의 `java.*` 밖 의존(`kr.moadream.common.Policy`는 허용), application→adapter, adapter.inbound↔adapter.outbound, 다른 도메인의 port.inbound 밖 의존) |
| 스키마 검사 | 시간대 없는 `TIMESTAMP` 컬럼, `id VARCHAR(12)` PK·`created_at`·`updated_at`이 없는 테이블 (마이그레이션을 적용한 실제 DB로 검사, `shedlock`은 제외) |
