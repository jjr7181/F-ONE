# F-ONE Dummy 연동 API 계약

## 메뉴 메타데이터

```http
GET {baseUrl}/api/portal/menus
Accept: application/json
```

인증 헤더는 없습니다. Dummy backend는 socket의 실제 remote source IP가 `MENU_API_ALLOWED_IPS` exact allowlist에 없으면 403으로 거부합니다. allowlist가 비어 있으면 기본 거부입니다. `X-Forwarded-For`는 신뢰하지 않습니다. 네트워크 방화벽/reverse proxy에서도 내부망 및 F-ONE 고정 egress IP만 허용해야 합니다.

응답 형식은 기존 스냅샷 계약을 유지합니다.

```json
{
  "systemId": "DUMMY_EXTERNAL",
  "version": 1,
  "menus": [
    {
      "menuCode": "HOME",
      "parentCode": null,
      "menuName": "시스템 홈",
      "menuUrl": "/embed/home",
      "sortOrder": 1,
      "useYn": "Y"
    }
  ]
}
```

F-ONE은 메뉴 count/필수 필드/계층 구조를 검증한 다음 동기화합니다.

## F-ONE server-to-server login handoff

F-ONE Backend는 사용자와 시스템·메뉴 권한을 검증한 다음 Dummy Backend를 호출합니다.

```http
POST /api/auth/f-one/login
Content-Type: application/json
X-FONE-Integration-Key: <shared server-side secret>
```

```json
{
  "employeeNo": "1180540",
  "systemId": "DUMMY_EXTERNAL",
  "menuCode": "WORK_LIST"
}
```

The integration key is configured only in the two backends and must be at least 32 characters. The request is accepted only when the key, system, enabled menu, and active local user all match. On success Dummy returns a 60-second, single-use opaque handoff code and `/sso/consume` path; the code is stored hashed in memory and is invalidated on restart.

F-ONE returns an iframe URL with the handoff code in its fragment, never the employee number. Dummy frontend removes the fragment and calls `POST /api/auth/f-one/consume`; Dummy Backend consumes the code once and creates its own HttpOnly session. Missing or inactive accounts, invalid/expired/reused codes, and invalid integration keys do not create a session. `POST /api/sso/consume` is removed and always returns 410.

The shared key is configured as `FONE_SSO_SHARED_SECRET` in F-ONE and Dummy. Local HTTP requires F-ONE's `local` profile and Dummy's explicit `ALLOW_INSECURE_F_ONE_BACKEND_FOR_DEV=true` setting plus a loopback or private-network (RFC1918) caller address. Use HTTPS for non-local and production connections.

## Dummy API

- `GET /health`
- `POST /api/auth/login`
- `POST /api/auth/logout`
- `GET /api/auth/me`
- `POST /api/auth/f-one/login`
- `POST /api/auth/f-one/consume`
- `POST /api/sso/consume` (removed; returns 410)
- `GET /api/portal/menus` (source IP allowlist)
- `GET/POST/PATCH /api/work-items`
- `GET/POST/DELETE /api/files`
- `GET/PATCH /api/test-config`
- `GET /api/integration-logs`
