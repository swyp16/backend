# 오류 code 목록

프론트가 화면 분기에 쓰는 오류 `code`를 모은다. 새 `code`를 만드는 PR에서 이 표에 한 줄을 더한다. HTTP 상태 이름으로 채워지는 `code`(`BAD_REQUEST`, `NOT_FOUND` 등)는 화면 처리가 따로 정해진 `UNAUTHORIZED` 말고는 적지 않는다.

| code | HTTP 상태 | 뜻 | 화면 처리 |
|---|---|---|---|
| `ACCOUNT_LOOKUP_IN_PROGRESS` | 409 | 같은 회원의 예금주 조회가 아직 끝나지 않았다 | 조회 버튼을 막아 두고, 먼저 보낸 조회의 결과를 기다린다 |
| `ACCOUNT_LOOKUP_LIMIT_EXCEEDED` | 429 | 예금주 조회를 하루(KST) 5회 넘게 했다 | 오늘은 더 조회할 수 없고 내일 다시 시도하라고 안내한다. 화면은 미확정 |
| `BANK_NOT_SUPPORTED` | 400 | 은행 목록(`GET /v1/fundings/banks`)에 없는 은행 코드다 | 은행 목록을 다시 받아 고르게 한다 |
| `DEPOSIT_STATUS_CHANGE_NOT_ALLOWED` | 409 | 허용하지 않는 입금 상태 변경이다(확인 완료 → 미입금, 메시지만 남긴 건). 다른 기기에서 먼저 바꾼 경우에도 난다 | 모금 현황을 다시 불러와 지금 상태를 보여 준다 |
| `FUNDING_CANCEL_NOT_ALLOWED` | 409 | 마감일이 지났거나 달성·실패로 끝난 펀딩이라 취소할 수 없다 | 취소할 수 없다고 안내하고 펀딩 상세를 다시 불러온다. 화면은 미확정 |
| `FUNDING_NOT_FOUND` | 404 | 관리자 상세 조회 대상 펀딩이 없다. 회원이 부르는 API는 이 code를 쓰지 않는다(`NOT_FOUND`) | 백오피스에서 펀딩을 찾을 수 없다고 안내한다 |
| `FUNDING_OPEN_INVALID` | 400 | 목표 금액 확인, 받는 사람, 상품 또는 마감일이 개설 조건에 맞지 않는다 | L04에서 입력을 유지하고 값을 확인한다 |
| `FUNDING_EXTEND_LIMIT_EXCEEDED` | 409 | 기간 연장을 이미 `Policy.FUNDING_EXTENSION_MAX_COUNT`번 했다 | 더 연장할 수 없다고 안내한다(D01-4E) |
| `FUNDING_EXTEND_PERIOD_EXCEEDED` | 409 | 연장하면 마감일이 개설일부터 `Policy.FUNDING_MAX_PERIOD`를 넘는다 | 더 연장할 수 없다고 안내한다. 화면은 미확정 |
| `FUNDING_EXTEND_NOT_ALLOWED` | 409 | 진행 중이 아닌 펀딩(참여 마감, 달성, 실패, 취소, 마감일 지남)이거나, 보낸 `endDate`가 지금 마감일과 다르다. 직전 연장을 같은 `endDate`로 다시 보낸 것은 이미 연장된 결과를 200으로 준다 | 펀딩 상세를 다시 불러와 지금 상태와 마감일을 보여 준다 |
| `FUNDING_LOOKUP_UNAVAILABLE` | 409 | 예금주 확인 기록을 쓸 수 없거나 같은 기록으로 다른 개설 요청이 성공했다 | L04에서 입력을 유지하고 예금주를 다시 확인한다 |
| `FUNDING_OPEN_FAILED` | 500 | 펀딩 개설을 저장할 수 없었다 | L04에서 입력을 유지한 채 같은 `lookupId`와 요청으로 다시 제출한다 |
| `INQUIRY_NOT_FOUND` | 404 | 관리자 상세 조회 또는 답변 등록 대상 문의가 없다 | 백오피스에서 문의를 찾을 수 없다고 안내한다 |
| `INQUIRY_ALREADY_ANSWERED` | 409 | 답변이 완료된 문의를 삭제하거나 다시 답변하려 했다 | 회원 화면은 삭제 불가를 안내한다. 백오피스는 기존 답변을 다시 조회한다 |
| `INVALID_IMAGE` | 400 | 올린 파일이 jpeg·png·webp·gif 이미지가 아니거나 비었다 | 사진 형식을 확인하라고 안내한다 |
| `IMAGE_STORAGE_FULL` | 503 | 저장소 공간이 부족해 사진을 저장하지 않았다 | 잠시 후 다시 시도하라고 안내한다 |
| `LOGIN_REQUIRED` | 401 | 로그인 정보가 없다. 가입을 불렀는데 가입할 정보가 없을 때도 같다 | A02 로그인 화면으로 보낸다 |
| `MEMBER_NOT_FOUND` | 404 | 회원이 없거나 탈퇴했다 | 로그아웃 처리한다 |
| `OWN_FUNDING_PARTICIPATION_NOT_ALLOWED` | 409 | 개설자가 자신의 펀딩에 참여하려 했다 | 개설자 화면으로 돌아간다 |
| `FUNDING_PARTICIPATION_NOT_ALLOWED` | 409 | 진행 중이 아니거나 마감 시각이 지난 펀딩이다 | 펀딩 상세를 다시 불러온다 |
| `PARTICIPATION_AMOUNT_EXCEEDED` | 409 | 추가 참여 가능 금액보다 많이 요청했다. 본문 `availableAmount`는 현재 한도다 | E02-2에서 한도를 보여 준다 |
| `PARTICIPATION_ALREADY_NOTIFIED` | 409 | 같은 회원이 보낸 확인 대기 또는 확인 완료 알림이 있다. 본문에 기존 참여 ID·시각·금액·상태를 포함한다 | L03 또는 L03-2를 보여 준다 |
| `PARTICIPATION_RENOTIFICATION_NOT_ALLOWED` | 409 | 미입금 처리된 건은 재신고할 수 없다 | 기존 참여 상태를 보여 준다 |
| `PARTICIPATION_CODE_INVALID` | 400 | 참여코드 형식이 틀렸거나, 맞는 펀딩이 없거나, 공유 링크에서 왔는데 그 펀딩의 코드가 아니다. 오입력 횟수에 들어간다 | A04-E 코드 오류를 보여 주고 다시 입력받는다 |
| `PARTICIPATION_CODE_LOCKED` | 429 | 참여코드 오입력이 쌓여 회원의 코드 입력이 잠겼다(`Policy.PARTICIPATION_CODE_MAX_FAILURES`번 틀렸다. 잠금이 끝나면 횟수가 처음으로 돌아간다). 본문 `remainingSeconds`와 `Retry-After` 헤더가 남은 초다 | A04-L 잠금 화면에 남은 시간을 보여 주고, 시간이 지나면 다시 입력받는다 |
| `SESSION_EXPIRED` | 401 | 로그인이 끊겨 더 이어 갈 수 없다 | 02-X 세션 만료 안내를 띄운다 |
| `TERMS_CONFLICT` | 409 | 같은 종류의 약관을 동시에 등록해 한쪽이 거절됨(약관 관리자 API) | 백오피스: 지금 버전을 확인하고 다시 등록 |
| `TERMS_NOT_FOUND` | 404 | 없는 약관 종류이거나 그 종류의 지금 버전이 없음. 관리자 단건 조회에서는 없는 ID | 02-D에서 S-3 페이지 없음 |
| `TERMS_NOT_READY` | 503 | 동의받을 약관이 등록되지 않아 가입할 수 없음 | 02-A에서 S-4 서버 오류(다시 시도) |
| `UNAUTHORIZED` | 401 | 로그인이 필요한 API인데 로그인 정보가 없거나 만료됐다. 로그인이 선택인 API에서는 로그인 정보가 만료됐거나 깨졌다 | 연장(`POST /v1/auth/refresh`)을 한 번 부르고, 성공하면 원래 요청을 다시 보낸다. 연장이 401이면 그 code대로 처리한다. 로그인이 선택인 API에서 연장도 401이면 로그인 없이 다시 부른다 |
