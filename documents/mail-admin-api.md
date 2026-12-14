# 메일 관리자 API

운영자가 메일 설정(API 키, 도메인 인증)이 되는지 확인할 때 부르는 API다. 메일을 보내는 방식은 [ADR 0039](adr/0039-mail-via-resend-smtp.md)에 있다. 호출 방법(서버 간 인증)은 [FAQ 관리자 API 연동](faq-admin-api.md)과 같다.

## HTTP 계약

| 메서드와 경로 | 요청 JSON | 성공 |
|---|---|---|
| `POST /v1/admin/mails/test` | `{"to":"team@example.com"}` | 200, 보낸 결과 |

- 테스트 메일 한 통을 그 자리에서 보내고 결과를 준다. 다른 메일과 달리 응답이 메일 서버를 기다린다(연결 3초, 읽기·쓰기 5초).
- 보내지 못해도 200이고 `result`로 나눈다. Swagger에는 나오지 않는다.
- `to`는 메일 주소 하나이고 길이 320 이하다.

| 필드 | 타입 | 뜻 |
|---|---|---|
| `result` | `SENT`/`SKIPPED`/`FAILED` | 아래 표 |
| `error` | string \| null | `FAILED`일 때의 예외 종류. 그 밖에는 null |
| `detail` | string \| null | `FAILED`일 때 메일 서버가 준 메시지. 받는 주소는 `***`로 가리고 300자에서 자른다. 그 밖에는 null |

| result | 뜻 | 할 일 |
|---|---|---|
| `SENT` | 메일 서버에 넘겼다 | 메일함(스팸함 포함)에서 도착을 확인한다 |
| `SKIPPED` | 설정 때문에 보내지 않았다. 실제로 보내지 않는 환경(`app.mail.provider=log`)이거나, `develop`에서 허용한 주소(`APP_MAIL_ALLOWED_RECIPIENTS`)가 아니다 | 서버 환경변수를 확인한다 |
| `FAILED` | 메일 서버가 거절했거나 접속하지 못했다 | `error`와 `detail`을 본다. 인증 실패면 `SPRING_MAIL_PASSWORD`를, 발신 주소 거절이면 Resend의 도메인 인증을 확인한다 |

```json
{
  "result": "FAILED",
  "error": "MailAuthenticationException(AuthenticationFailedException)",
  "detail": "535 Authentication credentials invalid"
}
```

- 보낼 때마다 하루 한도(100통)에서 1통을 쓴다.
- 메일 주소는 로그에 남기지 않는다.

## 오류

오류는 ProblemDetail(`application/problem+json`)에 `code`를 붙여 보낸다.

| 상태 | code | 상황 |
|---|---|---|
| 400 | `BAD_REQUEST` | `to`가 없거나 메일 주소 형식이 아니다 |
| 401 | `UNAUTHORIZED` | 인증 정보 누락·실패 |

## mock

호출 방법은 실제 서버와 같다. mock 프로필은 메일을 보내지 않고 주소와 관계없이 `SKIPPED`를 준다. 요청 검증(400)은 실제 서버와 같다.
