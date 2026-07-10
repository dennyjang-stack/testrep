# DESIGN — 게시판 REST API

TRD의 모든 인수 조건을 충족하는 기술 설계. 스택·코딩 제약은 `CLAUDE.md`를 권위로 따른다.
이 문서는 **무엇을 어떤 순서로 빌드할지**와 **각 인수 조건을 어떻게 충족·테스트할지**를 정의한다.

## 1. 스택 · 빌드

- Java 21 (Gradle toolchain 고정), Spring Boot 3.5.x, `spring-boot-starter-web`
- Gradle Kotlin DSL(`build.gradle.kts`) — Groovy DSL 금지
- 저장소는 인메모리(`ConcurrentHashMap`) — 외부 DB·Docker 없음
- 의존성 버전은 Spring Boot BOM에 위임(스타터에 버전 미기재)
- 검증용 `spring-boot-starter-validation` 추가 필요(아래 3.4 참조) → 근거는 `IMPROVEMENTS.md`에 기록

## 2. 패키지 구조 (feature by package)

```
com.example.board
  BoardApplication                     // @SpringBootApplication 진입점
  post/
    PostController                     // REST 엔드포인트, DTO 변환만
    PostService                        // 비즈니스 로직, id·시간 발급
    PostRepository                     // ConcurrentHashMap 기반 인메모리 저장소
    Post                               // 도메인 (package-private, 컨트롤러 밖으로 노출 금지)
    PostRequest                        // 생성 요청 record (title, author, content)
    PostUpdateRequest                  // 수정 요청 record (title, content)
    PostResponse                       // 응답 record (id, title, author, content, createdAt, updatedAt)
    PostNotFoundException              // 도메인 예외 → 404 매핑
  common/
    ApiExceptionHandler                // @RestControllerAdvice, 모든 예외를 ErrorResponse로
    ErrorResponse                      // {timestamp, status, message, errors[]}
    FieldErrorDetail                   // errors[] 항목 (field, reason)
```

- 접근 제어자 최소화: `Post`, `PostRepository` 등 패키지 외부에서 안 쓰는 것은 `public` 지양.
- 생성자 주입만 사용, 의존성은 `final`. Lombok 금지, DTO는 `record`.

## 3. 컴포넌트 상세

### 3.1 도메인 — `Post`

필드: `Long id`, `String title`, `String author`, `String content`, `Instant createdAt`, `Instant updatedAt`.
불변(immutable)로 다루고, 수정 시 새 인스턴스를 만들어 저장한다(`withUpdate(title, content, now)` 같은 메서드).
`author`·`createdAt`은 수정 시 그대로 승계 → TRD "작성자·createdAt 불변" 보장.

### 3.2 저장소 — `PostRepository`

- `ConcurrentHashMap<Long, Post>` + `AtomicLong` 시퀀스로 id 발급(클라이언트가 id 지정 불가).
- 메서드: `save(Post)`, `findById(Long): Optional<Post>`, `findAll(): List<Post>`, `deleteById(Long): boolean`.
- `null` 반환 금지: 단건은 `Optional`, 목록은 빈 리스트.
- 정렬은 서비스 계층에서 수행(저장소는 단순 조회).

### 3.3 서비스 — `PostService`

- `create(PostRequest)`: id·`createdAt`·`updatedAt`(=createdAt) 발급 후 저장 → `Post` 반환.
- `findAll()`: `createdAt` 내림차순 정렬(동일 시각이면 id 내림차순 tie-break) 후 반환.
- `findById(Long)`: 없으면 `PostNotFoundException`.
- `update(Long, PostUpdateRequest)`: 없으면 `PostNotFoundException`, 있으면 title·content만 교체하고 `updatedAt` 갱신.
- `delete(Long)`: 없으면 `PostNotFoundException`.
- 시간은 `Instant.now()`(UTC 기준). 테스트 결정성을 위해 `Clock`을 생성자 주입하여 고정 가능하게 한다.

### 3.4 검증 — `jakarta.validation`

- `PostRequest`: `title` `@NotBlank @Size(max=100)`, `author` `@NotBlank`, `content` `@NotBlank @Size(max=5000)`.
- `PostUpdateRequest`: `title` `@NotBlank @Size(max=100)`, `content` `@NotBlank @Size(max=5000)`.
- 컨트롤러에서 `@Valid`로 트리거. 수동 `if (title == null)` 금지.
- `spring-boot-starter-validation` 의존성이 필요(웹 스타터에 기본 포함되지 않음).

### 3.5 컨트롤러 — `PostController`

| 메서드 | 경로 | 요청 | 성공 응답 |
|---|---|---|---|
| POST | `/posts` | `@Valid PostRequest` | 201 + `PostResponse`, `Location: /posts/{id}` |
| GET | `/posts` | — | 200 + `List<PostResponse>` (빈 배열 가능) |
| GET | `/posts/{id}` | — | 200 + `PostResponse` |
| PUT | `/posts/{id}` | `@Valid PostUpdateRequest` | 200 + `PostResponse` |
| DELETE | `/posts/{id}` | — | 204 (본문 없음) |

- `Post` → `PostResponse` 변환은 컨트롤러(또는 `PostResponse.from(Post)` 정적 팩토리)에서만. 도메인 미노출.
- `Location` 헤더는 `ServletUriComponentsBuilder` 또는 `ResponseEntity.created(URI)`로 생성.

### 3.6 예외 처리 — `ApiExceptionHandler` (`@RestControllerAdvice`)

