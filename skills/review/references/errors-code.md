# 에러처리, 코드오류, 캡슐화, API 오용

진단가이드 장: 에러처리, 코드오류, 캡슐화, API 오용. 항목 이름은 2021 소프트웨어 보안약점 진단가이드를 따랐다. TODO: 가이드 원문과 항목 번호 대조.

수정 예시는 모두 Java 7에서 컴파일된다. 단 Java 버전별 차이는 각 절에 적었다.

## ERR-STACKTRACE

**위험.** 스택 트레이스가 응답이나 콘솔 로그에 남으면 클래스 구조, SQL, 서버 경로가 드러난다.

**판정.**
- 확정: 운영 코드에서 `printStackTrace()`를 부른다. 특히 `printStackTrace(response.getWriter())`처럼 응답으로 보낸다.
- 오탐: 테스트 코드.
- 건수가 많으면 한 행으로 묶는다.

**수정.** 로거로 남기고, 사용자에게는 일반 오류 메시지만 보인다.

```java
LOGGER.error("게시물 조회 실패: boardId={}", boardId, e);
```

`web.xml`의 `<error-page>`나 `@ControllerAdvice`로 오류 화면을 공통 처리하는지도 본다.

## ERR-EMPTY-CATCH

**위험.** 예외를 삼키면 실패가 감춰진다. 인증·권한 검사 중의 예외를 삼키면 검사를 통과한 것처럼 흐른다.

**판정.**
- 확정: 인증, 권한, 암호화, 트랜잭션, 파일 쓰기 경로의 빈 catch.
- 검토 필요: 자원 해제(`close()`)의 빈 catch. 보안 영향은 작지만 가이드 기준에는 걸린다.

**수정.** 최소한 로그를 남긴다. 자원 해제는 try-with-resources(Java 7)로 바꾼다.

## DESER-UNTRUSTED

**위험.** 신뢰할 수 없는 바이트를 역직렬화하면 classpath의 가젯 체인(commons-collections 등)으로 원격 코드가 실행된다.

**판정.**
- 확정: 요청 본문, 업로드 파일, 쿠키, 외부 소켓의 데이터를 `ObjectInputStream`·`XMLDecoder`·XStream으로 읽는다. Jackson `enableDefaultTyping`은 다형 타입을 허용하므로 확정이다.
- 오탐: 서버 자신이 쓴 로컬 파일만 읽는다(단 다른 계정이 그 파일을 쓸 수 없어야 한다).
- 가드 있음: `resolveClass` 화이트리스트나 `ObjectInputFilter`가 그 스트림에 적용되는지 본다.

**수정.** 가능하면 JSON 등 데이터 전용 형식으로 바꾼다. 남겨야 하면 허용 클래스만 받는다.
- Java 9 이상: `ois.setObjectInputFilter(ObjectInputFilter.Config.createFilter("com.example.dto.*;!*"))`
- Java 8u121 이상: JVM 옵션 `-Djdk.serialFilter=...`
- Java 7: `resolveClass`를 재정의해 허용 클래스만 통과시킨다.

## DEBUG-CODE

**위험.** `System.out`은 로그 수준·보관 정책을 따르지 않고 개인정보를 남긴다. 웹 클래스의 `main()`은 테스트용 진입점이 배포된 것이다.

**판정.** 확정: 운영 코드(Controller, Service, DAO)의 `System.out/err`, `main()`. 오탐: 배치 진입점처럼 `main()`이 실제 실행 경로다.

**수정.** 로거로 바꾸고, 개인정보는 남기지 않는다. 테스트용 `main()`은 지운다.

## DNS-DECISION

**위험.** 역방향 DNS 결과(호스트명)는 공격자가 자기 DNS로 정할 수 있다. 이것으로 접근을 허용하면 우회된다.

**판정.** 확정: 호스트명으로 인증·접근 제어를 한다(`endsWith(".example.com")`). 오탐: 로그 기록용으로만 쓴다.

**수정.** IP(`getRemoteAddr()`)로 비교한다. 프록시 뒤라면 신뢰하는 프록시가 넣은 헤더만 쓴다.
