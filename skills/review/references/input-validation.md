# 입력데이터 검증 및 표현

진단가이드 장: 입력데이터 검증 및 표현. 항목 이름은 2021 소프트웨어 보안약점 진단가이드를 따랐다. TODO: 가이드 원문과 항목 번호 대조.

이 장의 공통 판정 기준은 다음과 같다.
- **확정**: 외부 입력(요청 파라미터, 헤더, 쿠키, 업로드 파일명, 외부 시스템 응답)이 검증 없이 위험 지점에 닿는다.
- **오탐**: 값이 상수, 서버 설정, 서버가 만든 ID다. 또는 화이트리스트를 거쳤다.
- **검토 필요**: 값이 여러 계층을 거쳐 끝까지 추적하지 못했다.

수정 예시는 모두 Java 7에서 컴파일된다.

## SQL-STRING-CONCAT

**위험.** SQL 문자열에 값을 이어 붙이면 `' OR '1'='1` 같은 입력으로 조건을 바꿀 수 있다.

**판정.**
- 확정: 이어 붙인 값이 요청에서 온다. `ORDER BY`, 테이블명, 컬럼명도 마찬가지다.
- 오탐: 이어 붙인 값이 상수(`static final`)이거나, 화이트리스트로 고른 값이다. `?` 개수를 늘리는 `IN (?, ?, ?)` 생성은 오탐이다.
- 스캐너는 `sb.append(" WHERE ID = '"); sb.append(id);`처럼 두 문장으로 나눈 연결은 잡지 못한다. 후보 주변의 `StringBuilder`도 같이 본다.

**수정.**

```java
PreparedStatement ps = conn.prepareStatement("SELECT * FROM BOARD WHERE ID = ?");
ps.setString(1, id);
```

정렬 컬럼처럼 바인딩할 수 없는 자리는 화이트리스트로 고른다.

```java
private static final Set<String> SORT_COLUMNS =
        new HashSet<String>(Arrays.asList("REG_DT", "TITLE", "HIT"));

String col = SORT_COLUMNS.contains(sort) ? sort : "REG_DT";
```

JPA는 `createQuery("... WHERE id = :id").setParameter("id", id)`를 쓴다.

## SQL-MYBATIS-ANNOTATION

MyBatis 어노테이션(`@Select` 등) 안의 `${}`. 판정과 수정은 `SQL-MYBATIS-DOLLAR`와 같다.

## SQL-MYBATIS-DOLLAR

**위험.** `${}`는 값을 SQL에 그대로 넣는다. `#{}`는 바인딩한다.

**판정.**
- 확정: `${}`의 값이 요청에서 온다. Mapper id → DAO·Mapper 인터페이스 → Service → Controller 파라미터 순으로 따라간다.
- 오탐: 값이 서버 상수이거나 화이트리스트를 거쳤다.

**수정.** 값 자리는 `#{}`로 바꾼다. `LIKE`는 `LIKE '%' || #{keyword} || '%'`(Oracle), `LIKE CONCAT('%', #{keyword}, '%')`(MySQL)로 쓴다. 정렬 컬럼은 Java에서 화이트리스트로 고른 뒤에만 `${}`로 넣는다.

## SQL-IBATIS-DOLLAR

iBATIS의 `$var$`. `#var#`로 바꾼다. 나머지는 `SQL-MYBATIS-DOLLAR`와 같다.

## CODE-SCRIPT-EVAL

**위험.** `ScriptEngine.eval`에 외부 입력이 들어가면 서버에서 임의 코드가 실행된다. Nashorn·Rhino는 Java 클래스에 접근할 수 있다.

**판정.** 확정: `eval` 인자가 요청에서 온다. 오탐: 스크립트가 서버 리소스 파일이고 입력은 바인딩(`Bindings`)으로만 넘긴다.

**수정.** 외부 입력을 스크립트 문자열에 넣지 않는다. 계산식이 필요하면 허용 문자(`[0-9+\-*/(). ]`)를 화이트리스트로 검사하거나, 전용 파서를 쓴다.

## PATH-FILE-OPEN

