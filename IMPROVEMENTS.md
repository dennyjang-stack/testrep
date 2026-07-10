# Improvements & findings

_Appended by VERIFY and EVALUATE. Checked off ("- [x]") by IMPLEMENT._
_Open items use "- [ ]". Empty Open list + green verify is the signal to create DONE._

## Open

- [ ] (design/c1) `spring-boot-starter-validation` 의존성 추가 근거: TRD 인수 조건 6·7·8(제목/본문 공백 불가, 길이 제한, 검증 실패 400+사유)을 CLAUDE.md의 "검증은 jakarta.validation으로 선언적 처리" 제약에 맞춰 충족하려면 `@Valid @NotBlank @Size`가 필요하다. `spring-boot-starter-web`에는 Bean Validation 구현체(Hibernate Validator)가 기본 포함되지 않으므로 별도 스타터가 필요하다. 버전은 Spring Boot BOM에 위임(버전 미기재).

## Verify

## Verify failures
