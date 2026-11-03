# Frontend API 연동 가이드

Base URL은 환경별로 설정하고, 모든 경로는 `/api/v1` prefix를 사용합니다. 상세 DTO와 응답 스키마는 `/swagger-ui.html` 또는 `/v3/api-docs`에서 확인할 수 있습니다.

## 공통 응답과 세션

JSON API는 다음 응답 구조를 사용합니다.

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 정상적으로 처리되었습니다.",
  "data": {}
}
```

오류는 `success=false`, 도메인별 `code`, 안내 `message`, `data=null`을 반환합니다. 페이지 응답의 `data`는 `content`, `page`(0부터 시작), `size`, `totalElements`, `totalPages` 필드로 구성됩니다.

1. `GET /api/v1/auth/csrf`를 호출합니다.
2. 브라우저는 `JSESSIONID` 세션 쿠키와 읽을 수 있는 `XSRF-TOKEN` CSRF 쿠키를 저장합니다.
3. 로그인 `POST /api/v1/auth/login`과 이후 상태 변경 요청에 CSRF endpoint가 반환한 토큰을 `X-XSRF-TOKEN` 헤더로 보냅니다. JSON 본문은 `Content-Type: application/json`을 지정합니다.
4. CORS credentials를 활성화하고, 허용된 포탈 출처에서 `credentials: include`로 호출합니다.
5. 세션 쿠키는 HttpOnly입니다. 프론트엔드가 세션 ID를 읽거나 직접 보관하지 않습니다.

## API 목록

보호 API는 로그인 세션을 요구합니다. `ADMIN`은 관리자 역할을 요구합니다. 모든 POST/PATCH/PUT/DELETE는 별도 표기가 없더라도 CSRF 토큰이 필요합니다. 하위 시스템의 HMAC 티켓 교환만 세션과 CSRF 대신 API 키 서명을 사용합니다.

| 영역 | Method | Path | 권한 | 설명 |
|---|---|---|---|---|
| 인증 | `GET` | `/auth/csrf` | 공개 | CSRF 토큰 발급 |
| 인증 | `POST` | `/auth/login` | 공개 + CSRF | 세션 로그인 |
| 인증 | `POST` | `/auth/logout` | 로그인 | 세션 종료 |
| 인증 | `GET` | `/auth/me` | 로그인 | 현재 사용자 |
| 사용자 | `GET` | `/users?page=&size=` | ADMIN | 사용자 목록 |
| 사용자 | `GET` | `/users/{userId}` | ADMIN | 사용자 상세 |
| 사용자 | `POST` | `/users` | ADMIN | 사용자 생성 |
| 사용자 | `PATCH` | `/users/{userId}` | ADMIN | 사용자 정보/역할/상태 수정 |
| 시스템 | `GET` | `/systems` | ADMIN | 시스템 목록 |
| 시스템 | `GET` | `/systems/{systemId}` | ADMIN | 시스템 상세 |
| 시스템 | `POST` | `/systems` | ADMIN | 시스템 등록 |
| 시스템 | `PATCH` | `/systems/{systemId}` | ADMIN | 시스템 수정 및 활성화 |
| 시스템 | `GET` | `/systems/{systemId}/integration-credentials` | ADMIN | 연동 credential 설정 여부 조회 |
| 시스템 | `PUT` | `/systems/{systemId}/integration-credentials` | ADMIN | 시스템 API key/secret 등록 또는 교체 |
| 계정 | `GET` | `/me/system-accounts` | 로그인 | 내 하위 시스템 계정 매핑 조회 |
| 계정 | `PUT` | `/me/system-accounts/{systemId}` | 로그인 | 내 하위 시스템 계정 등록/수정 |
| 메뉴 | `GET` | `/menus?page=&size=` | ADMIN | 동기화된 전체 메뉴 |
| 메뉴 | `GET` | `/systems/{systemId}/menus?page=&size=` | ADMIN | 시스템별 메뉴 |
| 메뉴 | `GET` | `/me/menus` | 로그인 | 현재 활성 권한으로 접근 가능한 내 메뉴 |
| 메뉴 | `POST` | `/systems/{systemId}/menu-syncs` | ADMIN | 전체 메뉴 동기화 실행 |
| 메뉴 | `GET` | `/systems/{systemId}/menu-syncs?limit=` | ADMIN | 동기화 이력 |
| 메뉴 | `GET` | `/systems/{systemId}/menu-syncs/{syncRunId}` | ADMIN | 동기화 상세 |
| 권한 | `GET` | `/menu-requests/requestable` | 로그인 | 신청 가능한 메뉴 |
| 권한 | `POST` | `/menu-requests` | 로그인 | 메뉴 권한 신청 |
| 권한 | `GET` | `/menu-requests/me?page=&size=` | 로그인 | 내 신청 이력 |
| 권한 | `POST` | `/menu-requests/{requestId}/cancel` | 로그인 | 내 대기 신청 취소 |
| 권한 | `GET` | `/admin/menu-requests?status=&page=&size=` | ADMIN | 권한 신청 큐 |
| 권한 | `POST` | `/admin/menu-requests/{requestId}/approve` | ADMIN | 신청 승인 |
| 권한 | `POST` | `/admin/menu-requests/{requestId}/reject` | ADMIN | 신청 반려 |
| 권한 | `GET` | `/admin/menu-authorizations/users/{userId}` | ADMIN | 사용자 현재/회수 권한 |
| 권한 | `POST` | `/admin/menu-authorizations/users/{userId}/{systemId}/{menuCode}/revoke` | ADMIN | 승인 권한 회수 |
| SSO | `POST` | `/sso/tickets` | 로그인 | 메뉴 권한 기반 단회용 티켓 발급 |
| SSO | `POST` | `/sso/tickets/exchange` | 시스템 HMAC | 티켓 서버 간 교환 |
| 공지 | `GET` | `/notices?page=&size=` | 로그인 | 게시 중 공지 목록 |
| 공지 | `GET` | `/notices/{noticeId}` | 로그인 | 공지 상세 |
| 공지 | `GET` | `/admin/notices?page=&size=` | ADMIN | 삭제 항목 포함 공지 목록 |
| 공지 | `GET` | `/admin/notices/{noticeId}` | ADMIN | 공지 관리자 상세 |
| 공지 | `POST` | `/admin/notices` | ADMIN | 공지 생성 및 활성 사용자 알림 생성 |
| 공지 | `PATCH` | `/admin/notices/{noticeId}` | ADMIN | 공지 수정 |
| 공지 | `DELETE` | `/admin/notices/{noticeId}` | ADMIN | 공지 논리 삭제 |
| 알림 | `GET` | `/me/notifications?page=&size=` | 로그인 | 내 알림과 미읽음 전체 건수 |
| 알림 | `PATCH` | `/me/notifications/{notificationId}/read` | 로그인 | 알림 읽음 처리 |

시스템 계정 secret, 시스템 연동 API secret, SSO 교환의 하위 시스템 secret은 저장 시 암호화하고 일반 조회 응답에 포함하지 않습니다. SSO 교환 응답의 `externalSecret`만 인증된 HTTPS 서버 간 응답에 포함됩니다.

## 사용자 메뉴 및 자동 로그인

1. 로그인 후 `GET /me/menus`로 활성 승인 메뉴를 가져옵니다.
2. 메뉴 클릭 시 `POST /sso/tickets`에 대상 `systemId`, `menuCode`를 전달합니다.
3. 응답의 티켓 원문을 URL query, 서버 로그, 분석 도구에 저장하지 않습니다. 브라우저와 하위 시스템 연동 가이드는 [sso-ticket-integration.md](./sso-ticket-integration.md)를 따릅니다.
4. 메뉴 권한이 회수되거나 사용자/시스템/메뉴가 비활성화되면 교환 단계에서 다시 검증되어 실패합니다.
5. 메뉴 권한 신청은 `/menu-requests`로 제출하고, 진행 결과는 `/menu-requests/me`에서 확인합니다. 신청은 관리자가 승인한 후에만 내 메뉴에 나타납니다.

## API별 연동 규격

- [공지사항 및 알림](./notice-notification.md)
- [메뉴 권한](./menu-permissions.md)
- [메뉴 메타데이터 및 동기화](./menu-metadata-integration.md)
- [하위 시스템 단회용 SSO 티켓](./sso-ticket-integration.md)
