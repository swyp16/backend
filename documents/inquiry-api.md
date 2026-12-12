# 고객 문의 API

회원은 로그인 후 `/v1/support/inquiries`를 호출한다.

| 메서드와 경로 | 성공 | 요청·응답 |
|---|---|---|
| `POST /v1/support/inquiries` | 201 | `category`, `title`, `content`를 받아 등록한 문의의 상세를 반환한다. 제목과 내용은 공백만으로 구성할 수 없으며, 본문은 [정책 값](policy-values.md)의 `INQUIRY_MAX_LENGTH`를 적용한다. |
| `GET /v1/support/inquiries` | 200 | 내 문의만 `PageResponse`의 `items`로 반환한다. 항목은 `id`, `category`, `title`, `createdAt`, `status`다. |
| `GET /v1/support/inquiries/{inquiryId}` | 200 | 목록 항목의 필드와 `content`, `answer`, `answeredAt`을 반환한다. |
| `DELETE /v1/support/inquiries/{inquiryId}` | 204 | 답변 대기 중인 내 문의를 물리 삭제한다. |

목록은 `created_at`, `id` 내림차순이다. `page`는 0부터 시작하고 기본값은 0이다. `size`는 기본 20, 최대 100이다. 문의가 없으면 `items: []`, `totalCount: 0`이다. 범위를 벗어난 페이지도 `items: []`를 반환한다.

| `category` | 화면 표시 |
|---|---|
| `FUNDING` | 펀딩 열기·참여 |
| `TRANSFER` | 송금 및 입금 확인 |
| `ACCOUNT` | 계정 및 로그인 |
| `SERVICE_ERROR` | 서비스 오류 |
| `OTHER` | 기타 |

14-74 티켓에 따라 `WAITING`(답변 대기), `ANSWERED`(답변 완료) 두 상태를 사용한다. 화면 28에는 ‘확인 중’이 별도로 표시되어 있다. `WAITING`이면 `answer`와 `answeredAt`은 모두 `null`이다. 시각은 공통 UTC 형식을 따른다. 첨부 화면에는 삭제 버튼이 표시되어 있지 않으며, 삭제 API는 티켓 요구사항에 따라 제공한다. 관리자 답변 등록은 14-75 범위다.

검증 실패는 400 `BAD_REQUEST`, 인증이 없거나 만료됐으면 401 `UNAUTHORIZED`를 반환한다. 탈퇴한 회원은 만료 전 액세스 토큰으로 요청해도 404 `MEMBER_NOT_FOUND`를 받는다. 상세·삭제에서 타인의 문의와 없는 문의에는 같은 404 `NOT_FOUND`를 반환한다. 답변 완료된 본인 문의를 삭제하면 409 `INQUIRY_ALREADY_ANSWERED`다.

mock은 `MockInquiry1`(대기)과 `MockInquiry2`(완료)를 제공한다. 등록은 고정 대기 문의를 반환하고, 삭제 성공 이후에도 고정 데이터는 유지된다.
