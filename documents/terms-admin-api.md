# 약관 관리자 API

`terms` 업무가 `terms`의 쓰기를 담당한다. 백오피스는 이 API로 약관 새 버전을 등록하고 지난 버전까지 조회한다. 인증은 [FAQ 관리자 API의 서버 간 인증](faq-admin-api.md#서버-간-인증)과 같다.

## HTTP 계약

| 메서드와 경로 | 요청 JSON | 성공 |
|---|---|---|
| `POST /v1/admin/terms` | `{"type":"TERMS_OF_SERVICE","content":"원문","effectiveDate":"2026-12-20"}` | 201, 저장된 버전 |
| `GET /v1/admin/terms?type={TYPE}&page=&size=` | 없음 | 200, 한 종류의 버전 목록 페이지 |
| `GET /v1/admin/terms/{id}` | 없음 | 200, 원문을 포함한 버전 하나 |

### 등록 `POST /v1/admin/terms`

```json
{
  "id": "a1B2c3D4e5F6",
  "type": "TERMS_OF_SERVICE",
  "version": 2,
  "content": "원문",
  "effectiveDate": "2026-12-20"
}
```

- `type`은 `TERMS_OF_SERVICE`(이용약관), `PRIVACY_CONSENT`(개인정보 수집·이용 동의), `PRIVACY_POLICY`(개인정보처리방침) 중 하나다.
- `content`는 공백이 아닌 원문이고 최대 50,000자다. 줄바꿈·탭을 그대로 저장하고, 그 밖의 제어문자(NUL 등)는 400이다.
- `effectiveDate`는 시행일이고 `YYYY-MM-DD`다. 연도는 1~9999만 받는다. 화면에 보여주는 값이고, 지금 버전을 고르는 데는 쓰지 않는다.
- 버전은 서버가 종류마다 1부터 매긴다. 등록한 버전이 바로 그 종류의 지금 버전이 되고, 이전 버전은 같은 트랜잭션에서 내려간다. 공개 조회(`GET /v1/terms`)와 가입 동의 기록은 지금 버전만 쓴다.
- 수정, 삭제, 지금 버전 되돌리기는 없다. 잘못 올렸으면 고친 원문을 새 버전으로 다시 등록한다.
- `TERMS_OF_SERVICE`나 `PRIVACY_CONSENT`의 지금 버전이 없으면 가입(`POST /v1/auth/signup`)이 503 `TERMS_NOT_READY`로 실패하고 회원을 만들지 않는다.

### 목록 `GET /v1/admin/terms`

- `type`은 필수다. 값은 등록과 같은 세 가지이고 대문자만 받는다. 없거나 비었거나 다른 값이면 400이다.
- 페이지 요청(`page`, `size`)과 응답(`items`, `page`, `size`, `totalCount`, `hasNext`)은 [코딩 규칙의 목록과 페이지네이션](coding-rules.md#목록과-페이지네이션)을 따른다.
- 정렬은 `version` 내림차순, 같으면 `id` 내림차순으로 고정이다. 정렬 파라미터는 없다.
- 항목에는 원문(`content`)이 없다. `active`는 그 종류의 지금 버전인지다. `createdAt`은 등록 시각이고 ISO-8601 UTC 문자열, 소수점 아래 6자리다.
- 버전이 하나도 없는 종류는 빈 목록이다(`totalCount` 0).

```json
{
  "items": [
    {
      "id": "a1B2c3D4e5F6",
      "type": "TERMS_OF_SERVICE",
      "version": 2,
      "effectiveDate": "2026-12-20",
      "active": true,
      "createdAt": "2026-12-11T01:00:00.000000Z"
    },
    {
      "id": "Zx8Yw7Vu6Ts5",
      "type": "TERMS_OF_SERVICE",
      "version": 1,
      "effectiveDate": "2026-12-01",
      "active": false,
      "createdAt": "2026-11-30T01:00:00.000000Z"
    }
  ],
  "page": 0,
  "size": 20,
  "totalCount": 2,
  "hasNext": false
}
```

### 단건 `GET /v1/admin/terms/{id}`

- 목록 항목에 `content`를 더한 모양이다. 지난 버전도 돌려준다.
- 없는 ID는 404 `TERMS_NOT_FOUND`다. ID 형식은 검사하지 않는다.

```json
{
  "id": "a1B2c3D4e5F6",
  "type": "TERMS_OF_SERVICE",
  "version": 2,
  "content": "원문",
  "effectiveDate": "2026-12-20",
  "active": true,
  "createdAt": "2026-12-11T01:00:00.000000Z"
}
```

## HTTP 오류 계약

| 상태 | 코드 | 상황 |
|---|---|---|
| 400 | `BAD_REQUEST` | 등록: 잘못된 JSON, 없는 `type`, 시행일 형식 오류·연도 범위 밖, 필수값 누락·공백, 원문 길이 초과·제어문자. 목록: `type` 누락·빈 값·다른 값, `page`·`size` 범위 밖·숫자 아님 |
| 401 | `UNAUTHORIZED` | 인증 정보 누락·실패 |
| 404 | `TERMS_NOT_FOUND` | 단건 조회 대상 없음 |
| 409 | `TERMS_CONFLICT` | 같은 종류를 동시에 등록해 버전·지금 버전 유일 제약에 걸리거나 등록끼리 교착으로 끊김. 공개 조회로 지금 버전을 확인한 뒤 다시 등록한다 |

## mock

mock 프로필의 등록은 저장하지 않고 요청 값을 버전 1로 돌려준다. 목록은 고른 종류의 지금 버전 하나만 있는 것처럼 첫 페이지에 돌려주고(`totalCount` 1), 그 뒤 페이지는 빈 목록이다. 단건은 ID와 관계없이 이용약관 버전 1이고 404는 없다. 인증과 파라미터 검증(400)은 실제 서버와 같다.
