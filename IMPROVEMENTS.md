# Improvements & findings

_Appended by VERIFY and EVALUATE. Checked off ("- [x]") by IMPLEMENT._
_Open items use "- [ ]". Empty Open list + green verify is the signal to create DONE._

## Open

- [x] (design/c1) `spring-boot-starter-validation` 의존성 추가 근거: TRD 인수 조건 6·7·8(제목/본문 공백 불가, 길이 제한, 검증 실패 400+사유)을 CLAUDE.md의 "검증은 jakarta.validation으로 선언적 처리" 제약에 맞춰 충족하려면 `@Valid @NotBlank @Size`가 필요하다. `spring-boot-starter-web`에는 Bean Validation 구현체(Hibernate Validator)가 기본 포함되지 않으므로 별도 스타터가 필요하다. 버전은 Spring Boot BOM에 위임(버전 미기재).

- [x] (implement/c1) `org.gradle.toolchains.foojay-resolver-convention`(1.0.0) 플러그인 추가 근거: CLAUDE.md가 "Java 21(toolchain으로 고정)"을 요구하지만, 실행 환경에 설치된 JDK는 21이 아니다(로컬에는 다른 버전만 존재). Gradle의 Java 툴체인이 로컬에서 21을 찾지 못하면 빌드가 실패하므로, 이 리졸버로 필요한 JDK 21을 자동 프로비저닝하게 한다. 외부 DB·브로커가 아닌 빌드 도구 보조 플러그인이며 Gradle 공식 컨벤션 플러그인이다.

## Verify

