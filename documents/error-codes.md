# 오류 code 목록

프론트가 화면 분기에 쓰는 오류 `code`를 모은다. 새 `code`를 만드는 PR에서 이 표에 한 줄을 더한다. HTTP 상태 이름으로 채워지는 `code`(`BAD_REQUEST`, `NOT_FOUND` 등)는 화면 처리가 따로 정해진 `UNAUTHORIZED` 말고는 적지 않는다.

| code | HTTP 상태 | 뜻 | 화면 처리 |
|---|---|---|---|
| `ACCOUNT_LOOKUP_IN_PROGRESS` | 409 | 같은 회원의 예금주 조회가 아직 끝나지 않았다 | 조회 버튼을 막아 두고, 먼저 보낸 조회의 결과를 기다린다 |
| `ACCOUNT_LOOKUP_LIMIT_EXCEEDED` | 429 | 예금주 조회를 하루(KST) 5회 넘게 했다 | 오늘은 더 조회할 수 없고 내일 다시 시도하라고 안내한다. 화면은 미확정 |
| `BANK_NOT_SUPPORTED` | 400 | 은행 목록(`GET /v1/fundings/banks`)에 없는 은행 코드다 | 은행 목록을 다시 받아 고르게 한다 |
| `INVALID_IMAGE` | 400 | 올린 파일이 jpeg·png·webp·gif 이미지가 아니거나 비었다 | 사진 형식을 확인하라고 안내한다 |
| `IMAGE_STORAGE_FULL` | 503 | 저장소 공간이 부족해 사진을 저장하지 않았다 | 잠시 후 다시 시도하라고 안내한다 |
| `LOGIN_REQUIRED` | 401 | 로그인 정보가 없다. 가입을 불렀는데 가입할 정보가 없을 때도 같다 | A02 로그인 화면으로 보낸다 |
| `MEMBER_NOT_FOUND` | 404 | 회원이 없거나 탈퇴했다 | 로그아웃 처리한다 |
| `SESSION_EXPIRED` | 401 | 로그인이 끊겨 더 이어 갈 수 없다 | 02-X 세션 만료 안내를 띄운다 |
| `TERMS_CONFLICT` | 409 | 같은 종류의 약관을 동시에 등록해 한쪽이 거절됨(약관 관리자 API) | 백오피스: 지금 버전을 확인하고 다시 등록 |
| `TERMS_NOT_FOUND` | 404 | 없는 약관 종류이거나 그 종류의 지금 버전이 없음. 관리자 단건 조회에서는 없는 ID | 02-D에서 S-3 페이지 없음 |
| `TERMS_NOT_READY` | 503 | 동의받을 약관이 등록되지 않아 가입할 수 없음 | 02-A에서 S-4 서버 오류(다시 시도) |
| `UNAUTHORIZED` | 401 | 로그인이 필요한 API인데 로그인 정보가 없거나 만료됐다 | 연장(`POST /v1/auth/refresh`)을 한 번 부르고, 성공하면 원래 요청을 다시 보낸다. 연장이 401이면 그 code대로 처리한다 |
