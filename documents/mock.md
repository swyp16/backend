# mock 서버

프론트가 백엔드 구현을 기다리지 않고 붙을 수 있게, 같은 API를 고정 데이터로 응답하는 서버다([ADR 0008](adr/0008-mock-controller-profile.md)).

## 띄우기

```bash
docker compose --profile mock up --build
```

- 주소는 http://localhost:8080 이고, Swagger는 http://localhost:8080/swagger-ui.html 이다.
- `http://localhost:5173`(Vite 기본 포트)에서 부를 수 있다. 다른 Origin은 `compose.yaml`의 `APP_CORS_ALLOWED_ORIGINS`에 넣는다.
- PostgreSQL도 같이 뜨지만 mock 컨트롤러는 DB를 쓰지 않는다.

## 실제 서버와 다른 점

- 모든 API가 mock 컨트롤러의 고정 데이터로 응답한다.
- 로그인하지 않아도 모든 API를 부를 수 있다. 회원 정보가 필요한 API는 mock 회원(`Mock0Member1`, 김유나) 기준으로 응답한다.
- 소셜 로그인 흐름(`/v1/auth/oauth2/**`)은 없다. 로그인 뒤 화면은 해당 API를 바로 불러 확인한다.
- 연장(`POST /v1/auth/refresh`)과 로그아웃(`POST /v1/auth/logout`)은 아무것도 하지 않고 204를 돌려준다.
- 탈퇴(`DELETE /v1/members/me`)는 아무것도 하지 않고 204를 돌려준다.
- 내 활동 목록(`GET /v1/fundings/me/**`)은 mock 서버만 예시 데이터를 준다. 펀딩 기능이 들어오기 전까지 실제 서버는 로그인하지 않으면 401, 로그인하면 404(`NOT_FOUND`)다.
- 펀딩 개설(`POST /v1/fundings`)은 예금주 확인 mock이 돌려주는 `V1StGXR8Z5jd`를 보내면 C04 응답을 준다. `MockOpenFail`은 500(`FUNDING_OPEN_FAILED`)으로 L04를 확인하는 값이다. 성공 응답은 내 위시 펀딩이 `Mock0Fund013`·`MOA004`, 친구 몰래 펀딩이 `Mock0Fund014`·`MOA005`이고, 이 링크나 코드로 입장 mock을 부르면 개설자(OWNER) 상세(DETAIL)가 열린다.
- 모금 현황(`GET /v1/fundings/{fundingId}/collection`, `.../collection/participations`)은 mock 서버만 예시 데이터를 준다. 참여 기능이 들어오기 전까지 실제 서버는 로그인하지 않으면 401, 로그인하면 404(`NOT_FOUND`)다. mock 회원이 연 펀딩만 안다: `Mock0Fund001`(진행 중, 확인 대기 2건), `Mock0Fund013`(참여 없음, 마감 임박 배너), `Mock0Fund014`(참여 없음, 연장 횟수 없음), `Mock0Fund003`(달성), `Mock0Fund004`(실패, 확인 대기 1건 남음), `Mock0Fund005`(취소). 그 밖의 ID는 404다.
- 입금 상태 변경(`PATCH /v1/fundings/{fundingId}/participations/{participationId}/deposit-status`)은 mock 서버만 응답한다. 참여 기능이 들어오기 전까지 실제 서버는 로그인하지 않으면 401, 로그인하면 404(`NOT_FOUND`)다. 모금 현황 mock의 참여 내역으로 계산한 값을 주고 상태를 저장하지 않는다. `Mock0Fund001`의 `Mock0Part001`·`Mock0Part002`(확인 대기)와 `Mock0Part005`(미입금)는 바꿀 수 있고, `Mock0Part003`(확인 완료)을 미입금으로 바꾸거나 `Mock0Part004`(메시지만)를 바꾸면 409(`DEPOSIT_STATUS_CHANGE_NOT_ALLOWED`)다. `Mock0Fund004`의 `Mock0Part009`는 끝난 펀딩의 남은 확인 대기 건이다.
- 기간 연장(`POST /v1/fundings/{fundingId}/extension`)은 mock 회원이 연 펀딩만 안다. `Mock0Fund001`은 성공(남은 횟수 2), `Mock0Fund013`은 마지막 연장 성공(남은 횟수 0), `Mock0Fund014`는 409(`FUNDING_EXTEND_LIMIT_EXCEEDED`), `Mock0Fund003`·`004`·`005`는 409(`FUNDING_EXTEND_NOT_ALLOWED`), 그 밖의 ID는 404다. 새 마감일은 보낸 `endDate`에 7일을 더한 날이고, 상태를 저장하지 않는다.
- 펀딩 취소(`POST /v1/fundings/{fundingId}/cancel`)는 mock 회원이 연 펀딩만 안다. `Mock0Fund001`·`Mock0Fund013`·`Mock0Fund014`는 취소 성공, `Mock0Fund005`는 이미 취소한 펀딩(200), `Mock0Fund003`·`Mock0Fund004`는 409(`FUNDING_CANCEL_NOT_ALLOWED`), 그 밖의 ID는 404다. 상태를 저장하지 않으므로 취소한 뒤에도 다른 mock API의 응답은 그대로다.
- 펀딩 입장(`GET /v1/fundings/{fundingId}/entry`, `POST /v1/fundings/participation-code`)은 실제 서버에서 저장된 펀딩과 회원별 열람 권한을 조회한다. 로그인이 필요하다. 저장된 참여 내역과 마감 시각으로 현재 상태를 계산한다. mock 서버에서는 정해진 입력값으로 참여 마감(E01-A2)을 포함한 화면 분기를 확인할 수 있다.
- 선물 공개 조회(`GET /v1/fundings/gift/{giftToken}`)는 로그인 없이 부른다. mock 서버만 정해진 토큰으로 화면 분기를 준다. `mock-gift-token-001`은 상품 2개인 친구 몰래 펀딩, `mock-gift-token-002`는 상품 1개인 내 위시 펀딩, `mock-gift-token-wait`는 준비 중(`NOT_READY`)이고 그 밖의 값은 404다. 선물 공개 조회가 들어오기 전까지 실제 서버는 로그인 여부와 상관없이 404(`NOT_FOUND`)다.
- 요청 검증(`@Valid`)은 실제 서버와 같다. 형식이 틀리면 400이다.