- `PostNotFoundException` → 404, `message`에 사유, `errors[]`는 비움.
- `MethodArgumentNotValidException`(검증 실패) → 400, `errors[]`에 `{field, reason}` 목록 채움.
- 컨트롤러 내 `try/catch`로 상태 코드 만들지 않음. 상태 코드 생성은 이 한 곳에서만.

### 3.7 에러 형식 — `ErrorResponse`

```json
{
  "timestamp": "2026-07-10T00:00:00Z",
  "status": 400,
  "message": "요청 값이 올바르지 않습니다",
  "errors": [ { "field": "title", "reason": "공백일 수 없습니다" } ]
}
```

- `timestamp`는 `Instant`(ISO-8601 UTC 직렬화). `errors`는 빈 배열 허용(404 등).
- Jackson 기본 `Instant` 직렬화가 타임스탬프(숫자)로 나가지 않도록 `spring.jackson.serialization.write-dates-as-timestamps=false` 설정
  (또는 `JavaTimeModule` 자동 등록 확인). 시간 직렬화 인수 조건 충족의 핵심.

## 4. 인수 조건 → 충족 방법 → 테스트 매핑

| # | 인수 조건 | 충족 | 테스트(성공/실패) |
|---|---|---|---|
| 1 | POST 201 + id·createdAt + Location | 컨트롤러 `ResponseEntity.created` | 성공: 201·헤더·바디 필드 / 실패: 검증 400 |
| 2 | GET 목록 createdAt 내림차순, 빈 배열 | 서비스 정렬 | 성공: 정렬 검증, 빈 목록 `[]` |
| 3 | GET 단건 200/404 | 서비스 `findById` | 성공: 200 / 실패: 404 |
| 4 | PUT 200/404 | 서비스 `update` | 성공: 200 / 실패: 404 |
| 5 | PUT author·createdAt 불변, updatedAt 갱신 | `Post.withUpdate` | createdAt 동일·updatedAt 변경 검증 |
| 6 | DELETE 204/404 | 서비스 `delete` | 성공: 204 / 실패: 404 |
| 7 | 빈 title/content → 400 + 사유 | `@NotBlank` + 핸들러 | 실패: 공백 title, 공백 content |
| 8 | title>100 / content>5000 → 400 | `@Size(max=..)` | 실패: 101자 title, 5001자 content |
| 9 | 에러 형식 통일 | `ErrorResponse` | 400·404 응답 스키마 검증 |
| 10 | 시간 ISO-8601 UTC | Jackson 설정 | 응답 JSON 문자열 패턴 검증 |
| 11 | 항목마다 성공·실패 테스트 전부 통과 | 위 전부 | `./gradlew clean build` 종료코드 0 |

## 5. 테스트 전략

- 웹 계층: `@WebMvcTest(PostController.class)` + `MockMvc`, `PostService`는 `@MockitoBean`.
  → 상태 코드·헤더·응답 스키마·검증 400·404 매핑 검증.
- 서비스: 순수 단위 테스트(스프링 컨텍스트 불필요). 고정 `Clock` 주입으로 시간 결정성 확보.
  → 정렬, 부분 수정(불변 필드), 예외 발생 검증.
- 저장소: 필요 시 단위 테스트(id 발급, Optional 반환).
- JUnit 5 + AssertJ(`assertThat`). `@DisplayName`은 한국어 문장, 메서드명은 영어 스네이크케이스.
- 각 테스트 `// given // when // then` 구획. TDD: 실패하는 테스트 → 통과하는 최소 구현.

## 6. 빌드 증분 순서 (다음에 빌드할 것)

작고 점진적으로, 각 단계는 컴파일·테스트 통과 상태를 유지한다.

1. **증분 A — 프로젝트 골격**: `build.gradle.kts`(web + validation), `settings.gradle.kts`, Gradle Wrapper,
   `BoardApplication`, Jackson 시간 설정. `./gradlew build`로 컨텍스트 로딩만 확인.
2. **증분 B — 생성·조회**: `Post`, `PostRepository`, `PostService`, DTO, `PostController`의 POST·GET(목록/단건).
   `ApiExceptionHandler`의 404 + `ErrorResponse`. 정렬·Location·404 테스트.
3. **증분 C — 검증**: 검증 애너테이션 + 400 매핑(`errors[]`). 공백·길이 초과 실패 테스트.
4. **증분 D — 수정·삭제**: PUT(부분 수정·불변 필드·updatedAt), DELETE(204/404). 관련 성공·실패 테스트.

> **다음 IMPLEMENT 페이즈의 대상은 증분 A(프로젝트 골격)**이다. 이후 사이클에서 B→C→D로 확장한다.

## 7. 핵심 결정 (Key decisions)

- **id 타입 `Long` + `AtomicLong`**: 인메모리에서 단조 증가·경합 안전. UUID는 불필요한 복잡성.
- **`Post` 불변 + 수정 시 새 인스턴스**: 불변 필드(author·createdAt) 실수 변경 방지, 동시성 안전.
- **`Clock` 주입**: 시간 관련 인수 조건(정렬·updatedAt)을 결정적으로 테스트하기 위함.
- **검증 스타터 도입**: 선언적 검증(`@NotBlank/@Size`) 요구를 충족. 근거는 `IMPROVEMENTS.md`에 남긴다.
- **에러 스키마 단일화**: `@RestControllerAdvice` 한 곳에서 400·404를 동일 `ErrorResponse`로 변환.
