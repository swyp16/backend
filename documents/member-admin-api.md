# 회원 관리자 API

백오피스 회원 관리(14-108)가 부르는 API다. member 업무가 `members`를 쓰고, 백오피스는 이 API만 부른다. 호출 방법(서버 간 인증)은 [FAQ 관리자 API 연동](faq-admin-api.md)과 같다.

## HTTP 계약

| 메서드와 경로 | 성공 |
|---|---|
| `GET /v1/admin/members` | 200, 회원 목록 페이지 |
| `GET /v1/admin/members/counts` | 200, 상태별 회원 수 |
| `GET /v1/admin/members/{id}` | 200, 회원 하나. 탈퇴 회원도 돌려준다 |
| `POST /v1/admin/members/{id}/withdraw` | 204. 이미 탈퇴한 회원도 204이고 아무것도 바꾸지 않는다 |

- 성공 응답은 `application/json`(목록·건수·상세) 또는 본문 없는 204(탈퇴)다. Swagger에는 나오지 않는다.
- 시각은 ISO-8601 UTC 문자열이고 소수점 아래는 6자리로 고정이다(`2026-12-01T09:30:00.123456Z`, `2026-12-02T01:00:00.000000Z`).
- null일 수 있는 필드(`email`, `withdrawnAt`)는 키를 빼지 않고 `null`로 보낸다.
- enum 값은 모두 대문자다. 소문자는 400이다.

### 목록 `GET /v1/admin/members`

페이지 요청(`page`, `size`)과 응답(`items`, `page`, `size`, `totalCount`, `hasNext`)은 [코딩 규칙의 목록과 페이지네이션](coding-rules.md#목록과-페이지네이션)을 따른다. 그 밖에 아래 필터를 받는다.

| 파라미터 | 값 | 없을 때 | 규칙 |
|---|---|---|---|
| `q` | 문자열, 길이 100 이하(Java 문자열 길이, 즉 UTF-16 코드 단위 기준. 앞뒤 공백을 포함한 원문 길이) | 조건 없음 | 앞뒤 공백을 뺀 뒤 비면 조건 없음. 다음 중 하나라도 맞으면 포함: 이름 부분 일치(대소문자 무시), 이메일 부분 일치(대소문자 무시), 회원 ID 정확히 일치(대소문자 구분). `%`, `_`, `\`는 글자 그대로 찾는다. 길이가 100을 넘거나 제어문자(NUL, 탭, 줄바꿈 등)가 있으면 400 |
| `provider` | `GOOGLE` `KAKAO` `NAVER` | 전체 | 빈 값(`provider=`)은 없음과 같다. 그 밖은 400 |
| `status` | `ACTIVE` `WITHDRAWN` | 전체 | `ACTIVE`는 탈퇴하지 않은 회원. 빈 값은 없음과 같다. 그 밖은 400 |

- 정렬은 가입 시각(`created_at`) 내림차순, 같으면 `id` 내림차순으로 고정이다. 정렬 파라미터는 없다.
- `totalCount`는 `q`·`provider`·`status`를 모두 적용한 건수다.
- 항목은 상세의 회원 객체와 같은 모양이다.

```json
{
  "items": [
    {
      "id": "aB3dE5fG7hJ9",
      "provider": "KAKAO",
      "name": "김유나",
      "email": "yuna@kakao.com",
      "joinedAt": "2026-12-02T01:00:00.000000Z",
      "termsAgreedAt": "2026-12-02T01:00:00.000000Z",
      "withdrawnAt": null
    },
    {
      "id": "Zx8Yw7Vu6Ts5",
      "provider": "GOOGLE",
      "name": "탈퇴한 사용자",
      "email": null,
      "joinedAt": "2026-12-01T09:30:00.123456Z",
      "termsAgreedAt": "2026-12-01T09:30:00.123456Z",
      "withdrawnAt": "2026-12-03T02:00:00.000000Z"
    }
  ],
  "page": 0,
  "size": 20,
  "totalCount": 2,
  "hasNext": false
}
```

### 상태별 건수 `GET /v1/admin/members/counts`

- `q`, `provider`를 받는다. 규칙은 목록과 같다. `status`, `page`, `size`는 받지 않는다(보내도 무시한다).
- `activeCount`는 탈퇴하지 않은 회원 수, `withdrawnCount`는 탈퇴한 회원 수다. `q`·`provider`만 적용한다.

```json
{"activeCount": 21, "withdrawnCount": 4}
```

### 상세 `GET /v1/admin/members/{id}`

| 필드 | 타입 | 뜻 |
|---|---|---|
| `id` | string | 회원 ID(NanoID 12자) |
| `provider` | `GOOGLE`/`KAKAO`/`NAVER` | 가입 경로 |
| `name` | string | 저장된 이름. 탈퇴 회원은 `"탈퇴한 사용자"` |
| `email` | string \| null | 없거나 탈퇴했으면 null |
| `joinedAt` | Instant | 가입 일시 |
| `termsAgreedAt` | Instant | 약관 동의 일시 |
| `withdrawnAt` | Instant \| null | 탈퇴 일시. null이면 활동 회원 |

- 탈퇴 여부는 `withdrawnAt != null`로만 판단한다. 따로 `status` 필드는 없다.
- 이름은 저장된 값을 검증하거나 바꾸지 않고 그대로 돌려준다.
- 없는 ID는 404 `MEMBER_NOT_FOUND`다. ID 형식은 검사하지 않는다.

### 탈퇴 `POST /v1/admin/members/{id}/withdraw`

- 요청 본문이 없다. 성공은 본문 없는 204다.
- 탈퇴 처리는 본인 탈퇴(`DELETE /v1/members/me`)와 같은 member 유스케이스가 한다.
- 없는 ID는 404 `MEMBER_NOT_FOUND`다.

## 오류

오류는 ProblemDetail(`application/problem+json`)에 `code`를 붙여 보낸다.

| 상태 | code | 상황 |
|---|---|---|
| 400 | `BAD_REQUEST` | 목록·건수 파라미터 규칙 위반 |
| 401 | `UNAUTHORIZED` | 인증 정보 누락·실패 |
| 404 | `MEMBER_NOT_FOUND` | 상세·탈퇴 대상 없음 |
| 404 | `NOT_FOUND` | 없는 경로 |
| 406 | `NOT_ACCEPTABLE` | `Accept`에 `application/json`과 맞는 타입(`*/*`, `application/*` 포함)이 하나도 없음. `q=0`은 거절로 보지 않는다(예: `application/json;q=0, */*;q=1`은 목록 200, 탈퇴 204) |

## mock

호출 방법은 실제 서버와 같다([FAQ 관리자 API 연동](faq-admin-api.md)).

mock 프로필은 필터와 관계없이 `Mock0Member1` 한 명만 있는 것처럼 응답한다. 목록은 첫 페이지(`page=0`)에 그 회원을 돌려주고(`totalCount` 1), 그 뒤 페이지는 빈 목록이다. 건수는 활동 1명, 탈퇴 0명이다. 상세는 ID와 관계없이 그 회원이고, 탈퇴는 아무것도 바꾸지 않는다. 404는 없다. 파라미터 검증(400)은 실제 서버와 같다.