## mock 컨트롤러 작성

- 인터페이스와 프로필 패턴은 [코딩 규칙의 mock](coding-rules.md#mock)을 따른다. API를 만들거나 바꾸면 mock 컨트롤러도 맞춘다.
- 서비스나 DB를 부르지 않고 고정 데이터를 돌려준다.
- 데이터는 Figma 화면에 나오는 값처럼 실제 같은 값으로 쓴다.
- 같은 대상은 API마다 같은 값을 쓴다. 회원은 `Mock0Member1`(김유나, `yuna@example.com`)이다.
- `@LoginMemberId`로 받는 `memberId`는 mock에서 `null`이다. 쓰지 않는다.
- 화면 분기(빈 목록, 마감된 펀딩 등)를 보여줘야 하면 정해진 입력값으로 분기하고, 그 값을 `*Api`의 Swagger 설명에 적는다.

## 참여 저장 API

- 금액 조회는 GET /v1/fundings/{fundingId}/participations/amount-limit, 송금 안내는 GET /v1/fundings/{fundingId}/participations/transfer-guide?amount=20000, 송금 알림은 POST /v1/fundings/{fundingId}/participations이다. 금액 조회와 송금 안내는 저장하거나 금액을 예약하지 않는다.
- mock에서 Mock0Fund002는 참여 가능한 펀딩이고 최신 추가 가능 금액은 57,000원이다. 초과 입력은 E02-2, Mock0Fund012·Mock0Fund006은 참여 불가, 개설자 mock 펀딩은 자기 펀딩 참여 거절을 준다. Mock0Fund015의 송금 알림은 기존 확인 대기 알림에 대한 L03을 준다. mock 송금 알림은 고정 응답을 주고 저장하지 않는다.

## 참여자 펀딩 상세

- `GET /v1/fundings/{fundingId}`은 실제 펀딩, 저장된 상품 순서, 참여 집계와 내 참여만 조회한다. 비공개 펀딩의 열람 권한이 없거나 펀딩이 없으면 공통 404다. 계좌 정보는 E03 송금 안내에서만 제공한다.
- 상세 mock에서 `Mock0Fund002`는 진행 중, `Mock0Fund006`은 목표 달성, `Mock0Fund012`는 참여 마감이다. `Mock0Fund001`과 개설 mock ID는 개설자이며 `Mock0Fund003`·`004`·`005`는 개설자의 달성·실패·취소 상세다.
- `Mock0Fund015`는 내 금액과 메시지, `Mock0Fund016`은 메시지만, `Mock0Fund017`은 금액만, `Mock0Fund018`은 실패와 내 확인 대기, `Mock0Fund019`는 내 미입금 예시다.
