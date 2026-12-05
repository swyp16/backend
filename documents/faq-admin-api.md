# FAQ 관리자 API 연동 초안

14-105 백엔드의 FAQ 업무가 `faqs`의 쓰기를 담당한다. 14-107 백오피스는 운영자 화면을 제공하고 백엔드 관리자 API를 호출한다.

## 제공 상태

현재 관리자 목록·상세·등록·수정·노출 변경은 백엔드 내부 유스케이스로 제공한다. 서비스 간 인증·인가 정책이 확정될 때까지 아래 경로는 등록하지 않는다. 현재 백엔드에서 해당 경로를 요청하면 404 응답을 받는다.

백오피스 운영자 로그인과 백엔드가 백오피스 요청에 부여할 권한은 별도로 적용한다. 연동 전에 인증 자격 증명과 헤더, 백오피스 서비스에 부여할 권한, 운영자 식별 및 감사 로그 전달 기준을 확정한다. 회원용 JWT와 백오피스 로그인 세션은 관리자 API에 사용할 자격 증명으로 정의되어 있지 않다.

## HTTP 계약 제안

| 메서드와 경로 | 요청 JSON | 성공 |
|---|---|---|
| `GET /v1/admin/faqs` | 없음 | 200, 숨긴 항목을 포함한 전체 FAQ 배열 |
| `GET /v1/admin/faqs/{id}` | 없음 | 200, 수정 화면에 사용할 단일 FAQ |
| `POST /v1/admin/faqs` | `{"question":"질문","answer":"답변"}` | 201, 저장된 FAQ |
| `PATCH /v1/admin/faqs/{id}` | `{"question":"수정한 질문","answer":"수정한 답변"}` | 200, 수정한 FAQ |
| `PATCH /v1/admin/faqs/{id}/visibility` | `{"visible":false}` 또는 `{"visible":true}` | 200, 요청한 노출 상태가 반영된 FAQ |

JSON 요청에는 `Content-Type: application/json`을 사용한다. `Accept`에는 성공 응답의 `application/json`과 오류 응답의 `application/problem+json`을 사용할 수 있다. 인증 정보의 전달 방식과 헤더는 팀 결정 뒤 이 계약에 반영한다.

관리자 응답의 각 항목은 다음 형식으로 제공할 예정이다.

```json
{
  "id": "a1B2c3D4e5F6",
  "question": "질문",
  "answer": "답변",
  "displayOrder": 2,
  "visible": true,
  "updatedAt": "2026-12-05T06:00:00Z"
}
```

- 등록과 내용 수정은 공백이 아닌 `question`, `answer`를 모두 요구한다. 노출 상태만 바꿀 때는 `visible`에 JSON 불리언을 명시한다. 같은 상태를 다시 지정해도 상태는 그대로다.
- ID는 서버가 NanoID 12자로 생성한다. 등록은 숨긴 FAQ를 포함한 최대 표시 순서 다음에 배치한다. 처음 등록하는 항목의 표시 순서는 0이다. 수정·숨김·재노출은 표시 순서를 보존한다.
- 신규 FAQ는 기존 기본값에 따라 노출 상태로 등록한다. 명시적 게시 승인 방식, 콘텐츠 길이 상한, 초기 데이터 적재는 팀 확인 사항이다.
- 목록은 `displayOrder`, `id` 오름차순을 따른다. 결과가 없으면 `[]`를 반환한다. 백오피스는 같은 목록에서 전체·노출·숨김 필터와 건수를 표시할 수 있다. 단일 FAQ는 ID로 읽는다.

### 표시 순서와 트랜잭션

PostgreSQL 단일 `bigint` advisory lock 키 `0x464151`은 FAQ 표시 순서 할당에 예약한다. 같은 DB를 쓰는 모든 백엔드 인스턴스는 동일한 키를 사용한다. 관리자 등록은 `READ COMMITTED` 트랜잭션에서 잠금을 획득한 뒤 최대 표시 순서를 조회하고 저장한다. 잠금은 커밋 또는 롤백 시 해제된다. FAQ를 직접 삽입하는 별도 작성자는 이 직렬화에 참여하지 않으므로 14-107은 백엔드 등록 경로를 사용한다.

## HTTP 오류 계약 제안

오류는 ADR 0009의 ProblemDetail로 응답한다. `type`, `title`, `status`, `detail`, `instance`와 `code`를 사용한다.

| 상태 | 코드 | 상황 |
|---|---|---|
| 400 | `BAD_REQUEST` | 잘못된 JSON, 필수값 누락·공백, 잘못된 필드 타입 |
| 401 | `UNAUTHORIZED` | 인증 정보 누락·실패 |
| 403 | `FORBIDDEN` | 인증된 호출자에게 FAQ 관리자 권한이 없음 |
| 404 | `FAQ_NOT_FOUND` | 상세 조회 또는 변경할 FAQ가 없음 |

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

인증 연동 뒤의 401·403 응답은 확정된 정책에 따라 구현하고 검증한다. 현재 내부 유스케이스는 입력 위반을 `IllegalArgumentException`으로, 없는 FAQ를 `FaqNotFoundException`으로 전달한다. HTTP 어댑터를 연결할 때 이 결과를 공통 오류 응답으로 변환한다.

## 14-107 백오피스 연결

목록과 상세 화면은 조회 API를 사용한다. 등록·수정·숨김·재노출은 대응하는 API를 호출하고 응답으로 화면을 갱신한다. 화면 유효성 검사는 사용자 피드백에 사용하고, 저장 여부와 표시 순서는 백엔드 응답을 기준으로 한다. 기존 직접 DB 쓰기 경로의 전환은 관리자 인증과 API가 준비된 뒤 진행한다.
