# 런타임 검증 보고서

**작성 시각**: 2026-11-03T13:51:17+09:00  
**대상**: `/Users/jrc/Documents/소스코드/FPHR`

## 결과 요약

| 검증 항목 | 상태 | 결과 |
|---|---|---|
| 애플리케이션 기본 기동 | 성공 | `ddl-auto=validate` 기본 설정으로 `Started PortalApplication in 2.848 seconds` 로그 확인 |
| Flyway | 성공 | `public` 스키마의 현재 버전 7 확인. 이번 기동에서 추가 마이그레이션 없음 |
| Hibernate/JPA 검증 | 성공 | 네이밍 전략 및 기본 스키마 설정 후 `Initialized JPA EntityManagerFactory` 확인. 스키마 검증 오류 없이 시작됨 |
| OpenAPI | 성공 | `GET /v3/api-docs` HTTP 200, OpenAPI 3.1.0, 경로 33개, 작업 42개 |
| Swagger UI | 성공 | `GET /swagger-ui.html`에서 `/swagger-ui/index.html`로 이동해 HTTP 200 |

**종합 결과**: 성공 — 이전 Swagger 전용 `ddl-auto=none` 우회 없이 기본 Hibernate 스키마 검증을 통과했습니다. 앱은 포트 8080에서 실행 중입니다.

## 적용 설정

- `spring.jpa.hibernate.ddl-auto: validate`
- `spring.jpa.properties.hibernate.physical_naming_strategy: org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl`
- `spring.jpa.properties.hibernate.default_schema: public`
- `spring.flyway.default-schema: public`
- `spring.flyway.schemas: [public]`

## 로그 증거

- `2026-11-03T13:51:15.847+09:00`: Flyway `Current version of schema "public": 7`
- `2026-11-03T13:51:16.575+09:00`: `Initialized JPA EntityManagerFactory for persistence unit 'default'`
- `2026-11-03T13:51:17.533+09:00`: `Started PortalApplication in 2.848 seconds (process running for 2.997)`
- Hibernate `Schema-validation` 오류 및 애플리케이션 시작 실패 로그 없음.

## Swagger 확인

- <http://localhost:8080/swagger-ui.html>
- <http://localhost:8080/v3/api-docs>

## 주의 사항

- 이 검증 중 DB 초기화, 테이블 삭제 또는 수동 DDL 실행은 하지 않았습니다. Flyway는 기존 버전 7을 확인했습니다.
- 검증 실행에는 런타임용 임시 계정 암호화 키를 사용했습니다. 저장된 하위 시스템 secret을 실제 사용하려면 원래부터 안전하게 보관해 둔 `PORTAL_ACCOUNT_ENCRYPTION_KEY`로 재기동해야 합니다.
- Flyway는 PostgreSQL 18.6에 대해 최신 지원 버전이 PostgreSQL 17이라는 경고를 남겼지만, 마이그레이션 이력 조회와 애플리케이션 기동은 성공했습니다.
