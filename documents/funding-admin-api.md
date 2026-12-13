# 펀딩 관리자 API

백오피스 펀딩 관리(14-121)가 부르는 API다. 조회만 한다. funding 업무가 `fundings`를 쓰고, 백오피스는 이 API만 부른다. 호출 방법(서버 간 인증)은 [FAQ 관리자 API 연동](faq-admin-api.md)과 같다.

## HTTP 계약

| 메서드와 경로 | 성공 |
|---|---|
| `GET /v1/admin/fundings` | 200, 펀딩 목록 페이지 |
| `GET /v1/admin/fundings/{id}` | 200, 펀딩 하나 |

- 성공 응답은 `application/json`이다. Swagger에는 나오지 않는다.
- 시각은 ISO-8601 UTC 문자열이고 소수점 아래는 6자리로 고정이다(`2026-12-03T02:00:00.000000Z`). 날짜(`endDate`)는 KST 날짜 `yyyy-MM-dd`다.
- null일 수 있는 필드(`canceledAt`, 상품의 `storeName`·`url`)는 키를 빼지 않고 `null`로 보낸다.
- enum 값은 모두 대문자다. 소문자는 400이다.
- `status`는 저장된 값이 아니라 지금 상태다. 마감 시각이 지난 진행 중 펀딩은 `FAILED`로 나온다([ADR 0030](adr/0030-scheduled-job-single-run.md)).
- **참여 기능(14-65)이 들어오기 전까지** 참여 내역이 없어 `PARTICIPATION_CLOSED`는 나오지 않고, 모인 금액과 참여자도 주지 않는다.

### 목록 `GET /v1/admin/fundings`

페이지 요청(`page`, `size`)과 응답(`items`, `page`, `size`, `totalCount`, `hasNext`)은 [코딩 규칙의 목록과 페이지네이션](coding-rules.md#목록과-페이지네이션)을 따른다. 그 밖에 아래 필터를 받는다.

| 파라미터 | 값 | 없을 때 | 규칙 |
|---|---|---|---|
| `q` | 문자열, 길이 100 이하 | 조건 없음 | 앞뒤 공백을 뺀 뒤 비면 조건 없음. 다음 중 하나라도 맞으면 포함: 펀딩 ID 정확히 일치, 참여코드 정확히 일치(대문자), 받는 사람 이름 부분 일치(대소문자 무시). `%`, `_`, `\`는 글자 그대로 찾는다. 길이가 100을 넘거나 제어문자가 있으면 400 |
| `status` | `IN_PROGRESS` `PARTICIPATION_CLOSED` `ACHIEVED` `FAILED` `CANCELED` | 전체 | 지금 상태로 거른다. 빈 값은 없음과 같다. 그 밖은 400 |
| `type` | `MY_WISH` `SURPRISE` | 전체 | 빈 값은 없음과 같다. 그 밖은 400 |
| `ownerId` | 문자열, 길이 12 이하 | 전체 | 개설자 회원 ID 정확히 일치. 회원 상세에서 그 회원이 연 펀딩을 볼 때 쓴다 |

- 정렬은 개설 시각(`created_at`) 내림차순, 같으면 `id` 내림차순으로 고정이다.
- `totalCount`는 필터를 모두 적용한 건수다.

```json
{
  "items": [
    {
      "id": "aB3dE5fG7hJ9",
      "type": "SURPRISE",
      "status": "IN_PROGRESS",
      "recipientName": "지윤",
      "ownerId": "Zx8Yw7Vu6Ts5",
      "goalAmount": 189000,
      "endDate": "2026-12-24",
      "openedAt": "2026-12-03T02:00:00.000000Z"
    }
  ],
  "page": 0,
  "size": 20,
  "totalCount": 1,
  "hasNext": false
}
```

### 상세 `GET /v1/admin/fundings/{id}`

| 필드 | 타입 | 뜻 |
|---|---|---|
| `id` | string | 펀딩 ID(NanoID 12자) |
| `type` | `MY_WISH`/`SURPRISE` | 내 위시 펀딩 / 친구 몰래 펀딩 |
| `status` | 위의 다섯 값 | 지금 상태 |
| `recipientName` | string | 받는 사람 이름 |
| `ownerId` | string | 개설자 회원 ID. [회원 관리자 API](member-admin-api.md)로 회원을 찾는다 |
| `goalAmount` | number | 목표 금액(원) |
| `endDate` | date | 마감일(KST). 다음 날 00:00 KST부터 마감이다 |
| `openedAt` | Instant | 개설 일시 |
| `extensionCount` | number | 기간을 연장한 횟수(0~3) |
| `canceledAt` | Instant \| null | 취소 일시. 취소하지 않았으면 null |
| `participationCode` | string | 참여코드 6자리 |
| `bankCode` | string | 받을 계좌의 은행 코드 3자리 |
| `maskedAccountNumber` | string | 끝 4자리만 남기고 `*`로 가린 계좌번호. 4자리 이하면 모두 가린다 |
| `maskedHolderName` | string | 첫 글자만 남기고 `*`로 가린 예금주 이름 |
| `items` | array | 상품. 개설할 때 정한 순서이고 첫 상품이 대표 상품이다 |
| `items[].name` | string | 상품 이름 |
| `items[].price` | number | 가격(원) |
| `items[].storeName` | string \| null | 판매처 |
| `items[].url` | string \| null | 상품 주소 |

- 계좌번호와 예금주 원문은 주지 않는다. 원문이 필요한 운영 절차는 아직 없다.
- 없는 ID는 404 `FUNDING_NOT_FOUND`다. ID 형식은 검사하지 않는다.

## 오류

오류는 ProblemDetail(`application/problem+json`)에 `code`를 붙여 보낸다.

| 상태 | code | 상황 |
|---|---|---|
| 400 | `BAD_REQUEST` | 목록 파라미터 규칙 위반 |
| 401 | `UNAUTHORIZED` | 인증 정보 누락·실패 |
| 404 | `FUNDING_NOT_FOUND` | 상세 대상 없음 |
| 404 | `NOT_FOUND` | 없는 경로 |

## mock

호출 방법은 실제 서버와 같다([FAQ 관리자 API 연동](faq-admin-api.md)).

mock 프로필은 필터와 관계없이 `Mock0Fund001`(mock 회원 `Mock0Member1`이 연 친구 몰래 펀딩) 하나만 있는 것처럼 응답한다. 목록은 첫 페이지(`page=0`)에 그 펀딩을 돌려주고(`totalCount` 1), 그 뒤 페이지는 빈 목록이다. 상세는 ID와 관계없이 그 펀딩이다. 404는 없다. 파라미터 검증(400)은 실제 서버와 같다.
