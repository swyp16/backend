# FAQ 관리자 API 연동

14-105 백엔드의 FAQ 업무가 `faqs`의 쓰기를 담당한다. 14-107 백오피스는 운영자 화면을 제공하고 백엔드 관리자 API를 호출한다.

## 제공 상태

관리자 목록·상세·등록·수정·노출 변경은 아래 HTTP 경로로 제공한다. 백오피스의 Spring Security 세션은 운영자 화면 로그인에 사용한다. 백엔드는 백오피스 서버가 보낸 요청을 별도의 공유 비밀키로 인증한다.

## 서버 간 인증

- 백엔드는 외부 설정 `app.admin.secret-key` 또는 환경변수 `APP_ADMIN_SECRET_KEY`에서 키를 받는다. 비어 있으면 관리자 요청은 모두 401이다.
- 운영 키는 암호학적으로 안전한 난수 생성기로 최소 32바이트를 생성해 URL-safe Base64 등의 HTTP 헤더에 사용할 수 있는 문자열로 인코딩한다. 비밀 저장소에서 양쪽 서버에 주입한다.
- 백오피스의 전용 서버 측 `RestClient`가 모든 관리자 FAQ 요청에 `X-Backoffice-Secret-Key` 헤더를 한 번 추가한다. 배포 환경은 같은 값을 백오피스의 외부 설정에도 주입한다. 키는 TLS로 보호되는 연결에서 보내고 응답, 브라우저, HTML과 로그에 포함하지 않는다.
- 백엔드는 `/v1/admin/**` 전용 무상태 보안 체인에서 키를 확인하고 `BACKOFFICE_ADMIN` 권한을 부여한다. 회원 JWT나 브라우저 세션으로 이 권한을 얻을 수 없다. 이 체인의 CSRF 예외는 비밀키를 사용하는 서버 간 관리자 요청에만 적용된다. 백오피스의 운영자 화면은 기존 세션과 CSRF 정책을 적용한다.
- `mock` 프로필도 동일한 키를 요구한다. 관리자 목업은 고정 목록과 예시 변경 응답을 제공하며, 목업 변경 응답을 실제로 저장하지 않는다.

## HTTP 계약

| 메서드와 경로 | 요청 JSON | 성공 |
|---|---|---|
| `GET /v1/admin/faqs` | 없음 | 200, 숨긴 항목을 포함한 전체 FAQ 배열 |
| `GET /v1/admin/faqs/{id}` | 없음 | 200, 수정 화면에 사용할 단일 FAQ |
| `POST /v1/admin/faqs` | `{"question":"질문","answer":"답변"}` | 201, 저장된 FAQ |
| `PATCH /v1/admin/faqs/{id}` | `{"question":"수정한 질문","answer":"수정한 답변"}` | 200, 수정한 FAQ |
| `PATCH /v1/admin/faqs/{id}/visibility` | `{"visible":false}` 또는 `{"visible":true}` | 200, 요청한 노출 상태가 반영된 FAQ |

JSON 요청에는 `Content-Type: application/json`을 사용한다. 중복 JSON 키는 400으로 거절한다. `Accept`를 지정할 때는 `application/json, application/problem+json`을 함께 허용한다. 관리자 쓰기 요청에서 성공 응답 `application/json`을 허용하지 않으면 유스케이스를 실행하기 전에 406으로 거절한다. 성공 응답은 미디어 매개변수가 없는 JSON이므로 `profile` 등을 요구하는 범위는 일치하지 않는다. 일치하는 범위 중 가장 구체적인 범위의 품질 값을 적용한다. `application/json;q=0, */*;q=1`은 406이고, `application/json;profile=example;q=0, application/json;q=1`은 일반 JSON을 허용한다.

관리자 응답의 각 항목은 다음 형식으로 제공한다.

```json
{
  "id": "a1B2c3D4e5F6",
  "question": "질문",
  "answer": "답변",
  "displayOrder": 2,
  "visible": true,
  "updatedAt": "2026-12-05T06:00:00.000000Z"
}
```

- 등록과 내용 수정은 공백이 아닌 `question`, `answer`를 모두 요구한다. 노출 상태만 바꿀 때는 `visible`에 JSON 불리언을 명시한다. 같은 상태를 다시 지정해도 상태는 그대로다.
- ID는 서버가 NanoID 12자로 생성한다. 등록은 숨긴 FAQ를 포함한 최대 표시 순서 다음에 배치한다. 처음 등록하는 항목의 표시 순서는 0이다. 수정·숨김·재노출은 표시 순서를 보존한다.
- 신규 FAQ는 등록 즉시 노출한다. 초기 FAQ는 Flyway 대신 백오피스 운영자가 등록한다. 새 DB의 목록은 등록 전까지 비어 있다.
- 질문은 최대 50자, 답변은 최대 500자다. 등록 또는 수정 요청이 이 상한을 넘으면 400 `BAD_REQUEST`를 반환하고 저장하지 않는다.
- 목록은 `displayOrder`, `id` 오름차순을 따른다. 결과가 없으면 `[]`를 반환한다. 백오피스는 같은 목록에서 전체·노출·숨김 필터와 건수를 표시할 수 있다. 단일 FAQ는 ID로 읽는다.

