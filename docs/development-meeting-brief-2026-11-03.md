# F-ONE 개발 회의 핵심 정리

**기준일**: 2026-11-03  
**목적**: 개발 현황 공유, 외부 시스템 연동 준비 및 회의 결정사항 정리

## 1. 한눈에 보는 현황

- Spring Boot 기반 포탈 백엔드의 사용자·시스템 관리, 메뉴 동기화, 메뉴 권한 신청/승인, SSO 티켓, 공지·알림 API를 구현했습니다.
- 세션 인증과 CSRF 보호를 적용했고, 권한 변경은 신청·승인·회수 이력으로 남깁니다.
- DB 스키마는 Flyway가 관리합니다. Hibernate는 `validate`로 실제 스키마와 Entity 매핑을 검증합니다.
- Hibernate 물리 네이밍 전략과 Flyway/JPA 기본 스키마를 설정해 따옴표 대문자 테이블명과 `public` 스키마를 일치시켰습니다.
- 로컬 PostgreSQL에서 전체 Entity 검증을 포함한 기본 기동에 성공했습니다. Swagger UI와 OpenAPI 문서도 런타임에서 확인했습니다.
- API 명세는 계속 변경될 수 있으므로 현재 경로/DTO/권한은 [Swagger UI](http://localhost:8080/swagger-ui.html) 또는 [API 가이드](./api-guide.md)에서 확인합니다.

## 2. 사용한 개발 방식

- **계약 우선 연동**: 메뉴 메타데이터와 SSO Ticket 요청·응답 규칙을 문서와 OpenAPI로 구체화했습니다.
- **DB 변경 이력 관리**: 테이블을 수동으로 운영 변경하는 대신 버전 관리된 Flyway 마이그레이션으로 생성·변경합니다.
- **검증 중심 개발**: 단위/웹 계층 테스트, Swagger 커버리지 테스트, PostgreSQL 연동 기동 및 Hibernate `validate`로 확인했습니다.
- **보안 기본값**: 서버 세션 쿠키, CSRF, 역할 기반 접근, HTTPS 기반 단회용·짧은 만료 SSO Ticket을 적용했습니다. 메뉴 API는 내부망 및 출발지 IP allowlist로 보호합니다.
- **이력 보존**: 권한 신청과 공지는 논리 상태 및 감사 이력을 유지하고, 메뉴 전체 스냅샷은 검증 후 반영합니다.

## 3. 외부 시스템에서 준비할 개발 항목

### 하위 시스템별 메뉴 메타데이터 API

- `GET /api/portal/menus`를 구현하고 해당 시스템의 **전체 메뉴 스냅샷**을 반환합니다.
- `systemId`, `version`, `menus[]` 및 `menuCode`, `parentCode`, `menuName`, `menuUrl`, `sortOrder`, `useYn` 형식을 맞춥니다.
- `menuCode`는 이름/URL 변경에도 유지되는 시스템 내 고유 키여야 합니다.
- 메뉴 API는 인터넷에 공개하지 않고 F-ONE Backend의 고정 출발지 IP만 방화벽/reverse proxy에서 허용합니다.
- 개발/테스트/운영 allowlist를 분리하고 HTTPS 인증서를 설정합니다. HMAC Key/Secret은 발급하지 않습니다.

### 하위 시스템별 SSO 교환 및 로그인

- 티켓은 URL query, 로그, 분석 도구에 기록하지 않고 브라우저에서 대상 시스템 백엔드로 안전하게 전달합니다. 가능하면 fragment 사용 후 즉시 제거합니다.
- 대상 백엔드는 HTTPS `POST /api/v1/sso/tickets/exchange`에 `systemId`, Ticket을 JSON body로 보냅니다. HMAC 인증 헤더는 없습니다.
- 티켓은 60초 유효 단회용입니다. 교환 성공 후 전달되는 F-ONE 로그인 ID(`externalLoginId`)로 대상 시스템의 동일 사용자 계정을 조회하고 자체 세션을 만들며, 사용자 비밀번호나 외부 Secret은 교환하지 않습니다.
- 만료, 재사용, 잘못된 systemId 및 권한 회수 Ticket의 오류 처리를 구현·검증합니다.

### 포탈 프론트엔드

- 최초 CSRF 토큰을 받고 로그인하며, 이후 상태 변경 요청에 `X-XSRF-TOKEN`과 세션 쿠키를 포함합니다.
- 브라우저 요청은 credentials 포함 설정과 허용된 CORS 출처를 사용합니다.
- 역할/상태에 따른 화면 노출, 메뉴 권한 신청과 결과 확인, 관리자 승인/반려/회수, 알림 읽음 처리 화면을 연동합니다.
- 메뉴 클릭 시 티켓 발급 API를 호출하고 티켓을 안전한 handoff 경로로 대상 시스템에 전달합니다.

## 4. 회의에서 함께 확인하거나 결정할 사항

1. **연동 대상·담당자**: 시스템별 기술 담당자, 개발/검증 환경 URL, 메뉴 API와 SSO 적용 일정을 확정합니다.
2. **메뉴 계약**: 각 시스템의 안정적인 `systemId`/`menuCode`, 상위 메뉴 규칙, 임베디드 `menuUrl`, 비활성 메뉴 처리 기준을 확정합니다.
3. **네트워크 접근 운영**: F-ONE Backend 고정 egress IP, 시스템별 방화벽 allowlist, reverse proxy의 forwarding header 처리 및 HTTPS 인증서 갱신 책임을 정합니다.
4. **SSO handoff**: 티켓을 대상 시스템으로 넘기는 프론트엔드 경로, 허용 도메인/리다이렉트 정책, 대상 시스템 세션 생성 시 사용자 매핑 기준을 확정합니다.
5. **Ticket 운영**: 60초 TTL, 단회 교환 및 API gateway의 교환 endpoint rate limit 정책을 합의합니다.
6. **계정 매핑·권한 운영**: 하위 시스템 계정 매핑을 누가 등록/검증할지, 권한 승인 책임자와 반려/회수 사유 정책을 결정합니다.
7. **운영 정책**: 환경별 Base URL/CORS 출처, HTTPS 인증서, secret 관리, 로그 마스킹, 감사/nonce 보존 기간과 장애 대응 기준을 확정합니다.
8. **DB 초기화 책임**: 개발 DB 재생성은 로컬 개발 DB에 한정하고, 초기 스키마는 Flyway가 적용하도록 합니다. 운영 DB 초기화나 수동 DDL은 별도 승인 없이 수행하지 않습니다.

## 5. 확인이 필요한 문서 항목

- 과거 `TB_SSO_EXCHANGE_NONCE`와 시스템 연동 credential 데이터는 호환/감사 목적으로 남아 있을 수 있으나 새 Ticket/메뉴 연동 흐름에서 사용하지 않습니다.

## 회의에서 합의할 산출물

- 시스템별 연동 담당자 및 환경 URL 목록
- 메뉴 메타데이터 샘플 JSON과 `systemId`/`menuCode` 목록
- 개발·검증·운영별 F-ONE egress IP 및 외부 방화벽 allowlist
- SSO handoff 흐름 및 실패/재시도 테스트 시나리오
- 프론트엔드·하위 시스템별 구현 일정과 통합 테스트 일정
