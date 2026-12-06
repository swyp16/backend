# 0025. 회원·인증은 헥사고날(포트·어댑터) 구조로 시작한다

- 상태: 확정
- 날짜: 2026-12-03 (패키지 이름 inbound·outbound는 12-06)
- 이슈: 14-51

## 맥락

- 코딩 규칙은 도메인마다 평평한 패키지(`kr.moadream.<도메인>`) 하나를 둔다. 엔티티, 서비스, 컨트롤러가 한 패키지에 있다.
- `member`와 `auth`는 처음으로 다른 도메인을 부르는 도메인이고, 웹·JPA 말고도 바깥 시스템과 연결된다. 평평한 패키지에서는 어떤 클래스가 다른 도메인에 공개된 진입점인지, 도메인 규칙이 어디 있는지 코드로 드러나지 않는다.
- 다른 도메인(FAQ, 약관 등)은 이미 평평한 패키지로 진행 중이다.

## 결정

- `member`, `auth`를 아래 구조로 나눈다. 다른 도메인은 지금 구조를 유지하고, 써 본 뒤 팀 규칙으로 넓힐지 정한다.

  ```
  kr.moadream.<도메인>
  ├─ domain                    모델과 규칙. 순수 Java(Spring·JPA 없음)
  ├─ application
  │  ├─ port.inbound          유스케이스 인터페이스와 그 입출력 record
  │  ├─ port.outbound         저장·발급처럼 바깥에 맡기는 일의 인터페이스
  │  └─ service               port.inbound 구현. 트랜잭션을 연다
  └─ adapter
     ├─ inbound.web           컨트롤러, 요청·응답 DTO, 웹 설정
     └─ outbound.<기술>       persistence(JPA) 등 port.outbound 구현
  ```

- 패키지 이름은 `inbound`·`outbound`다. `out`은 빌드 출력 폴더 이름으로 흔히 무시 목록에 들어 있어 쓰지 않는다.
- JPA 엔티티는 `adapter.outbound.persistence`의 `*JpaEntity`이고, 도메인 모델과 서로 바꾼다(`from`, `toDomain`).
- 다른 도메인은 그 도메인의 `application.port.inbound`로만 부른다. `auth`가 회원을 만들고 잠글 때 `JoinMemberUseCase`, `LockMemberUseCase`를 쓴다.
- 서비스와 어댑터 구현 클래스는 package-private으로 두고, 포트 인터페이스와 도메인 모델만 public이다.
- application은 Spring을 쓸 수 있다(`@Service`, `@Transactional`, 오류는 `ErrorResponseException` 상속, 코딩 규칙의 응답 형식).
- ArchUnit이 경계를 막는다: domain은 `java.*`와 domain만 의존, application은 adapter에 의존하지 않음, adapter.inbound와 adapter.outbound는 서로 의존하지 않음, 다른 도메인은 port.inbound로만.

## 검토한 대안

| 대안 | 탈락 이유 |
|---|---|
| 평평한 패키지 유지 | 위 맥락의 문제(공개 진입점, 규칙 위치)가 그대로다 |
| 계층만 나누기(domain·application·presentation, Spring Data 리포지토리를 domain에 둠) | 파일은 덜 늘지만 domain이 JPA에 묶인다. 포트 없이 다른 도메인의 서비스를 직접 부르게 된다 |
| 모든 도메인에 바로 적용 | 진행 중인 PR의 구조를 모두 바꿔야 한다. 써 보기 전에 규칙으로 굳히지 않는다 |

## 트레이드오프

- **얻는 것:**
  - 다른 도메인이 쓸 수 있는 것이 port.inbound로 드러나고, ArchUnit이 지킨다.
  - 도메인 규칙(예: 이름 1~20자)이 Spring·JPA 없이 도메인 모델에 있다.
  - 저장 방식이나 바깥 연결을 바꿀 때 어댑터만 바꾼다.
- **잃는 것:**
  - 파일이 약 2배다. 구현이 하나뿐인 포트 인터페이스와 엔티티↔도메인 변환 코드가 늘어난다.
  - 도메인마다 구조가 다르다. 팀 규칙으로 넓히거나 되돌릴 때 정리가 필요하다.
  - 엔티티를 도메인 모델로 바꾼 뒤에는 JPA 변경 감지를 쓰지 못한다. 고친 값은 포트(`save`)로 명시해서 반영한다.
