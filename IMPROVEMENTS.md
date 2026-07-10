# Improvements & findings

_Appended by VERIFY and EVALUATE. Checked off ("- [x]") by IMPLEMENT._
_Open items use "- [ ]". Empty Open list + green verify is the signal to create DONE._

## Open

- [x] (design/c1) `spring-boot-starter-validation` 의존성 추가 근거: TRD 인수 조건 6·7·8(제목/본문 공백 불가, 길이 제한, 검증 실패 400+사유)을 CLAUDE.md의 "검증은 jakarta.validation으로 선언적 처리" 제약에 맞춰 충족하려면 `@Valid @NotBlank @Size`가 필요하다. `spring-boot-starter-web`에는 Bean Validation 구현체(Hibernate Validator)가 기본 포함되지 않으므로 별도 스타터가 필요하다. 버전은 Spring Boot BOM에 위임(버전 미기재).

- [x] (implement/c1) `org.gradle.toolchains.foojay-resolver-convention`(1.0.0) 플러그인 추가 근거: CLAUDE.md가 "Java 21(toolchain으로 고정)"을 요구하지만, 실행 환경에 설치된 JDK는 21이 아니다(로컬에는 다른 버전만 존재). Gradle의 Java 툴체인이 로컬에서 21을 찾지 못하면 빌드가 실패하므로, 이 리졸버로 필요한 JDK 21을 자동 프로비저닝하게 한다. 외부 DB·브로커가 아닌 빌드 도구 보조 플러그인이며 Gradle 공식 컨벤션 플러그인이다.

## Verify

## Verify failures
