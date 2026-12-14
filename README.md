# java-secure

Java 웹 프로젝트의 보안약점을 행정안전부 「소프트웨어 보안약점 진단가이드」 기준으로 점검하는 Claude Code 플러그인입니다. Spring, 서블릿, eGovFrame 프로젝트에 씁니다.

동작은 두 단계입니다.
1. **후보 수집.** 스캐너(`scan.py`)가 정규식 규칙 32개로 위험 지점 후보를 찾습니다.
2. **판정.** Claude가 후보마다 값의 출처를 Controller까지 거꾸로 따라가 확정, 오탐, 검토 필요 중 하나로 판정합니다. 확정 건에는 프로젝트 Java 버전에서 컴파일되는 수정안을 붙입니다.

> 상태: v0.1. 상용 SAST(Sparrow 등)처럼 컴파일된 코드의 데이터 흐름을 분석하지 않습니다. 정규식으로 후보를 넓게 잡고, 판정은 Claude가 소스를 읽어서 합니다. 큰 프로젝트에서는 판정에 시간이 걸리고, 판정 결과도 사람이 다시 확인해야 합니다.

## 점검 규칙

| 규칙 ID | 진단가이드 항목 | 대상 | 찾는 것 |
|---|---|---|---|
| `SQL-STRING-CONCAT` | SQL 삽입 | DB를 쓰는 `*.java` | SQL 문자열 리터럴 뒤의 `+ 변수`, `.append(변수)` (줄바꿈 포함) |
| `SQL-MYBATIS-ANNOTATION` | SQL 삽입 | `*.java` | `@Select` 등 안의 `${}` |
| `SQL-MYBATIS-DOLLAR` | SQL 삽입 | MyBatis Mapper XML | `${...}` |
| `SQL-IBATIS-DOLLAR` | SQL 삽입 | iBATIS sqlMap XML | `$var$` |
| `CODE-SCRIPT-EVAL` | 코드 삽입 | `ScriptEngine`을 쓰는 `*.java` | `.eval(` |
| `PATH-FILE-OPEN` | 경로 조작 및 자원 삽입 | 요청값을 받는 `*.java` | `new File(`, `FileInputStream(`, `Paths.get(` 등 |
| `CMD-EXEC` | 운영체제 명령어 삽입 | `*.java` | `Runtime.exec(`, `new ProcessBuilder(` |
| `UPLOAD-SAVE` | 위험한 형식 파일 업로드 | 업로드를 받는 `*.java` | `transferTo(`, `Files.copy(` |
| `REDIRECT-OPEN` | 신뢰되지 않는 URL 주소로 자동접속 연결 | 요청값을 받는 `*.java` | `sendRedirect(변수)`, `"redirect:" +` |
| `XXE-PARSER` | 부적절한 XML 외부개체 참조 | `*.java` | `DocumentBuilderFactory.newInstance(` 등 XML 파서 생성 |
| `XPATH-CONCAT` | XML 삽입 | XPath를 쓰는 `*.java` | `evaluate(`·`compile(` 안의 `+` |
| `LDAP-CONCAT` | LDAP 삽입 | JNDI를 쓰는 `*.java` | `search(` 안의 `+` |
| `SSRF-URL` | 서버사이드 요청 위조 | 요청값을 받는 `*.java` | `new URL(변수)`, `RestTemplate` 호출 |
| `HEADER-SPLIT` | HTTP 응답분할 | 요청값을 받는 `*.java` | 변수가 들어간 `setHeader`, `new Cookie` |
| `FORMAT-STRING` | 포맷 스트링 삽입 | 요청값을 받는 `*.java` | `format(변수, ...)` |
| `PERM-WORLD` | 중요한 자원에 대한 잘못된 권한 설정 | `*.java` | `setWritable(true, false)`, `OTHERS_WRITE` |
| `CRYPTO-WEAK-ALGO` | 취약한 암호화 알고리즘 사용 | `*.java` | DES, RC4, MD5, SHA-1, ECB, 모드 없는 `AES` |
| `KEY-SHORT` | 충분하지 않은 키 길이 사용 | `*.java` | `initialize(1024)` 이하 |
| `HARDCODED-SECRET` | 하드코드된 중요정보 | `*.java` | 비밀번호·키 리터럴, `getConnection(..., "비밀번호")`, `SecretKeySpec("...")` |
| `HARDCODED-PROPERTIES` | 하드코드된 중요정보 | `*.properties` | 평문 `*password*=` (`ENC(...)` 제외) |
| `HARDCODED-XML` | 하드코드된 중요정보 | `*.xml` | `<property name="password" value="평문">` |
| `RANDOM-WEAK` | 적절하지 않은 난수 값 사용 | `*.java` | `new Random(`, `Math.random(` |
| `TLS-TRUST-ALL` | 부적절한 인증서 유효성 검증 | `*.java` | `X509TrustManager` 구현, `NoopHostnameVerifier` |
| `COOKIE-PERSIST` | 사용자 하드디스크에 저장되는 쿠키를 통한 정보 노출 | `*.java` | `setMaxAge(양수)` |
| `COMMENT-SECRET` | 주석문 안에 포함된 시스템 주요정보 | `*.java` | 주석 속 `password: 값` |
| `HASH-NO-SALT` | 솔트 없이 일방향 해쉬 함수 사용 | 비밀번호를 다루는 `*.java` | 솔트 없는 `MessageDigest.getInstance("SHA-256")` |
| `CSRF-DISABLED` | 크로스사이트 요청 위조 | `*.java` | Spring Security `csrf().disable()` |
| `ERR-STACKTRACE` | 오류 메시지 정보노출 | `*.java` | `printStackTrace(` |
| `ERR-EMPTY-CATCH` | 오류 상황 대응 부재 | `*.java` | 빈 `catch` 블록 |
| `DESER-UNTRUSTED` | 신뢰할 수 없는 데이터의 역직렬화 | `*.java` | `new ObjectInputStream(`, `XMLDecoder`, `enableDefaultTyping` |
| `DEBUG-CODE` | 제거되지 않고 남은 디버그 코드 | Controller·Service 등 | `System.out.print`, `main(` |
| `DNS-DECISION` | DNS lookup에 의존한 보안결정 | `*.java` | `getHostName()`, `getRemoteHost()` |

