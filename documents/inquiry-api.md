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

## 관리자 문의 API

백오피스 서버는 기존 관리자 API와 같은 `X-Backoffice-Secret-Key` 헤더로 인증한다.

| 메서드와 경로 | 성공 | 요청·응답 |
|---|---|---|
| `GET /v1/admin/inquiries` | 200 | 전체 회원의 문의를 조회한다. 선택 필터 `status`와 `category`를 함께 보내면 교집합을 반환한다. |
| `GET /v1/admin/inquiries/{id}` | 200 | 목록 항목의 필드와 `content`, `answer`, `answeredAt`을 반환한다. |
| `POST /v1/admin/inquiries/{id}/answer` | 204 | 공백만으로 구성할 수 없는 `answer`를 받는다. 별도의 길이 제한은 없다. |

목록은 회원 문의와 같은 정렬 및 페이지 규칙을 따른다. 응답은 `items`, `page`, `size`, `totalCount`, `hasNext`를 포함하고, `totalCount`는 필터를 적용한 전체 건수다. 백오피스 계약의 선택 필드 `number`, `requesterName`, `requesterId`는 생략한다. 백오피스는 문의 번호에 `id`를, 문의자 표시명에 대시를 사용한다.

백오피스 `1b56116`의 실제 목록과 상세에서 원본 문의 ID와 대시가 표시되는 것을 확인했다. 29번 시안의 연동 문서 예시에 있는 문의 번호(`Q-1035`)와 마스킹된 문의자 표시명(`김*나`)은 현재 화면의 표시값과 다르다. 백오피스는 추가 페이지 필드가 포함된 응답을 처리하며, 화면의 페이지 수는 `totalCount`와 요청 크기로 계산한다.

답변과 답변 시각은 한 트랜잭션에 저장한다. 없는 문의의 관리자 상세 조회와 답변 등록은 404 `INQUIRY_NOT_FOUND`, 중복 답변은 409 `INQUIRY_ALREADY_ANSWERED`다. 회원 삭제가 먼저 커밋되면 답변 등록은 404이고, 답변이 먼저 커밋되면 회원 삭제는 409다. mock에서 답변 등록에 성공한 뒤에도 고정 데이터는 유지된다.
