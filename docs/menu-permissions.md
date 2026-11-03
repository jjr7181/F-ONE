# 메뉴 권한 API 흐름

메뉴 메타데이터 동기화는 사용자 권한을 자동 부여하지 않습니다. 사용자 권한은 신청 이력(`TB_MENU_AUTH_REQUEST`)과 현재 권한(`TB_USER_MENU_AUTH`)으로 분리해 관리합니다.

신청 상태는 `PENDING`, `APPROVED`, `REJECTED`, `CANCELLED`, `REVOKED`입니다. 재신청은 반려·취소·회수 이후 가능합니다.

## 사용자

1. `GET /api/v1/menu-requests/requestable`로 신청 가능한 활성 메뉴를 조회합니다. 이미 승인되었거나 대기 신청 중인 메뉴는 제외됩니다.
2. `POST /api/v1/menu-requests`로 `{ "systemId": "DISASTER", "menuCode": "TRAINING_LIST", "requestMessage": "업무상 필요" }`를 제출합니다.
3. `GET /api/v1/menu-requests/me`로 본인의 신청·처리 이력을 조회합니다.
4. 처리 전이면 `POST /api/v1/menu-requests/{requestId}/cancel`로 본인 신청을 취소할 수 있습니다.
5. `GET /api/v1/me/menus`에는 승인된 권한, 활성 시스템/메뉴, 포탈 표시 여부를 모두 만족하는 메뉴만 나타납니다.

## 관리자

- `GET /api/v1/admin/menu-requests?status=PENDING`로 대기 신청을 확인합니다.
- `POST /api/v1/admin/menu-requests/{requestId}/approve`로 승인합니다. 활성 권한을 생성하거나 회수된 권한을 재활성화합니다.
- `POST /api/v1/admin/menu-requests/{requestId}/reject`로 반려합니다. 반려 사유가 필요합니다.
- `GET /api/v1/admin/menu-authorizations/users/{userId}`로 사용자 권한 현황과 회수 기록을 조회합니다.
- `POST /api/v1/admin/menu-authorizations/users/{userId}/{systemId}/{menuCode}/revoke`로 권한을 회수합니다. 회수 사유가 필요합니다.

관리자 API는 `ADMIN` 세션을 요구하며, 상태를 변경하는 요청에는 CSRF 토큰도 필요합니다. 신청자는 자신의 신청만 조회·취소할 수 있습니다. 비활성 메뉴/시스템은 신청하거나 승인할 수 없고, 중복 대기 신청은 서비스 검사와 DB partial unique index 양쪽에서 차단합니다. 승인·반려·취소·회수 결과는 물리 삭제하지 않고 신청 이력으로 남깁니다.