- cycle green: 모든 테스트 통과. `JAVA_HOME=/opt/java/openjdk ./gradlew clean build --no-daemon` 종료 코드 0, 테스트 33개(성공 33, 실패 0, 에러 0). `BoardApplicationTests` 1, `PostControllerTest` 18, `PostRepositoryTest` 4, `PostServiceTest` 10.
- `POST /posts` 201 + `id`·`createdAt` 포함 + `Location: /posts/{id}` 헤더: `PostControllerTest#create_post_returns_201_with_location_and_body`로 확인(헤더값 `/posts/1`, `$.id`, `$.createdAt` 검증). 컨트롤러는 `ResponseEntity.created(URI.create("/posts/" + id))` 사용(`PostController.java:34`).
- `GET /posts` 200 + `createdAt` 내림차순, 빈 배열: 정렬 로직 자체는 실제 `Clock`으로 `PostServiceTest#find_all_sorts_by_created_at_descending`·`#find_all_breaks_tie_by_id_descending`(동시각 tie-break)로 검증. 컨트롤러 계층에서는 `PostControllerTest#find_all_returns_200_with_posts_in_service_order`(서비스가 준 순서를 그대로 직렬화하는지)와 `#find_all_returns_empty_array_when_no_posts`로 확인. 빈 목록은 저장소 계층까지 `PostRepositoryTest#find_all_returns_empty_list_when_no_posts`로도 커버.
- `GET /posts/{id}` 200/404: `PostControllerTest#find_by_id_returns_200_when_exists`, `#find_by_id_returns_404_when_not_found`로 확인.
- `PUT /posts/{id}` 200/404, `author`·`createdAt` 불변·`updatedAt` 갱신: 컨트롤러 `#update_post_returns_200_with_unchanged_author_and_created_at`(응답 JSON에서 author·createdAt 그대로, updatedAt만 바뀜을 확인), `#update_post_returns_404_when_not_found`. 실제 불변 로직은 `PostServiceTest#update_changes_title_and_content_but_keeps_author_and_created_at`에서 고정 `Clock` 두 개로 시각을 분리해 검증(`Post.withUpdate`가 author·createdAt을 그대로 승계, `PostService.update`가 새 `Instant`로 updatedAt만 교체 — `Post.java:14`, `PostService.java:41-46`).
- `DELETE /posts/{id}` 204/404: `PostControllerTest#delete_post_returns_204_when_exists`, `#delete_post_returns_404_when_not_found`. 저장소 삭제 자체는 `PostServiceTest#delete_removes_post`, `PostRepositoryTest#delete_by_id_returns_false_when_absent`로 보강.
- 공백(공백 문자 포함)·길이초과 → 400 + 어떤 필드가 왜 틀렸는지: `PostRequest`/`PostUpdateRequest`에 `@NotBlank(message=...)` `@Size(max=..., message=...)`를 선언(수동 `if` 검증 없음, `PostController.java`에 `try/catch` 없음). POST 쪽은 `create_post_with_blank_title_returns_400`·`_blank_content_`·`_title_over_100_chars_`·`_content_over_5000_chars_`로 확인. **검증 갭 발견**: 기존에는 PUT(수정) 쪽에 `title` 공백 케이스만 있고 `content` 공백·길이초과 케이스가 없어 인수 조건 "위 각 항목마다 성공·실패 케이스 테스트가 존재"를 완전히 충족하지 못했음 → VERIFY에서 `PostControllerTest`에 `update_post_with_blank_content_returns_400`, `update_post_with_title_over_100_chars_returns_400`, `update_post_with_content_over_5000_chars_returns_400` 3개를 추가해 실제로 400 + `errors[].field`가 채워짐을 확인(모두 통과, 프로덕션 코드는 이미 `PostUpdateRequest`에 동일한 애너테이션이 있어 수정 불필요).
- 에러 응답 `{timestamp, status, message, errors[]}` 통일: `ApiExceptionHandler`가 `PostNotFoundException`→404, `MethodArgumentNotValidException`→400을 모두 같은 `ErrorResponse` 레코드로 변환(`ApiExceptionHandler.java`). `find_by_id_returns_404_when_not_found`에서 `timestamp`·`status`·`message`·`errors`(빈 배열) 존재를 확인, `create_post_with_blank_title_returns_400`에서 `errors[].field`가 채워짐을 확인.
- 시간 ISO-8601(UTC) 직렬화: `application.yml`의 `spring.jackson.serialization.write-dates-as-timestamps: false`로 `Instant`가 숫자 타임스탬프가 아닌 문자열로 나가도록 설정. `PostControllerTest#time_fields_are_serialized_as_iso8601_utc_string`에서 `$.createdAt`/`$.updatedAt`이 `"2026-07-10T00:00:00Z"` 문자열로 직렬화됨을 확인.
- CLAUDE.md 코딩 제약 준수 확인(정적 점검): 생성자 주입만 사용·의존성 `final`(`PostController`/`PostService`/`PostRepository` 필드 전부 `final`, `@Autowired` 필드/세터 주입 없음 — main 소스 `grep` 확인), DTO는 `record`(`PostRequest`/`PostUpdateRequest`/`PostResponse`/`ErrorResponse`/`FieldErrorDetail`), Lombok 미사용, `null` 미반환(`PostRepository.findById`는 `Optional`, `findAll`은 빈 리스트), 예외 처리는 `ApiExceptionHandler` 한 곳(컨트롤러에 `try/catch` 없음), 시간은 `Instant`만 사용(`Date`/`Calendar` 미사용), 접근 제어자 최소화(`PostNotFoundException`만 패키지 밖 참조 때문에 `public`, 나머지는 package-private), Gradle Kotlin DSL만 존재(`build.gradle`/`.gradle` Groovy 파일 없음), 의존성 버전은 BOM 위임(스타터에 버전 미기재), `useJUnitPlatform()` 유지, JUnit5+AssertJ만 사용(Hamcrest/JUnit4 미사용).
- (design/c1)·(implement/c1) Open 항목 2건은 근거가 타당하고(검증 스타터 필요성, foojay 리졸버로 JDK21 툴체인 자동 프로비저닝) 실제 빌드가 `JAVA_HOME=/opt/java/openjdk`(실제로는 JDK 26이 설치되어 있으나 foojay 리졸버가 toolchain 21을 자동 다운로드해 사용)로 정상 통과함을 재확인. 이미 IMPLEMENT 단계에서 `[x]`로 표시되어 있고 변경 없음.
- 남은 Open 항목 없음, 빌드 그린, TRD 인수 조건 11개 전부 체크 완료 → DONE 신호 조건 충족(단, DONE 파일 생성은 EVALUATE 페이즈의 몫이므로 여기서는 생성하지 않음).

## Verify failures

## Evaluate

- (evaluate/c1) EVALUATE 검토 완료: TRD 인수 조건 11개 모두 `- [x]`이고 마지막 VERIFY가 green(`./gradlew clean build` 종료 코드 0, 테스트 33개 통과). VERIFY의 체크 근거를 프로덕션 코드·테스트와 직접 대조해 독립 검증했고, 되돌릴 부실 체크는 없었다. 특히 목록 정렬(createdAt 내림차순·id tie-break)과 수정 불변성(author·createdAt 승계, updatedAt만 갱신)은 컨트롤러 목이 아니라 실제 `Clock`+실제 저장소를 쓰는 `PostServiceTest`로 결정적으로 검증됨을 확인. TRD 범위 내 남은 미흡 항목 없음 → 루프 종료(DONE 생성).
