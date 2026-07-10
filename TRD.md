# TRD — 게시판 (Bulletin Board) REST API

## Goal

글을 작성·조회·수정·삭제(CRUD)할 수 있는 게시판 REST API를 만든다.
외부 의존성 없이 단독 실행되며, 모든 기능은 테스트로 고정한다.

## 용어

- **글(Post)** — 게시판의 항목 하나. `id`, `title`, `author`, `content`, `createdAt`, `updatedAt`을 가진다.
- **id** — 서버가 발급하는 식별자. 클라이언트가 지정할 수 없다.

## 기능 요구사항

1. **작성** — 제목·작성자·본문을 받아 글을 만든다. `id`와 `createdAt`은 서버가 채운다.
2. **목록** — 모든 글을 최신순(`createdAt` 내림차순)으로 반환한다.
3. **단건 조회** — id로 글 하나를 반환한다.
4. **수정** — 제목과 본문만 바꿀 수 있다. 작성자와 `createdAt`은 불변이며, `updatedAt`이 갱신된다.
5. **삭제** — id로 글을 지운다.
6. **검증** — 제목과 본문은 공백일 수 없다. 제목은 100자, 본문은 5,000자를 넘을 수 없다.
7. **에러 형식** — 모든 에러 응답은 동일한 JSON 형태를 가진다.

## Acceptance criteria

- [x] `POST /posts` — `{title, author, content}` → **201**, 본문에 `id`·`createdAt` 포함, `Location: /posts/{id}` 헤더 반환
- [x] `GET /posts` — **200**, 글 목록을 `createdAt` 내림차순으로 반환 (글이 없으면 빈 배열 `[]`)
- [x] `GET /posts/{id}` — 존재하면 **200** + 해당 글, 없으면 **404**
- [x] `PUT /posts/{id}` — `{title, content}` → **200** + 수정된 글, 없으면 **404**
- [x] `PUT /posts/{id}` 는 `author`와 `createdAt`을 변경하지 않고, `updatedAt`을 갱신한다
- [x] `DELETE /posts/{id}` — 존재하면 **204**, 없으면 **404**
- [x] `title` 또는 `content`가 빈 값(공백 포함)이면 **400**, 응답에 어떤 필드가 왜 틀렸는지 포함
- [x] `title` 100자 초과 또는 `content` 5,000자 초과면 **400**
- [x] 모든 에러 응답은 `{timestamp, status, message, errors[]}` 형태를 따른다
- [x] 시간 값은 모두 ISO-8601(UTC) 문자열로 직렬화된다
- [x] 위 각 항목마다 **성공 케이스와 실패 케이스 테스트**가 존재하고 전부 통과한다

## Out of scope

- 인증 / 회원 관리
- 댓글, 첨부파일, 좋아요
- 페이지네이션, 검색, 정렬 옵션
- 외부 DB 영속화 (인메모리로 충분)
- 프론트엔드 UI