### 표시 순서와 트랜잭션

PostgreSQL 단일 `bigint` advisory lock 키 `0x464151`은 FAQ 표시 순서 할당에 예약한다. 같은 DB를 쓰는 모든 백엔드 인스턴스는 동일한 키를 사용한다. 관리자 등록은 `READ COMMITTED` 트랜잭션에서 잠금을 획득한 뒤 최대 표시 순서를 조회하고 저장한다. 잠금은 커밋 또는 롤백 시 해제된다. FAQ를 직접 삽입하는 별도 작성자는 이 직렬화에 참여하지 않으므로 14-107은 백엔드 등록 경로를 사용한다.

내용 수정과 노출 변경은 대상 행을 잠근다. 변경은 DB에서 처리된 순서대로 적용된다(Last Write Wins). 화면을 열었을 때의 상태나 버전을 비교하지 않으므로, 오래된 수정 요청이 나중에 처리되면 공개 중인 FAQ의 새 질문·답변을 덮어쓸 수 있다. 내용 수정은 현재 노출 상태를 유지한다. 예전 재노출 요청이 더 최근의 숨김 이후에 처리되면 FAQ가 다시 공개될 수 있으므로 백오피스는 변경 요청을 자동 재시도하지 않는다.

등록이 커밋된 뒤 응답을 받지 못한 경우에는 운영자가 목록에서 저장 여부를 확인한 뒤 다시 제출한다. 같은 요청을 재제출하면 별도 FAQ가 등록되어 즉시 노출될 수 있다. 서버 측 멱등성은 별도 요구사항이다.

## HTTP 오류 계약

오류는 ADR 0009의 ProblemDetail로 응답한다. `type`, `title`, `status`, `detail`, `instance`와 `code`를 사용한다.

| 상태 | 코드 | 상황 |
|---|---|---|
| 400 | `BAD_REQUEST` | 잘못된 JSON, 필수값 누락·공백, 잘못된 필드 타입, 질문·답변 길이 상한 초과 |
| 401 | `UNAUTHORIZED` | 인증 정보 누락·실패 |
| 403 | `FORBIDDEN` | 인증된 호출자에게 FAQ 관리자 권한이 없음 |
| 404 | `FAQ_NOT_FOUND` | 상세 조회 또는 변경할 FAQ가 없음 |
| 406 | `NOT_ACCEPTABLE` | 요청의 `Accept`가 API의 성공 응답 형식을 허용하지 않음 |

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "FAQ를 찾을 수 없습니다.",
  "instance": "/v1/admin/faqs/a1B2c3D4e5F6",
  "code": "FAQ_NOT_FOUND"
}
```

현재 인증 수단에서 정상 키는 관리자 권한을 함께 부여한다. 키가 누락되거나 틀렸으면 401이고, 인증은 됐으나 요구 권한이 없는 요청의 공통 상태는 403이다. 별도의 FAQ 변경 이력이나 감사 로그 테이블은 두지 않는다.

## 배포 및 롤백

숨김 FAQ가 존재하는 DB에는 공개 조회에서 노출 상태를 필터링하는 버전만 서비스한다. `640b3fb`처럼 노출 필터가 없던 버전은 혼합 배포 및 롤백 대상에서 제외한다.

## 14-107 백오피스 연결

백엔드 관리자 API는 구현되어 있다. [백오피스 PR #4](https://github.com/swyp16/backoffice/pull/4)는 머지 없이 닫혔다. 그 PR의 클라이언트에는 `faqServiceAuthentication` 인터셉터를 주입하는 지점이 있고, 키를 읽어 헤더에 넣는 구현과 실제 환경의 종단 간 검증은 14-107에 남아 있다.

14-107의 연결 계획은 `BACKOFFICE_FAQ_BASE_URL`을 백엔드 주소로 설정하고, `BACKOFFICE_FAQ_SECRET_KEY`에 백엔드의 `APP_ADMIN_SECRET_KEY`와 같은 값을 주입하는 것이다. 백오피스 인터셉터는 이 값을 `X-Backoffice-Secret-Key` 헤더로 보낸다. 외부 설정과 인터셉터를 준비한 뒤 `BACKOFFICE_FAQ_ENABLED=true`로 활성화하고, 운영자 로그인부터 등록·수정·노출 변경과 공개 조회 반영까지 검증한다. 쓰기 요청을 자동 재시도하지 않는다. 표시 순서와 저장 결과는 백엔드 응답을 기준으로 한다.