**위험.** 요청값이 파일 경로에 들어가면 `../`로 기준 폴더 밖의 파일을 읽거나 덮어쓴다.

**판정.**
- 확정: 파일명·경로가 요청에서 오고, 정규화(canonical) 뒤 기준 폴더 안인지 검사하지 않는다.
- 오탐: 경로를 서버가 만든다. 예를 들어 파일 ID로 DB를 조회해 저장 경로를 얻는다. 또는 경로가 상수다.
- 가드 있음: 검사가 그 경로에 실제로 적용되는지, 검사 실패 시 요청을 거부하는지 본다. `../`만 지우는 블랙리스트는 `....//`로 우회되므로 확정이다.

**수정.**

```java
File base = new File(UPLOAD_DIR).getCanonicalFile();
File target = new File(base, fileName).getCanonicalFile();
if (!target.toPath().startsWith(base.toPath())) {
    throw new IllegalArgumentException("허용되지 않은 파일 경로");
}
```

`Path.startsWith`는 경로 요소 단위로 비교한다. 문자열 `startsWith`로 바꾸면 `/data/upload2` 우회가 생긴다.

## CMD-EXEC

**위험.** 명령 문자열에 외부 입력이 들어가면 `; rm -rf /`, `| nc ...` 같은 명령이 덧붙는다.

**판정.**
- 확정: 명령 문자열이나 인자가 요청에서 온다. `sh -c`, `cmd /c`로 감싸면 특히 위험하다.
- 오탐: 명령과 인자가 모두 상수다.
- 검토 필요: 인자만 외부 값이고 `ProcessBuilder`에 배열로 넘긴다. 셸 해석은 없지만, 그 프로그램이 인자를 옵션으로 해석할 수 있다(`-o` 등).

**수정.** 셸을 거치지 않고 배열로 넘긴다. 인자는 화이트리스트로 검사한다.

```java
if (!HOST_PATTERN.matcher(host).matches()) {   // 예: ^[A-Za-z0-9.-]{1,253}$
    throw new IllegalArgumentException("허용되지 않은 값");
}
Process p = new ProcessBuilder("ping", "-c", "1", host).start();
```

## UPLOAD-SAVE

**위험.** 확장자 검사 없이 저장하면 `.jsp` 웹셸이 올라가 실행된다.

**판정.**
- 확정: 확장자 화이트리스트 검사가 없다. 또는 블랙리스트(`.jsp` 금지)만 있다. 또는 웹 루트 아래에 원본 파일명으로 저장한다.
- 오탐: 확장자 화이트리스트 검사가 있고, 저장 파일명을 서버가 만들고, 저장 위치가 웹 루트 밖이다.
- 이 규칙은 저장 지점을 모두 잡는다. 검사 코드는 같은 메서드나 공통 유틸에 있으니 따라가서 확인한다.

**수정.**

```java
private static final Set<String> ALLOWED_EXT =
        new HashSet<String>(Arrays.asList("jpg", "png", "pdf", "hwp", "xlsx"));

String original = file.getOriginalFilename();
String ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
if (!ALLOWED_EXT.contains(ext)) {
    throw new IllegalArgumentException("허용되지 않은 파일 형식");
}
File saved = new File(UPLOAD_DIR, UUID.randomUUID().toString());   // 웹 루트 밖, 서버가 만든 이름
file.transferTo(saved);
```

원본 파일명은 DB에만 저장한다. 파일 크기 제한(`maxUploadSize`)도 확인한다.

## REDIRECT-OPEN

**위험.** 리다이렉트 주소가 요청에서 오면 피싱 사이트로 보낼 수 있다.

**판정.**
- 확정: 주소가 요청값이고 검사가 없다. `/`로 시작하는지만 보는 검사는 `//evil.com`으로 우회되므로 확정이다.
- 오탐: `request.getContextPath() + "/고정경로"`처럼 경로가 고정이다.

**수정.** 이동할 곳을 화이트리스트로 고르거나, 내부 경로만 허용한다.

```java
if (returnUrl == null || !returnUrl.startsWith("/") || returnUrl.startsWith("//")
        || returnUrl.contains("\\") || returnUrl.contains(":")) {
    returnUrl = "/main.do";
}
```

