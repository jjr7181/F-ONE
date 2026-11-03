# 공지사항 및 알림 API

모든 API 경로는 `/api/v1` 기준입니다. 로그인에는 서버 세션 쿠키가 필요하며, 상태를 변경하는 요청은 `GET /auth/csrf`로 받은 토큰을 `X-XSRF-TOKEN` 헤더로 전달해야 합니다.

## 공지사항 조회

로그인 사용자는 아래 API로 삭제되지 않은 공지를 조회합니다. 목록은 고정 공지를 먼저, 이후 최신 등록순으로 정렬합니다. 페이지 기본값은 `page=0`, `size=20`이고 `size`는 100 이하입니다.

| Method | Path | 기능 |
|---|---|---|
| `GET` | `/notices?page=0&size=20` | 공지사항 페이지 조회 |
| `GET` | `/notices/{noticeId}` | 공지사항 상세 조회 |

응답은 공통 `ApiResponse`이며 목록의 `data`는 `PageResponse<NoticeView>`입니다. 본문은 일반 텍스트로 렌더링하고, 프론트엔드에서 HTML로 실행하지 마십시오.

## 관리자 공지사항 관리

`ADMIN` 역할이 필요하며 생성·수정·삭제 요청에는 CSRF 토큰이 필요합니다. 공지는 생성 즉시 게시됩니다. 삭제는 논리 삭제이므로 공지 및 알림 이력을 물리 제거하지 않습니다. 관리자 목록/상세는 삭제된 공지도 보여 줍니다.

| Method | Path | 기능 |
|---|---|---|
| `GET` | `/admin/notices?page=0&size=20` | 삭제된 공지를 포함한 관리자 목록 |
| `GET` | `/admin/notices/{noticeId}` | 관리자 상세 조회 |
| `POST` | `/admin/notices` | 공지 생성 |
| `PATCH` | `/admin/notices/{noticeId}` | 공지 제목/본문/고정 설정 수정 |
| `DELETE` | `/admin/notices/{noticeId}` | 공지 논리 삭제 |

생성 및 수정 본문:

```json
{
  "title": "시스템 점검 안내",
  "content": "서비스 점검이 예정되어 있습니다.",
  "pinned": false
}
```

`title`은 필수 1~200자, `content`는 필수 최대 20,000자입니다. 생성 시 `pinned` 미입력은 `false`이며 수정 시 미입력은 기존 값을 유지합니다. 삭제된 공지는 수정할 수 없습니다.

## 알림 조회 및 읽음 처리

알림은 로그인 사용자 본인 소유 데이터만 반환합니다. 새 공지가 등록되면 **등록 시점에 ACTIVE인 모든 사용자**에게 공지 제목 스냅샷 알림 하나가 생성됩니다. 신규 사용자는 과거 알림을 받지 않지만 공지 목록에서 해당 공지를 조회할 수 있습니다. 공지 수정은 이미 발급된 알림 제목 스냅샷을 변경하지 않습니다.

| Method | Path | 기능 |
|---|---|---|
| `GET` | `/me/notifications?page=0&size=20` | 내 알림 페이지와 미읽음 전체 건수 조회 |
| `PATCH` | `/me/notifications/{notificationId}/read` | 본인 알림 읽음 처리 |

읽음 처리는 반복 요청에 멱등합니다. 다른 사용자의 알림 ID는 알림이 없는 경우와 동일하게 `NOTIFICATION_NOT_FOUND`를 반환합니다.

알림 목록의 `data` 예시:

```json
{
  "notifications": {
    "content": [
      {
        "notificationId": "9fe90d8e-0a59-466c-9e03-971aeb8bf55b",
        "noticeId": "d4414201-2be0-4b79-bc31-a20898787195",
        "title": "시스템 점검 안내",
        "createdAt": "2026-11-03T00:00:00Z",
        "readAt": null,
        "read": false
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1
  },
  "unreadCount": 1
}
```

## 오류 처리

모든 성공/오류 응답은 공통 envelope를 사용합니다. 주요 오류:

- `VALIDATION_FAILED` (`400`): 공지 요청값 오류
- `AUTHENTICATION_FAILED` (`401`): 로그인 필요
- `ACCESS_DENIED` (`403`): 관리자 API에 관리자 권한이 없음
- `NOTICE_NOT_FOUND` (`404`): 존재하지 않거나 삭제된 사용자용 공지
- `NOTIFICATION_NOT_FOUND` (`404`): 존재하지 않거나 현재 사용자 소유가 아닌 알림
