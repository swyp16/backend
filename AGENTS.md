# AGENTS.md

이 repo에서 일하는 코딩 에이전트용 안내다. 규칙 본문은 아래 문서에 있고, 여기에는 위치와 자주 빠뜨리는 것만 둔다.

## 명령

```bash
./gradlew check                                             # 테스트와 규칙 검사. CI와 같다
docker compose up -d                                        # 로컬 PostgreSQL
./gradlew bootRun --args='--spring.profiles.active=local'
docker compose --profile mock up --build                    # mock 서버
```

테스트는 Testcontainers로 PostgreSQL을 띄우므로 Docker가 켜져 있어야 한다.

## 문서

- [README](README.md): 버전, 실행, 프로필
- [코딩 규칙](documents/coding-rules.md): 패키지와 API, 응답 형식, 목록과 페이지네이션, mock, 다른 회원의 리소스, 엔티티와 테이블, 민감정보, 메일, DB, 테이블 쓰기 담당, 정기 작업, 테스트, CI가 막는 것
- [정책 값](documents/policy-values.md): 기획 숫자 규칙의 상수(`Policy`)와 근거
- [mock 서버](documents/mock.md): mock 프로필의 동작과 mock 컨트롤러 작성법
- [오류 code 목록](documents/error-codes.md): 프론트가 화면 분기에 쓰는 오류 `code`
- [브랜치·커밋·PR](documents/git-workflow.md): 이름 규칙, 머지, 승격, 핫픽스
- 관리자 API: [FAQ](documents/faq-admin-api.md), [약관](documents/terms-admin-api.md), [회원](documents/member-admin-api.md), [펀딩](documents/funding-admin-api.md), [메일](documents/mail-admin-api.md). 백오피스가 부른다
- [ADR](documents/adr/README.md): 결정과 이유. 새 결정은 [TEMPLATE](documents/adr/TEMPLATE.md)으로 쓴다

## 자주 빠뜨리는 것

- 브랜치는 `feature/{이슈 키}`, 커밋은 `{타입}({이슈 키}): 요약`, PR 제목은 `[{이슈 키}] 요약`이다. CI가 검사한다.
- API를 만들거나 바꾸면 `*Api` 인터페이스, 실제 컨트롤러, mock 컨트롤러를 함께 맞춘다. API 전체를 아직 구현할 수 없으면 실제 컨트롤러는 `NotFoundException`을 던진다(코딩 규칙의 mock).
- 테이블을 만들면 코딩 규칙의 테이블 쓰기 담당 표에 적는다. 마이그레이션 번호는 `develop`의 마지막 번호 다음이다.
- `member`, `auth`, `product`, `image`, `terms`, `wish`는 헥사고날 구조다. 다른 도메인에서는 `application.port.inbound`로만 부른다.
- `@WebMvcTest`에는 `@AutoConfigureMockMvc(addFilters = false)`를 붙인다.
- 기획 숫자 규칙(금액, 글자 수, 기간 등)은 `kr.moadream.common.Policy` 상수로 쓰고 리터럴로 쓰지 않는다. 값을 바꾸면 [정책 값](documents/policy-values.md) 표도 고친다.
- 비밀값과 서버 접속 정보는 repo에 두지 않는다.