## XXE-PARSER

**위험.** DTD를 허용하는 파서는 `<!ENTITY x SYSTEM "file:///etc/passwd">`로 서버 파일을 읽거나 내부망에 요청한다.

**판정.**
- 확정: 외부에서 받은 XML(업로드, 요청 본문, 외부 API 응답)을 파싱하고 DTD·외부 개체를 끄지 않았다.
- 오탐: 파싱 대상이 서버에 배포된 설정 파일뿐이다.
- 가드 있음: 설정이 그 팩토리 인스턴스에 적용되는지 본다. `FEATURE_SECURE_PROCESSING`만으로는 JDK 버전에 따라 외부 개체가 막히지 않는다.

**수정.**

```java
DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
dbf.setFeature("http://xml.org/sax/features/external-general-entities", false);
dbf.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
dbf.setXIncludeAware(false);
dbf.setExpandEntityReferences(false);
```

`XMLInputFactory`는 `setProperty(XMLInputFactory.SUPPORT_DTD, false)`를 쓴다.

## XPATH-CONCAT

**위험.** XPath 식에 값을 이어 붙이면 `' or '1'='1`로 다른 노드를 읽는다.

**판정.** 확정: 이어 붙인 값이 요청에서 온다. 오탐: 상수다.

**수정.** `XPathVariableResolver`로 값을 변수로 넘기고 식은 `//user[@name=$name]`처럼 고정한다.

## LDAP-CONCAT

**위험.** LDAP 필터에 값을 이어 붙이면 `*)(uid=*`로 필터를 바꾼다.

**판정.** 확정: 이어 붙인 값이 요청에서 온다. 오탐: 상수다.

**수정.** 필터 인자 배열을 쓴다. JNDI가 값을 이스케이프한다.

```java
ctx.search("ou=people", "(uid={0})", new Object[] {uid}, controls);
```

## SSRF-URL

**위험.** 서버가 요청할 주소를 사용자가 정하면 내부망(`http://10.0.0.5/admin`)이나 클라우드 메타데이터(`http://169.254.169.254/`)에 접근한다.

**판정.**
- 확정: URL 전체나 호스트가 요청에서 온다.
- 오탐: 호스트가 설정값이고 요청은 경로·쿼리 일부만 정한다. 이때도 경로에 `@`, `//`가 들어갈 수 있는지 본다.

**수정.** 접속할 호스트를 화이트리스트로 고른다. 사용자에게는 호스트 대신 키(`site=A`)를 받는다.

```java
String base = ALLOWED_SITES.get(siteKey);   // Map<String, String>, 서버 설정
if (base == null) {
    throw new IllegalArgumentException("허용되지 않은 대상");
}
URL url = new URL(base + "/api/info");
```

## HEADER-SPLIT

**위험.** 헤더·쿠키 값에 `\r\n`이 들어가면 응답을 나눠 다른 헤더나 본문을 끼워 넣는다.

**판정.**
- 확정: 값이 요청에서 오고 `\r`, `\n`을 거르지 않는다. 파일 다운로드의 `Content-Disposition` 파일명이 대표적이다.
- 오탐: 값이 상수이거나 서버가 만든 값(세션 ID 등)이다.
- 최근 컨테이너(Tomcat 8.5 이상 등)는 헤더의 개행을 막는다. 리포트에 WAS 버전을 확인하라고 적되, 판정은 코드 기준으로 한다.

**수정.**

```java
String safe = fileName.replaceAll("[\\r\\n]", "");
String encoded = URLEncoder.encode(safe, "UTF-8").replace("+", "%20");
response.setHeader("Content-Disposition", "attachment; filename=\"" + encoded + "\"");
```

## FORMAT-STRING

**위험.** 포맷 문자열 자리에 외부 입력이 들어가면 `%n`, `%s` 등으로 예외를 일으키거나 의도하지 않은 인자를 출력한다.

**판정.** 확정: 첫 인자(포맷)가 요청에서 온다. 오탐: 포맷이 상수이고 입력은 인자로만 들어간다.

**수정.** `String.format("%s", name)`처럼 포맷을 상수로 둔다.
