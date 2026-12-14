# 보안기능

진단가이드 장: 보안기능. 항목 이름은 2021 소프트웨어 보안약점 진단가이드를 따랐다. TODO: 가이드 원문과 항목 번호 대조.

이 장은 값의 출처보다 설정과 알고리즘 자체를 본다. 리포트와 대화에 실제 비밀값을 옮겨 적지 않는다.

수정 예시는 모두 Java 7에서 컴파일된다. 단 Java 버전별 차이는 각 절에 적었다.

## PERM-WORLD

**위험.** 다른 사용자(others)에게 쓰기·실행 권한을 주면 같은 서버의 다른 계정이 파일을 바꾼다.

**판정.** 확정: 설정 파일, 업로드 파일, 로그 등에 others 쓰기·실행을 준다. 오탐: 공개 정적 파일에 읽기만 준다.

**수정.** `setWritable(true, true)`(소유자만), 또는 `PosixFilePermissions.fromString("rw-------")`.

## CRYPTO-WEAK-ALGO

**위험.** DES, 3DES, RC2, RC4, Blowfish는 키가 짧거나 깨졌다. MD5, SHA-1은 충돌이 알려졌다. ECB 모드는 같은 평문 블록이 같은 암호문이 된다. `Cipher.getInstance("AES")`는 기본이 ECB다.

**판정.**
- 확정: 개인정보, 비밀번호, 인증 토큰을 이 알고리즘으로 암호화·해시한다.
- 오탐: MD5·SHA-1을 보안과 무관한 용도(캐시 키, 파일 중복 검사, 외부 시스템이 요구하는 체크섬)로만 쓴다. 근거를 리포트에 적는다.

**수정.** 암호화는 AES-GCM(또는 국내 기준이면 ARIA·SEED의 CBC/GCM + 무작위 IV), 해시는 SHA-256 이상.

```java
Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
byte[] iv = new byte[12];
new SecureRandom().nextBytes(iv);
cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
```

AES-GCM은 Java 7에서 기본 제공자에 없고 Java 8부터 있다. Java 7이면 `AES/CBC/PKCS5Padding` + 무작위 IV + HMAC-SHA256으로 쓴다.

## KEY-SHORT

**위험.** RSA 1024비트 이하, 대칭키 64비트 이하는 현재 기준에 못 미친다.

**판정.** 확정: RSA·DSA·DH 2048비트 미만, 대칭키 128비트 미만.

**수정.** `initialize(2048)` 이상, AES `init(128)` 이상.

## HARDCODED-SECRET

**위험.** 소스에 비밀번호·키가 있으면 저장소에 접근하는 모든 사람이 본다. 바꾸려면 재배포해야 한다.

**판정.**
- 확정: 실제 비밀번호, 암호화 키, IV, API 키가 리터럴이다.
- 오탐: 리터럴이 파라미터 이름이다(`PASSWORD_PARAM = "password"`). 또는 빈 값, 테스트 코드의 가짜 값이다.

**수정.** 값은 환경변수나 암호화된 설정(Jasypt `ENC(...)`, 서버 키 저장소)에서 읽는다. 저장소에 이미 올라간 값은 바꿔야 한다고 리포트에 적는다.

## HARDCODED-PROPERTIES

`*.properties`에 평문 비밀번호. `ENC(...)`와 `${...}`는 스캐너가 뺀다. 판정과 수정은 `HARDCODED-SECRET`과 같다. eGovFrame은 `globals.properties` 값을 Jasypt로 암호화하는 방식을 쓴다.

## HARDCODED-XML

Spring 설정 XML의 `<property name="password" value="평문">`. 판정과 수정은 `HARDCODED-SECRET`과 같다. `${Globals.Password}`처럼 바꾼다.

## RANDOM-WEAK

**위험.** `java.util.Random`, `Math.random`은 다음 값을 예측할 수 있다.

**판정.**
- 확정: 임시 비밀번호, 인증번호, 세션·토큰, 파일명, 암호화 키·IV를 만든다.
- 오탐: 화면 표시용 순서 섞기처럼 보안과 무관하다.

**수정.** `java.security.SecureRandom`을 쓴다. 인스턴스는 재사용해도 된다(스레드 안전).

## TLS-TRUST-ALL

**위험.** 모든 인증서를 믿거나 호스트명 검증을 끄면 중간자 공격에 그대로 노출된다.

**판정.**
- 확정: `checkServerTrusted`가 비어 있다. `HostnameVerifier`가 항상 `true`를 돌려준다. `NoopHostnameVerifier`, `TrustAllStrategy`를 쓴다.
- 오탐: `setHostnameVerifier`로 실제 검증 로직을 넣었다.

**수정.** 기본 `SSLContext`와 기본 호스트명 검증을 쓴다. 사설 인증서는 그 인증서만 신뢰 저장소(truststore)에 넣는다.

## COOKIE-PERSIST

**위험.** `setMaxAge`가 양수면 쿠키가 브라우저 디스크에 남는다. 공용 PC에서 다른 사용자가 읽는다.

**판정.** 확정: 사용자 ID, 인증 정보, 개인정보를 담은 쿠키를 오래 남긴다. 오탐: 언어·화면 설정 같은 비민감 값.

**수정.** 민감 정보는 쿠키 대신 세션에 둔다. 남겨야 하면 `setMaxAge(-1)`(브라우저 종료 시 삭제), `setSecure(true)`, `setHttpOnly(true)`(서블릿 3.0 이상).

## COMMENT-SECRET

**위험.** 주석의 비밀번호·접속 정보는 배포된 소스나 저장소에서 그대로 보인다.

**판정.** 확정: 실제 값으로 보인다. 오탐: "비밀번호: 8자 이상" 같은 설명.

**수정.** 주석을 지운다. 저장소 이력에 남은 값은 바꿔야 한다고 리포트에 적는다.

## HASH-NO-SALT

**위험.** 솔트 없는 해시는 레인보우 테이블로 되돌린다. 같은 비밀번호가 같은 해시가 된다.

**판정.**
- 확정: 비밀번호를 솔트 없이 SHA-2로 해시한다.
- 가드 있음: 솔트가 사용자마다 무작위로 만들어지는지 본다. 상수 솔트는 확정이다.

**수정.** PBKDF2(Java 7: `PBKDF2WithHmacSHA1`, Java 8 이상: `PBKDF2WithHmacSHA256`) 또는 bcrypt(Spring Security `BCryptPasswordEncoder`). 반복 횟수를 충분히 둔다.

```java
byte[] salt = new byte[16];
new SecureRandom().nextBytes(salt);
PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 100000, 256);
byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
```

## CSRF-DISABLED

**위험.** CSRF 방어를 끄면 로그인한 사용자가 악성 페이지를 여는 것만으로 요청이 대신 실행된다.

**판정.**
- 확정: 세션·쿠키 인증을 쓰는 웹 화면에서 CSRF를 끈다.
- 오탐: 쿠키를 쓰지 않는 순수 토큰(Authorization 헤더) API 서버다.
- XML 설정(`<csrf disabled="true"/>`)과 Spring Security가 없는 프로젝트는 이 규칙이 보지 않는다. 그런 프로젝트는 상태 변경 요청에 토큰 검사가 있는지 따로 확인한다.

**수정.** `disable()`을 지우고, JSP 폼에 `<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>`을 넣는다.
