# moadream backend

| 항목 | 버전 |
|---|---|
| Java | 25 |
| Spring Boot | 4.2.0 |
| PostgreSQL | 18 |
| Gradle | 9.9.2 (wrapper) |

데이터 접근은 쓰기에 JPA, 복잡한 조회에 jOOQ를 쓰고, 스키마는 Flyway로 관리한다. 라이브러리 버전은 Boot BOM을 그대로 따르고 개별로 지정하지 않는다.

## 준비

- **JDK:** 따로 맞출 필요가 없다. Gradle이 JDK 25로 빌드를 돌리고(`gradle/gradle-daemon-jvm.properties`), 없으면 내려받는다. `./gradlew` 실행에는 JDK 17 이상이 필요하다.
- **Docker:** 로컬 DB와 테스트(Testcontainers)에 쓴다.

## 실행

```bash
docker compose up -d                                        # 로컬 PostgreSQL
./gradlew bootRun --args='--spring.profiles.active=local'
```

- API 문서: http://localhost:8080/swagger-ui.html
- 상태 확인: http://localhost:8080/actuator/health

프론트 연동용 mock 서버는 아래로 띄운다. 주소는 같다. 동작은 [mock 서버](documents/mock.md)에 있다.

```bash
docker compose --profile mock up --build
```

테스트와 규칙 검사(CI와 같음):

```bash
./gradlew check
```

## 프로필

| 프로필 | 용도 |
|---|---|
| `local` | 로컬 개발. compose의 PostgreSQL에 붙는다 |
| `mock` | mock 컨트롤러가 응답한다. 프론트 연동용 |
| `develop` | 개발 서버 |
| `production` | 운영 서버. Swagger가 꺼진다 |

`develop`, `production`의 DB 접속 정보는 환경변수(`SPRING_DATASOURCE_URL` 등)로 넣는다. 비밀값은 repo에 두지 않는다.

`develop`, `production`에는 민감정보 암호화 키도 환경변수로 넣어야 앱이 뜬다. `APP_CRYPTO_KEYS`는 `v1:{openssl rand -base64 32로 만든 키}` 형식이고, `APP_CRYPTO_ACTIVE_KEY_ID`는 `v1`이다. 키를 잃으면 암호화한 데이터를 복구할 수 없으니 서버 밖에도 따로 보관한다. 교체 절차는 [ADR 0026](documents/adr/0026-sensitive-data-column-encryption.md)에 있다.

상품 정보 불러오기는 상품 조회 데몬([backend-item-lookup](https://github.com/swyp16/backend-item-lookup))을 부른다. 주소는 `APP_ITEM_LOOKUP_BASE_URL`(기본 `http://localhost:8090`)이다. 데몬이 없으면 모든 조회가 직접 입력(`MANUAL`)으로 넘어간다.

이미지는 `APP_IMAGE_LOCAL_DIR`(기본은 임시 폴더) 아래에 저장하고 `/images/**`로 내려준다. 응답의 이미지 주소는 `app.image.base-url` 뒤에 key를 붙인 것이다. 남은 공간이 `app.image.min-free-bytes`(기본 1GB)보다 적으면 저장하지 않는다.

`develop`, `production`은 예금주 조회에 에이픽(apick)을 부른다. 확인된 조회마다 포인트가 든다. 인증키를 `APICK_API_KEY`로 넣어야 앱이 뜬다. 그 밖의 프로필은 실제로 조회하지 않는다([ADR 0037](documents/adr/0037-account-holder-lookup.md)).

`develop`, `production`은 메일을 Resend SMTP로 보낸다. API 키를 `SPRING_MAIL_PASSWORD`로 넣는다. 없어도 앱은 뜨지만 메일은 나가지 않는다. `develop`은 `APP_MAIL_ALLOWED_RECIPIENTS`에 쉼표로 넣은 주소로만 보내고, 비우면 아무에게도 보내지 않는다. 그 밖의 프로필은 실제로 보내지 않는다([ADR 0039](documents/adr/0039-mail-via-resend-smtp.md)).

프론트처럼 다른 Origin에서 부르려면 그 Origin을 `APP_CORS_ALLOWED_ORIGINS`에 쉼표로 넣는다. `*` 패턴을 쓸 수 있고, 비우면 허용하지 않는다. mock 서버는 `http://localhost:5173`(Vite 기본 포트)을 허용한다.

## 문서

- [코딩 규칙](documents/coding-rules.md): 패키지와 API, 응답 형식, 목록과 페이지네이션, mock, 다른 회원의 리소스, 엔티티와 테이블, DB, 테이블 쓰기 담당, 정기 작업, 테스트, CI가 막는 것
- [오류 code 목록](documents/error-codes.md): 프론트가 화면 분기에 쓰는 오류 `code`
- [정책 값](documents/policy-values.md): 기획 숫자 규칙(금액, 글자 수, 기간 등)의 상수와 근거, 지켜야 할 규칙
- [mock 서버](documents/mock.md): mock 프로필의 동작과 mock 컨트롤러 작성법
- [브랜치·커밋·PR](documents/git-workflow.md): 이름 규칙, 머지, 승격, 핫픽스, 배포, 알림
- 관리자 API: [FAQ](documents/faq-admin-api.md), [약관](documents/terms-admin-api.md), [회원](documents/member-admin-api.md), [펀딩](documents/funding-admin-api.md), [메일](documents/mail-admin-api.md). 백오피스가 부른다
- [ADR](documents/adr/README.md): 트레이드오프가 있었던 결정
