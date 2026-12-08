# F-ONE Backend

Spring Boot 기반 F-ONE 금융운영 업무 통합 포탈 API 서버입니다. 사용자 인증과 관리, 시스템 및 메뉴 관리, 메뉴 권한 신청·승인, 하위 시스템 SSO handoff, 공지사항과 알림 기능을 제공합니다.

## 기술 구성

- Java 21 호환
- Spring Boot 3.4.4
- Gradle Wrapper
- PostgreSQL
- Flyway 데이터베이스 마이그레이션
- Springdoc OpenAPI / Swagger UI

## 사전 준비

- JDK 21 이상
- PostgreSQL 서버와 `portal_db` 데이터베이스
- DB 접속 계정 및 비밀번호

DB 계정에는 애플리케이션이 사용하는 `public` 스키마와 Flyway 마이그레이션에 필요한 권한이 있어야 합니다.

## 로컬 환경 설정

아래 환경변수를 설정한 터미널에서 서버를 실행합니다. `<...>` 부분은 실제 로컬 환경에 맞는 값으로 바꾸세요. 비밀번호와 암호화 키를 README, 소스 코드, Git 저장소에 기록하거나 채팅으로 공유하지 마세요.

```sh
export DB_URL='jdbc:postgresql://localhost:5432/portal_db'
export DB_USERNAME='portal_app'
export DB_PASSWORD='<portal_app의 실제 PostgreSQL 비밀번호>'
export CORS_ALLOWED_ORIGINS='http://localhost:3000'
export SESSION_COOKIE_SECURE='false'
export FONE_SSO_SHARED_SECRET='<동일한 32자 이상 서버 간 연동 비밀값>'
export SPRING_PROFILES_ACTIVE='local'
```

`DB_PASSWORD`가 필요합니다. `DB_URL`과 `DB_USERNAME` 기본값은 각각 `jdbc:postgresql://localhost:5432/portal_db`, `portal_app`입니다. 외부 시스템 연동(메뉴 API 호출, 시스템 연동 테스트, SSO handoff)의 HTTP/loopback/사설 IP 허용 여부는 `ExternalIntegrationNetworkPolicy` 컴포넌트가 `local` 프로필 활성화 여부를 기준으로 단일하게 판단합니다(`prod`가 함께 활성화되면 운영 정책이 적용되어 거부됩니다). SSO 공유 비밀값은 `FONE_SSO_SHARED_SECRET`으로 F-ONE과 외부 Backend에만 동일하게 설정하고, 브라우저 코드에 포함하지 마세요. 운영에서 승인이 필요한 내부망 대상은 `EXTERNAL_INTEGRATION_APPROVED_INTERNAL_TARGETS`(콤마로 구분한 `host:port` 목록)로 명시적으로 등록해야 합니다. 이 개발용 설정은 운영에서 사용하지 마세요. 셸 변수는 해당 터미널의 자식 프로세스에만 전달됩니다.

### 로컬 쿠키 설정

`SESSION_COOKIE_SECURE=false`는 로컬 HTTP 개발용 설정입니다. 운영 또는 HTTPS 환경에서는 보안 쿠키를 활성화하고 적절한 `CORS_ALLOWED_ORIGINS`를 지정하세요.

## 데이터베이스 초기화 및 마이그레이션

애플리케이션 시작 시 Flyway가 `classpath:db/migration`의 마이그레이션을 검증하고 필요한 버전을 적용합니다. Flyway와 Hibernate의 기본 스키마는 `public`으로 설정되어 있습니다. Hibernate의 `ddl-auto`는 `validate`이므로 엔티티와 데이터베이스 구조를 검증할 뿐, 테이블을 자동 생성하거나 수정하지 않습니다.

운영 데이터베이스에서 임의로 스키마를 삭제하거나 초기화하지 마세요. 새 데이터베이스를 만들거나 SQL을 수동 적용해야 한다면 마이그레이션 이력과 중복 적용 여부를 먼저 확인하세요.

## 서버 실행

프로젝트 루트에서 환경변수를 설정한 **같은 터미널**로 실행합니다.

```sh
./gradlew bootRun
```

기본 서버 주소는 `127.0.0.1:8080`이며, 로컬 컴퓨터에서만 접속할 수 있습니다.

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI 문서: <http://localhost:8080/v3/api-docs>

서버를 중지하려면 실행 중인 터미널에서 `Ctrl+C`를 누릅니다.

## 초기 관리자 계정

아직 사용자를 등록하지 않은 새 데이터베이스에서 최초 관리자를 생성해야 하는 경우, 최초 실행 전에 `PORTAL_BOOTSTRAP_ADMIN_LOGIN`과 `PORTAL_BOOTSTRAP_ADMIN_PASSWORD`를 환경변수로 설정하세요. 비밀번호는 12자 이상, UTF-8 인코딩 기준 72바이트 이하여야 합니다. 초기 관리자 생성 후에는 두 환경변수를 제거하세요.

## 주요 API 및 동작

API 경로는 `/api/v1`을 기준으로 합니다. 전체 경로, 요청·응답 DTO 및 권한 요구사항은 Swagger UI와 [프론트엔드 API 연동 가이드](./docs/api-guide.md)를 참고하세요.

- 인증 및 세션: CSRF 토큰 발급, 로그인·로그아웃, 현재 사용자 조회
- 사용자·시스템 관리: 관리자 전용 사용자 및 하위 시스템 관리
- 메뉴 동기화: 등록된 하위 시스템에서 메뉴 메타데이터 조회 및 동기화
- 메뉴 권한: 권한 신청, 관리자 승인·반려 및 권한 회수
- 하위 시스템 SSO: 메뉴 권한 검증 후 서버 간 사번 전달 및 단회 handoff code로 외부 세션 연결
- 공지사항·알림: 공지 게시 및 사용자 알림 조회·읽음 처리

브라우저 기반 세션 API는 세션 쿠키와 CSRF 토큰을 사용합니다. SSO handoff는 F-ONE Backend가 권한 확인 후 외부 Backend에 사번을 전달하고, 외부 시스템의 단회 연결 code를 iframe 브라우저 세션으로 연결합니다. 외부 시스템 계정 및 역할은 해당 시스템에서 검증합니다. 메뉴 API는 내부망/방화벽의 F-ONE Backend source-IP allowlist로 보호합니다. 운영에서는 backend egress IP를 고정하고 외부 시스템 방화벽에 등록하세요.

자세한 연동 규격:

- [메뉴 메타데이터 동기화](./docs/menu-metadata-integration.md)
- [메뉴 권한 신청 및 승인](./docs/menu-permissions.md)
- [SSO handoff 연동](./docs/sso-handoff-integration.md)
- [공지사항 및 알림](./docs/notice-notification.md)

## 테스트

Gradle 테스트 전체를 실행하려면 다음 명령을 사용합니다.

```sh
./gradlew test
```

## 개발용 API 테스트 사이트

운영 프론트엔드와 분리된 임시 테스트 화면은 [dev-api-test-site](./dev-api-test-site/)에 있습니다. 백엔드를 실행한 후 별도 터미널에서 다음을 실행하고 <http://localhost:3000>을 여세요.

```sh
node dev-api-test-site/server.js
```

테스트 화면은 백엔드 OpenAPI 명세의 모든 작업을 나열하고 요청을 직접 전송합니다. 로컬 DB의 실제 데이터를 변경할 수 있으므로 개발 전용으로만 사용하세요. 운영 프론트엔드 통합 시 이 디렉터리를 통째로 삭제할 수 있습니다. 자세한 내용은 [테스트 사이트 안내](./dev-api-test-site/README.md)를 참고하세요.