규칙별 판정 기준과 수정 패턴은 `skills/review/references/`에 있습니다. 항목 이름은 2021년판 진단가이드를 따랐고, 항목 번호는 아직 원문과 대조하지 않았습니다.

하드코드된 중요정보 규칙은 출력에서 값을 `****`로 가립니다. 리포트와 대화에 실제 비밀번호가 남지 않습니다.

## 점검하지 않는 항목

정규식으로 후보를 잡기 어려운 항목은 다루지 않습니다. 리포트 끝에도 이 목록을 적습니다.

- 입력데이터 검증: 크로스사이트 스크립트(JSP 플러그인에서 다룰 예정), 정수형 오버플로우, 보안기능 결정에 사용되는 부적절한 입력값, 메모리 버퍼 오버플로우
- 보안기능: 적절한 인증 없는 중요 기능 허용, 부적절한 인가, 암호화되지 않은 중요정보, 취약한 비밀번호 허용, 부적절한 전자서명 확인, 무결성 검사 없는 코드 다운로드, 반복된 인증시도 제한 기능 부재
- 시간 및 상태: 경쟁조건(TOCTOU), 종료되지 않는 반복문 또는 재귀 함수
- 에러처리: 부적절한 예외 처리
- 코드오류: Null Pointer 역참조, 부적절한 자원 해제, 해제된 자원 사용, 초기화되지 않은 변수 사용
- 캡슐화: 잘못된 세션에 의한 데이터 정보 노출, Public 메소드로부터 반환된 Private 배열, Private 배열에 Public 데이터 할당
- API 오용: 취약한 API 사용

## 설치

Claude Code에서 다음을 실행합니다.

```
/plugin marketplace add HIG52/java-secure
/plugin install java-secure@java-secure
```

설치하지 않고 로컬 폴더로 시험하려면 다음을 실행합니다.

```
claude --plugin-dir <이 폴더 경로>
```

## 사용

```
/java-secure:review src/main
/java-secure:review src/main --java 8
```

"이 프로젝트 자바 보안약점 점검해줘"처럼 말로 요청해도 됩니다.

수정안의 Java 버전은 다음 순서로 정합니다.
1. `--java <버전>` 인자
2. 인자가 없으면 `pom.xml`, `build.gradle`, 이클립스 `.settings`의 소스 버전
3. 둘 다 없으면 Claude가 버전을 묻습니다

Claude는 파일을 고치기 전에 어떤 건을 고칠지 먼저 묻습니다.

스캐너만 따로 돌릴 수도 있습니다. Python 3.7 이상이 필요하고, 외부 패키지는 쓰지 않습니다.

```
python skills/review/scripts/scan.py <프로젝트 경로>
```

UTF-8 소스와 CP949(EUC-KR) 소스를 모두 읽습니다. Windows에서 `python`이 Microsoft Store 안내만 띄우면 `py`로 실행합니다.

## 한계

- 데이터 흐름 분석기가 아닙니다. 정규식 후보를 Claude가 소스를 읽어 판정합니다.
- 가드(예: `getCanonicalPath`)는 파일 단위로 봅니다. 같은 파일 어디에든 있으면 "가드 확인 필요"로 분류하고, 그 경로에 실제로 적용되는지는 판정 단계에서 확인합니다.
- 두 문장으로 나눈 SQL 연결(`sb.append(" WHERE ID = '"); sb.append(id);`)은 스캐너가 잡지 못합니다.
- 주석 처리된 코드도 후보로 나옵니다. 판정 단계에서 오탐으로 뺍니다.

## 개발

자기검증을 실행합니다.

```
python tests/check.py
```

규칙을 추가하는 순서는 다음과 같습니다.
1. `skills/review/rules.json`에 규칙을 추가합니다.
2. `tests/fixtures/vulnerable/`에 걸려야 하는 예제를 넣습니다.
3. `tests/fixtures/safe/`에 걸리면 안 되는 예제를 넣습니다.
4. `tests/check.py`의 `EXPECTED`에 건수를 적습니다.
5. `references/`의 해당 장 문서에 규칙 ID 절(판정 기준, 수정 패턴)을 씁니다.

픽스처의 비밀번호는 가짜 값(`test1234`)만 씁니다.

## 관련 프로젝트

- [HIG52/egov-secure](https://github.com/HIG52/egov-secure): eGovFrame 전용 점검(Mapper XML SQL, JSP XSS, 파일 다운로드 경로).
- [hannabros/secure-code-review-skill](https://github.com/hannabros/secure-code-review-skill): 보안약점 진단가이드 전 항목을 언어와 무관하게 점검하는 스킬입니다.

## 라이선스

MIT
