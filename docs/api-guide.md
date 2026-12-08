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

보호 API는 로그인 세션을 요구합니다. `ADMIN`은 관리자 역할을 요구합니다. 모든 POST/PATCH/PUT/DELETE는 별도 표기가 없더라도 CSRF 토큰이 필요합니다. F-ONE handoff는 로그인·시스템·메뉴 권한을 검증한 뒤 백엔드 간 비밀값 인증 POST를 수행하고, 외부 시스템의 단회용 연결 코드로 브라우저 세션을 연결합니다.

| 영역   | Method   | Path                                                                     | 권한                  | 설명                                   |
| ------ | -------- | ------------------------------------------------------------------------ | --------------------- | -------------------------------------- |
| 인증   | `GET`    | `/auth/csrf`                                                             | 공개                  | CSRF 토큰 발급                         |
| 인증   | `POST`   | `/auth/login`                                                            | 공개 + CSRF           | 세션 로그인                            |
| 인증   | `POST`   | `/auth/logout`                                                           | 로그인                | 세션 종료                              |
| 인증   | `GET`    | `/auth/me`                                                               | 로그인                | 현재 사용자                            |
| 사용자 | `GET`    | `/users?page=&size=`                                                     | ADMIN                 | 사용자 목록                            |
| 사용자 | `GET`    | `/users/{userId}`                                                        | ADMIN                 | 사용자 상세                            |
| 사용자 | `POST`   | `/users`                                                                 | ADMIN                 | 사용자 생성                            |
| 사용자 | `PATCH`  | `/users/{userId}`                                                        | ADMIN                 | 사용자 정보/역할/상태 수정             |
| 시스템 | `GET`    | `/systems`                                                               | ADMIN                 | 시스템 목록                            |
| 시스템 | `GET`    | `/systems/{systemId}`                                                    | ADMIN                 | 시스템 상세                            |
| 시스템 | `POST`   | `/systems`                                                               | ADMIN                 | 시스템 등록                            |
| 시스템 | `PATCH`  | `/systems/{systemId}`                                                    | ADMIN                 | 시스템 수정 및 활성화                  |
| 계정   | `GET`    | `/me/system-accounts`                                                    | 로그인                | 내 하위 시스템 계정 매핑 조회          |
| 계정   | `PUT`    | `/me/system-accounts/{systemId}`                                         | 로그인                | 내 하위 시스템 계정 등록/수정          |
| 메뉴   | `GET`    | `/menus?page=&size=`                                                     | ADMIN                 | 동기화된 전체 메뉴                     |
| 메뉴   | `GET`    | `/systems/{systemId}/menus?page=&size=`                                  | ADMIN                 | 시스템별 메뉴                          |
| 메뉴   | `GET`    | `/me/menus`                                                              | 로그인                | 현재 활성 권한으로 접근 가능한 내 메뉴 |
| 메뉴   | `POST`   | `/systems/{systemId}/menu-syncs`                                         | ADMIN                 | 전체 메뉴 동기화 실행                  |
| 메뉴   | `GET`    | `/systems/{systemId}/menu-syncs?limit=`                                  | ADMIN                 | 동기화 이력                            |
| 메뉴   | `GET`    | `/systems/{systemId}/menu-syncs/{syncRunId}`                             | ADMIN                 | 동기화 상세                            |
| 권한   | `GET`    | `/menu-requests/requestable`                                             | 로그인                | 신청 가능한 메뉴                       |
| 권한   | `POST`   | `/menu-requests`                                                         | 로그인                | 메뉴 권한 신청                         |
| 권한   | `GET`    | `/menu-requests/me?page=&size=`                                          | 로그인                | 내 신청 이력                           |
| 권한   | `POST`   | `/menu-requests/{requestId}/cancel`                                      | 로그인                | 내 대기 신청 취소                      |
| 권한   | `GET`    | `/admin/menu-requests?status=&page=&size=`                               | ADMIN                 | 권한 신청 큐                           |
| 권한   | `POST`   | `/admin/menu-requests/{requestId}/approve`                               | ADMIN                 | 신청 승인                              |
| 권한   | `POST`   | `/admin/menu-requests/{requestId}/reject`                                | ADMIN                 | 신청 반려                              |
| 권한   | `GET`    | `/admin/menu-authorizations/users/{userId}`                              | ADMIN                 | 사용자 현재/회수 권한                  |
| 권한   | `POST`   | `/admin/menu-authorizations/users/{userId}/{systemId}/{menuCode}/revoke` | ADMIN                 | 승인 권한 회수                         |
| SSO    | `POST`   | `/api/v1/sso/handoff`                                                    | 로그인 세션 + 시스템/메뉴 권한 | 외부 시스템 로그인을 시작하고 iframe handoff URL 반환 |
| 공지   | `GET`    | `/notices?page=&size=`                                                   | 로그인                | 게시 중 공지 목록                      |
| 공지   | `GET`    | `/notices/{noticeId}`                                                    | 로그인                | 공지 상세                              |
| 공지   | `GET`    | `/admin/notices?page=&size=`                                             | ADMIN                 | 삭제 항목 포함 공지 목록               |
| 공지   | `GET`    | `/admin/notices/{noticeId}`                                              | ADMIN                 | 공지 관리자 상세                       |
| 공지   | `POST`   | `/admin/notices`                                                         | ADMIN                 | 공지 생성 및 활성 사용자 알림 생성     |
| 공지   | `PATCH`  | `/admin/notices/{noticeId}`                                              | ADMIN                 | 공지 수정                              |
| 공지   | `DELETE` | `/admin/notices/{noticeId}`                                              | ADMIN                 | 공지 논리 삭제                         |
| 알림   | `GET`    | `/me/notifications?page=&size=`                                          | 로그인                | 내 알림과 미읽음 전체 건수             |
| 알림   | `PATCH`  | `/me/notifications/{notificationId}/read`                                | 로그인                | 알림 읽음 처리                         |

F-ONE handoff는 서버 전용 `X-FONE-Integration-Key`를 이용해 외부 Backend를 호출합니다. 공유 비밀값은 브라우저에 노출하지 않습니다. 메뉴 API는 외부 시스템 방화벽에서 F-ONE Backend 출발지 IP만 허용하는 네트워크 정책으로 제한해야 합니다.

## 사용자 메뉴 및 자동 로그인

1. 로그인 후 `GET /me/menus`로 활성 승인 메뉴를 가져옵니다.
2. 메뉴 클릭 시 `POST /api/v1/sso/handoff`에 대상 `systemId`, `menuCode`를 전달합니다.
3. F-ONE Backend가 로그인 사용자와 메뉴 권한을 검증한 다음 사번을 외부 Backend에 서버 간 POST로 전달합니다.
4. 외부 Backend는 활성 사용자에게 단회 handoff code를 발급하고, iframe이 code를 소비하여 자체 세션을 만듭니다.
5. 메뉴 권한 신청은 `/menu-requests`로 제출하고, 진행 결과는 `/menu-requests/me`에서 확인합니다. 신청은 관리자가 승인한 후에만 내 메뉴에 나타납니다.

## API별 연동 규격

- [공지사항 및 알림](./notice-notification.md)
- [메뉴 권한](./menu-permissions.md)
- [메뉴 메타데이터 및 동기화](./menu-metadata-integration.md)
- [하위 시스템 SSO handoff](./sso-handoff-integration.md)
