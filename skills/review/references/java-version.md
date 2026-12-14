# Java 버전별 수정안 문법 기준

수정안은 SKILL.md 2단계에서 정한 버전에서 컴파일되어야 한다. 이 문서에 없는 API가 필요하면 Javadoc의 `@since`를 확인하고 쓴다.

## Java 9 이상 프로젝트

대상 버전이 9 이상이면 아래 API를 써도 된다. 대상 버전보다 높은 `@since`의 API는 쓰지 않는다.

| 버전 | 보안 수정에 자주 쓰는 것 |
|---|---|
| 9 | `ObjectInputStream.setObjectInputFilter`, `ObjectInputFilter.Config.createFilter`, `List.of`·`Set.of` |
| 10 | `var` |
| 11 | `java.net.http.HttpClient`, `Path.of`, `String.isBlank`·`strip` |
| 17 | `record`, 텍스트 블록, `instanceof` 패턴 |

같은 수정이라도 프로젝트 코드가 이 문법을 쓰지 않으면 프로젝트 관례를 따른다.

## Java 7·8 모두 쓰면 안 되는 것 (Java 9 이상)

- `var` (10)
- `List.of`, `Set.of`, `Map.of` (9)
- `record` (16), 텍스트 블록 (15), switch 식 (14)
- `String.isBlank`, `strip`, `repeat` (11)
- `Files.readString`, `Files.writeString` (11)
- `InputStream.transferTo` (9)
- `Optional.isEmpty` (11)
- try-with-resources 괄호 안에 이미 선언된 변수만 쓰는 형태 (9)

## Java 7에서 쓸 수 있는 것

- 다이아몬드 `new HashMap<>()`
- try-with-resources `try (InputStream in = ...) { }`
- multi-catch `catch (IOException | SQLException e)`
- `switch`에 `String`
- `java.nio.file.Path`, `Paths`, `Files` (`Files.copy(path, out)` 포함)
- `java.util.Objects`, `java.nio.charset.StandardCharsets`

## Java 8에서만 쓸 수 있는 것 (Java 7이면 대체)

| Java 8 | Java 7 대체 |
|---|---|
| 람다, 메서드 참조 | 익명 클래스 또는 for 문 |
| `stream()`, `Collectors` | for 문 |
| `Optional` | `null` 검사 |
| `java.time` (`LocalDate` 등) | `SimpleDateFormat`. 스레드 안전하지 않으므로 `static` 필드로 공유하지 말고 호출마다 새로 만든다 |
| `String.join` | `StringBuilder` 반복 |
| `java.util.Base64` | commons-codec `org.apache.commons.codec.binary.Base64` (eGovFrame 의존성에 보통 포함됨, 빌드 파일에서 확인) |
| `Map.getOrDefault`, `putIfAbsent`, `computeIfAbsent` | `containsKey` 또는 `get` 뒤 `null` 검사 |
| `Collection.removeIf`, `Iterable.forEach` | `Iterator` 또는 for 문 |
| 인터페이스 `default` 메서드 | 추상 클래스 또는 유틸 클래스 |

## 같은 수정의 버전별 예: 화이트리스트 검사

Java 8:

```java
private static final Set<String> SORT_COLUMNS =
        new HashSet<>(Arrays.asList("USER_ID", "USER_NM", "REG_DT"));

String sort = Optional.ofNullable(searchVO.getSortColumn())
        .filter(SORT_COLUMNS::contains)
        .orElse("USER_ID");
searchVO.setSortColumn(sort);
```

Java 7:

```java
private static final Set<String> SORT_COLUMNS =
        new HashSet<>(Arrays.asList("USER_ID", "USER_NM", "REG_DT"));

String sort = searchVO.getSortColumn();
if (sort == null || !SORT_COLUMNS.contains(sort)) {
    sort = "USER_ID";
}
searchVO.setSortColumn(sort);
```

Java 7 형태는 Java 8에서도 컴파일된다. 판단이 애매하면 Java 7 형태로 쓴다.
